UNIVERSIDAD / INSTITUCIÓN EDUCATIVA

FACULTAD / DIVISIÓN DE INGENIERÍA

PROGRAMA ACADÉMICO: Ingeniería en Sistemas Computacionales

# Documento de Diseño del Sistema (SDD)

## Aplicación móvil ZitGas

Asistente inteligente para la comparación de gasolineras y el cálculo del costo real de abastecimiento

Autor(es): [Nombre(s) del equipo]

Asignatura: [Nombre de la asignatura]

Docente: [Nombre del docente]

Ciudad y fecha: [Ciudad], diciembre de 2026

Versión del documento: 1.1

---

# 1. DESCRIPCIÓN GENERAL

## 1.1 Propósito

El propósito de este Documento de Diseño del Sistema es describir de manera formal la arquitectura, la estructura interna y las decisiones de diseño de ZitGas, una aplicación móvil nativa para Android que asiste al conductor en la elección de la gasolinera más conveniente. El documento traduce los requisitos definidos en la especificación de requisitos de software en un conjunto de modelos técnicos que el equipo de desarrollo puede implementar, verificar y mantener.

## 1.2 Objetivo del diseño

El objetivo del diseño es definir una solución modular, mantenible y que funcione sin conexión permanente, en la cual la lógica de negocio se mantenga independiente de la interfaz, de la base de datos y de los servicios externos. Se busca que el sistema compare estaciones considerando tanto el precio por litro como el combustible consumido en el desvío, que persista localmente el catálogo descargado, el perfil del vehículo y el historial de cálculos, que monitoree la ubicación de forma continua y que permita operar por voz.

## 1.3 Alcance

El diseño incluye la arquitectura física y lógica del sistema, el modelo de datos relacional local en Room SQLite (versión 2 del esquema con migración incremental no destructiva para estaciones, perfil vehicular, historial de cálculos, evaluaciones y reportes), la descomposición en módulos, los flujos principales de interacción, el modelo de navegación entre pantallas, la descripción de las interfaces de usuario clave, la paleta de estilo visual y el diccionario de datos.

El diseño excluye el procesamiento de pagos y facturación, la verificación física de los litros despachados, la sincronización de información entre varios usuarios mediante servicios en la nube, el desarrollo para sistemas operativos distintos de Android y la operación de los servidores externos de datos y de rutas, que son administrados por terceros.

Entre las limitaciones se encuentran las siguientes. El sistema depende de la disponibilidad y la vigencia de los datos publicados por la API de la Comisión Reguladora de Energía. El cálculo de rutas depende de un servicio externo, por lo que, sin conexión, solo se estima una trayectoria directa. La distancia utilizada en las comparaciones es geodésica o la reportada por el servicio de rutas, y no incorpora el tráfico en tiempo real. Por último, el reconocimiento de voz requiere un servicio compatible en el dispositivo, mientras que las preferencias ligeras del sistema (`SharedPreferences`) se reservan exclusivamente para ajustes de interfaz y coordenadas activas, delegando toda entidad de dominio a la base de datos relacional local.

## 1.4 Definiciones, acrónimos y abreviaturas

| Término | Definición |
|---|---|
| SDD | Software Design Document; Documento de Diseño del Sistema. |
| API | Interfaz de Programación de Aplicaciones. |
| REST | Estilo de arquitectura para servicios web basado en el protocolo HTTP. |
| CRE | Comisión Reguladora de Energía; publica precios y ubicaciones de estaciones. |
| OSRM | Open Source Routing Machine; motor de cálculo de rutas. |
| GPS | Sistema de Posicionamiento Global. |
| STT | Speech-to-Text; reconocimiento de voz. |
| TTS | Text-to-Speech; síntesis de voz. |
| Room | Biblioteca de persistencia de Android Jetpack sobre SQLite. |
| SQLite | Motor de base de datos relacional embebido. |
| DAO | Data Access Object; objeto de acceso a datos. |
| Clean Architecture | Arquitectura por capas con dependencias dirigidas hacia el dominio; contemplada en el diseño original y no implementada. |
| HttpURLConnection | Clase estándar de Java/Android empleada para realizar las peticiones HTTP a los servicios externos. |
| PK / FK | Llave primaria / llave foránea. |
| ER | Modelo Entidad-Relación. |
| Offline-First | Enfoque que prioriza los datos locales y usa la red solo para actualizarlos. |

## 1.5 Referencias

Las fuentes técnicas que sustentan el diseño son la documentación oficial para desarrolladores de Android sobre Jetpack Compose, Material Design 3, Room, servicios de ubicación, reconocimiento y síntesis de voz; la documentación de `HttpURLConnection` y de OSMDroid; la documentación del proyecto OSRM; los datos abiertos de precios y ubicaciones de estaciones de servicio de la Comisión Reguladora de Energía; y la especificación del lenguaje de modelado UML.

---

# 2. DISEÑO ARQUITECTÓNICO

## 2.1 Arquitectura Actual (Situación antes del sistema)

Antes de la existencia de ZitGas, el conductor resolvía la elección de una gasolinera de forma manual y fragmentada. Para conocer los precios debía consultar sitios web o aplicaciones genéricas que muestran el precio por litro, pero no consideran el vehículo del usuario. Para saber la distancia debía abrir por separado una aplicación de navegación. El cálculo de si convenía desviarse a una estación más barata se hacía mentalmente o no se hacía, lo que llevaba a decisiones basadas únicamente en el precio por litro.

En esa situación no existía una arquitectura de software unificada: los datos de precios, la ubicación y el cálculo de consumo residían en herramientas distintas y desconectadas. No había persistencia local de los datos consultados, por lo que sin conexión a internet la información no estaba disponible. Tampoco existía una forma de operar el proceso por voz mientras se conduce, lo que obligaba a manipular el teléfono y distraer la atención.

## 2.2 Arquitectura Propuesta

La arquitectura propuesta integra en una sola aplicación nativa la obtención del catálogo, la persistencia local, la geolocalización, el cálculo financiero, la navegación y el control por voz. El diseño original contemplaba Clean Architecture con un patrón de presentación MVVM, capas de dominio y datos separadas por interfaces y el uso de Retrofit para el consumo de servicios web; estos elementos no se implementaron. La versión actual organiza el código en paquetes por responsabilidad: las pantallas de Jetpack Compose consultan un repositorio único (`GasolineraRepository`) que mantiene el estado observable mediante `mutableStateOf`, coordina Room y los servicios externos, y las llamadas de red se realizan con `HttpURLConnection`.

### 2.2.1 Arquitectura Física

La arquitectura física describe los nodos de ejecución y las conexiones entre el dispositivo y los servicios externos. La aplicación se instala y ejecuta íntegramente en el dispositivo Android; allí residen la base de datos local y el acceso a los sensores. Las únicas dependencias de red son la API de la CRE, el servicio de rutas OSRM, el servicio de geocodificación de ciudades, el proveedor de teselas MapTiler para el mapa base y la aplicación Google Maps. La clave de acceso a MapTiler se lee en compilación desde el archivo local `local.properties` (propiedad `maptiler.key`), que no se versiona, y se expone a la aplicación mediante `BuildConfig`.

```plantuml
@startuml
skinparam monochrome true
skinparam shadowing false
skinparam defaultFontName "Times New Roman"
title Diagrama de Despliegue - ZitGas
left to right direction

node "Dispositivo Android (API 24 o superior)" as DEV {
  artifact "ZitGas.apk" as APK
  node "zitgas_room.db\n(SQLite / Room)" <<database>> as DB
  node "Sensores y periféricos" as SEN {
    component "Receptor GPS /\nLocationManager\n(fused, GPS y red)" as GPS
    component "Sensor de luz" as LUZ
    component "Acelerómetro y\nmagnetómetro" as MAG
    component "Micrófono" as MIC
    component "Altavoz" as SPK
  }
  node "Servicios de voz del sistema" as VOZ {
    component "SpeechRecognizer (STT)" as STT
    component "TextToSpeech (TTS)" as TTS
  }
  artifact "Google Maps (app)" as GMAPS
}

node "Servidor de datos CRE\n(API REST)" <<server>> as CRE
node "Servidor OSRM\n(Routing API)" <<server>> as OSRM
node "Servicio de geocodificación\n(Nominatim)" <<server>> as GEO
node "Servidor de teselas\n(MapTiler, streets-v2)" <<server>> as TILES

APK -- DB : lectura / escritura\n(Room)
APK ..> GPS : <<usa>>
APK ..> LUZ : <<usa>>
APK ..> MAG : <<usa>>
APK ..> STT : <<usa>>
APK ..> TTS : <<usa>>
MIC --> STT : audio
TTS --> SPK : audio
APK ..> GMAPS : Intent de navegación
APK -- CRE : HTTPS GET\n(catálogo y precios)
APK -- OSRM : HTTPS GET\n(ruta y maniobras)
APK -- GEO : HTTPS GET\n(autocompletado)
APK -- TILES : HTTPS GET\n(mapa base)
@enduml
```

### 2.2.2 Arquitectura Lógica

La arquitectura lógica organiza el código en los siguientes paquetes de `com.example.zitgas`. El paquete `screens` y los archivos `Navigation.kt` y `Components.kt` forman la presentación con Jetpack Compose; `ui.theme` define el tema visual. `Models.kt` contiene las entidades de dominio y `CalculosEngine.kt` las reglas de cálculo, sin dependencia de Android. `GasolineraRepository.kt` es el repositorio único que conserva el estado y coordina el acceso a datos. El paquete `data` agrupa `data.room` (entidades, DAO, base de datos y mapeadores), `data.api` (CRE, OSRM y geocodificación), `data.map` (`TileSources`: fuente de teselas MapTiler en estilo claro y oscuro y texto de atribución), `data.location`, `data.voice`, `data.sensors` y `data.vehicles`. No existen las capas `ui.viewmodel`, `domain.usecase` ni `domain.repository` del diseño original.

```plantuml
@startuml
skinparam monochrome true
skinparam shadowing false
skinparam defaultFontName "Times New Roman"
title Diagrama de Paquetes - Estructura real

package "Presentación" as P {
  package "screens" as P1
  package "ui.components" as P2
  package "ui.theme" as P3
  package "navigation (Navigation.kt)" as P5
}

package "Lógica de negocio" as D {
  package "Models.kt" as D1
  package "CalculosEngine.kt" as D4
}

package "Estado y repositorio" as R {
  package "GasolineraRepository.kt" as R1
}

package "data" as DA {
  package "data.room\n(Entity, DAO, Database, Mappers)" as DA1
  package "data.api\n(CRE, OSRM, Geocodificación)" as DA2
  package "data.map\n(TileSources)" as DA7
  package "data.location" as DA3
  package "data.voice\n(STT / TTS)" as DA4
  package "data.sensors" as DA5
  package "data.vehicles" as DA6
}

P1 ..> P2
P1 ..> P3
P1 ..> P5
P1 ..> R1
P1 ..> D4
P1 ..> DA2
P1 ..> DA7
P1 ..> DA6
P1 ..> DA5
P1 ..> DA4
DA4 ..> R1
DA4 ..> D4
D4 ..> D1
R1 ..> D1
R1 ..> DA1
R1 ..> DA2
R1 ..> DA3
DA1 ..> D1
@enduml
```

### 2.2.3 Modelo de Datos

El modelo de datos relacional local se almacena en una base SQLite administrada por Room. La tabla central es la de gasolineras (`gasolineras`), de la cual dependen las evaluaciones de servicio, los reportes de saturación y el historial de cálculos. La tabla de vehículos registra el perfil del usuario y se relaciona con el historial de cálculos.

**Diagrama Entidad-Relación**

```plantuml
@startuml
skinparam monochrome true
skinparam shadowing false
skinparam defaultFontName "Times New Roman"
title Diagrama Entidad-Relación - zitgas_room.db
hide circle
skinparam linetype ortho

entity "gasolineras" as estaciones {
  * id : INTEGER <<PK>>
  --
  * nombre : TEXT
  * marca : TEXT
  * direccion : TEXT
  * municipio : TEXT
  precio_regular : REAL
  precio_premium : REAL
  precio_diesel : REAL
  * distancia_desvio_ida_km : REAL
  * activa : INTEGER
  place_id_cre : INTEGER
  * cre_id : TEXT
  latitud : REAL
  longitud : REAL
  * es_dato_api : INTEGER
  * es_dato_semilla : INTEGER
}

entity "evaluaciones_servicio" as evaluaciones {
  * id : INTEGER <<PK>>
  --
  * gasolinera_id : INTEGER <<FK>>
  * atencion : INTEGER
  * limpieza : INTEGER
  * rapidez : INTEGER
  * comentario : TEXT
  * fecha : TEXT
  * es_dato_semilla : INTEGER
}

entity "reportes_saturacion" as reportes {
  * id : INTEGER <<PK>>
  --
  * gasolinera_id : INTEGER <<FK>>
  * vehiculos_en_espera : INTEGER
  * espera_minutos : INTEGER
  * fecha_hora : TEXT
  * es_dato_semilla : INTEGER
}

entity "vehiculos" as vehiculos {
  * id : INTEGER <<PK>>
  --
  * marca : TEXT
  * modelo : TEXT
  * anio : INTEGER
  * rendimiento_km_l : REAL
  * capacidad_tanque_l : REAL
  * combustible_preferido : TEXT
  * litros_habituales : REAL
}

entity "historial_calculos" as historial {
  * id : INTEGER <<PK>>
  --
  * vehiculo_id : INTEGER <<FK>>
  * estacion_id : INTEGER <<FK>>
  * nombre_estacion : TEXT
  * vehiculo_descripcion : TEXT
  * combustible : TEXT
  * litros : REAL
  * precio_litro : REAL
  * costo_total : REAL
  * fecha_hora : TEXT
}

estaciones ||--o{ evaluaciones : "recibe\nON DELETE CASCADE"
estaciones ||--o{ reportes : "registra\nON DELETE CASCADE"
estaciones ||--o{ historial : "es evaluada en\nON DELETE CASCADE"
vehiculos ||--o{ historial : "genera\nON DELETE CASCADE"
@enduml
```

**Diagrama de Clases de los modelos principales**

```plantuml
@startuml
skinparam monochrome true
skinparam shadowing false
skinparam defaultFontName "Times New Roman"
title Diagrama de Clases 1 de 2 - Modelo de dominio
hide empty members

enum TipoCombustible {
  REGULAR
  PREMIUM
  DIESEL
}

enum NivelSaturacion {
  BAJA
  MEDIA
  ALTA
}

enum OrigenDato {
  DATO_FICTICIO
  DATO_API_CRE
  OBSERVACION_USUARIO
  RESULTADO_CALCULADO
}

class Gasolinera {
  - id : Int
  - nombre : String
  - marca : String
  - direccion : String
  - municipio : String
  - precioRegular : Double
  - precioPremium : Double
  - precioDiesel : Double
  - distanciaDesvioIdaKm : Double
  - activa : Boolean
  - placeIdCre : Int
  - creId : String
  - latitud : Double
  - longitud : Double
  - esDatoApi : Boolean
  - esDatoSemilla : Boolean
  + /origenDato : OrigenDato
  + precioPorCombustible(tipo : TipoCombustible) : Double
  + tieneAlMenosUnCombustibleValido() : Boolean
}

class EvaluacionServicio {
  - id : Int
  - gasolineraId : Int
  - atencion : Int
  - limpieza : Int
  - rapidez : Int
  - comentario : String
  - fecha : String
  - esDatoSemilla : Boolean
}

class ReporteSaturacion {
  - id : Int
  - gasolineraId : Int
  - vehiculosEnEspera : Int
  - esperaMinutos : Int
  - fechaHora : String
  - esDatoSemilla : Boolean
}

class VehiculoUsuario {
  - id : Int
  - marca : String
  - modelo : String
  - anio : Int
  - rendimientoKmL : Double
  - capacidadTanqueLitros : Double
  - combustiblePreferido : TipoCombustible
  - litrosHabitualesCarga : Double
}

class HistorialCalculo {
  - id : Int
  - vehiculoId : Int
  - estacionId : Int
  - nombreEstacion : String
  - vehiculoDescripcion : String
  - combustible : TipoCombustible
  - litros : Double
  - precioLitro : Double
  - costoTotal : Double
  - fechaHora : String
}

class ConfiguracionUbicacion {
  - nombreZona : String
  - latitud : Double
  - longitud : Double
  - radioKm : Double
}

class ResultadoDesvio {
  - precioLitro : Double
  - litrosSolicitados : Double
  - rendimientoKmL : Double
  - costoCarga : Double
  - distanciaExtraTotalKm : Double
  - litrosConsumidosDesvio : Double
  - costoExtraDesvio : Double
  - costoTotalEstimado : Double
  - posicionRanking : Int
  - tieneEmpate : Boolean
}

Gasolinera "1" *-- "0..*" EvaluacionServicio : recibe
Gasolinera "1" *-- "0..*" ReporteSaturacion : registra
Gasolinera "1" o-- "0..*" HistorialCalculo : es evaluada en
VehiculoUsuario "1" o-- "0..*" HistorialCalculo : genera
Gasolinera ..> TipoCombustible : precioPorCombustible
ReporteSaturacion ..> NivelSaturacion : clasifica
ResultadoDesvio "*" --> "1" Gasolinera : evalúa
ResultadoDesvio ..> VehiculoUsuario : usa rendimiento
ConfiguracionUbicacion "1" <.. "*" Gasolinera : distancia desde
@enduml
```

```plantuml
@startuml
skinparam monochrome true
skinparam shadowing false
skinparam defaultFontName "Times New Roman"
title Diagrama de Clases 2 de 2 - Servicios de cálculo y resultados
left to right direction
hide empty members

enum TipoCombustible
enum NivelSaturacion
enum SemaforoPrecio {
  VERDE
  AMARILLO
  ROJO
}

enum CriterioRecomendacion {
  MENOR_PRECIO
  MENOR_COSTO_ESTIMADO
  MEJOR_ATENCION
  MENOR_ESPERA
}

class Gasolinera
class EvaluacionServicio
class ResultadoDesvio

class ResultadoRecomendacion {
  - criterio : CriterioRecomendacion
  - hayDatosSuficientes : Boolean
  - estacionesSugeridas : List<Gasolinera>
  - valorDestacado : String
  - explicacionDetallada : String
}

class EstadisticaCombustible {
  - combustible : TipoCombustible
  - cantidadEstacionesValidas : Int
  - precioMinimo : Double
  - precioMaximo : Double
  - precioPromedio : Double
}

class MejorEvaluadaResultado {
  - promedioMaximo : Double
  - estacionesEmpatadas : List<Gasolinera>
}

class RutaConduccion {
  - puntosPolilinea : List<Pair<Double, Double>>
  - distanciaTotalKm : Double
  - duracionMinutos : Int
}

class PasoRutaNavegacion {
  - instruccion : String
  - distanciaMetros : Double
  - latitud : Double
  - longitud : Double
}

class CalculosEngine <<utility>> {
  + calcularCostoCarga(litros : Double, precioPorLitro : Double) : Double
  + calcularDistanciaExtraTotal(desvioIdaKm : Double) : Double
  + calcularLitrosConsumidosDesvio(distanciaExtraTotalKm : Double, rendimientoKmL : Double) : Double
  + calcularCostoExtraDesvio(litrosConsumidosDesvio : Double, precioPorLitro : Double) : Double
  + calcularCostoTotalEstimado(costoCarga : Double, costoExtraDesvio : Double) : Double
  + calcularCalificacionIndividual(atencion : Int, limpieza : Int, rapidez : Int) : Double
  + calcularPromedioServicioEstacion(evaluacionesEstacion : List<EvaluacionServicio>) : Double?
  + obtenerEstacionesMejorEvaluadas(gasolineras : List<Gasolinera>, todasEvaluaciones : List<EvaluacionServicio>) : MejorEvaluadaResultado?
  + calcularEstadisticasCombustible(gasolineras : List<Gasolinera>, combustible : TipoCombustible) : EstadisticaCombustible
  + compararDesvios(gasolineras : List<Gasolinera>, combustible : TipoCombustible, litros : Double, rendimientoKmL : Double) : List<ResultadoDesvio>
  + generarRecomendacion(criterio : CriterioRecomendacion, gasolineras : List<Gasolinera>, evaluaciones : List<EvaluacionServicio>) : ResultadoRecomendacion
  + clasificarSemaforoPrecio(precioEstacion : Double?, promedioCombustible : Double?) : SemaforoPrecio?
  + clasificarSaturacion(vehiculosEnEspera : Int) : NivelSaturacion
}

class OsrmRoutingService <<service>> {
  + calcularRutaConduccion(latOrigen : Double, lonOrigen : Double, latDestino : Double, lonDestino : Double, nombreDestino : String) : RutaConduccion
  + calcularDesviacionRutaMetros(latUsuario : Double, lonUsuario : Double, puntosPolilinea : List<Pair<Double, Double>>) : Double
}

CalculosEngine ..> Gasolinera : usa
CalculosEngine ..> EvaluacionServicio : usa
CalculosEngine ..> ResultadoDesvio : produce
CalculosEngine ..> ResultadoRecomendacion : produce
CalculosEngine ..> EstadisticaCombustible : produce
CalculosEngine ..> MejorEvaluadaResultado : produce
CalculosEngine ..> SemaforoPrecio : produce
CalculosEngine ..> NivelSaturacion : produce
ResultadoRecomendacion "1" --> "1" CriterioRecomendacion : criterio
RutaConduccion "1" *-- "1..*" PasoRutaNavegacion : contiene
OsrmRoutingService ..> RutaConduccion : produce
@enduml
```

**Reglas de negocio e integridad del modelo de datos**

Las reglas de integridad del modelo son las siguientes. Cada tabla posee una llave primaria entera autogenerada. Las tablas de evaluaciones y de reportes de saturación poseen una llave foránea hacia la tabla de estaciones, con la acción de eliminación en cascada, de modo que si una estación fuese retirada del almacenamiento se eliminarían automáticamente sus registros dependientes y no quedarían referencias huérfanas. El historial de cálculos posee dos llaves foráneas, una hacia la estación y otra hacia el vehículo, ambas con eliminación en cascada.

Las reglas de negocio son las siguientes. Desde la interfaz de usuario no existe ninguna operación de eliminación de estaciones, aunque sí es posible registrar y editar estaciones manualmente; los DAO conservan operaciones de borrado que la interfaz y el repositorio no exponen, salvo la eliminación de registros semilla durante la sincronización con la API, que además actualiza los precios del catálogo. Al sincronizar, las estaciones se identifican por el identificador numérico de la CRE (`place_id_cre`), de modo que la actualización de precios conserva las evaluaciones y los reportes ya registrados. Los precios deben ser mayores que cero para participar en comparaciones. Las calificaciones de servicio deben estar en el rango de uno a cinco. El rendimiento del vehículo debe ser mayor que cero.

### 2.2.4 Diagrama de Componentes

El diagrama de componentes general presenta los elementos de software del sistema y las interfaces que se ofrecen y requieren entre sí.

```plantuml
@startuml
skinparam monochrome true
skinparam shadowing false
skinparam defaultFontName "Times New Roman"
title Diagrama de Componentes General - ZitGas

package "ZitGas (Aplicación Android)" {
  component "Interfaz de Usuario\n(screens, Components)" as UI
  component "Navegación\n(Navigation.kt)" as NAV
  component "Motor de Cálculos\n(CalculosEngine)" as CALC
  component "GasolineraRepository\n(estado y coordinación)" as REPO
  component "Persistencia Local\n(Room / SQLite)" as ROOM
  component "CreApiService" as CRES
  component "OsrmRoutingService" as ROUTE
  component "CiudadGeocodingService" as GEOS
  component "CatalogoVehiculosService" as VEHS
  component "UbicacionGpsHelper" as LOC
  component "VozAsistenteHelper\n(STT / TTS)" as VOICE
  component "SensoresDispositivoHelper" as SENS
  component "TileSources\n(MapTiler claro / oscuro)" as TILES_C
}

node "API CRE" <<server>> as CRE
node "OSRM" <<server>> as OSRM
node "Geocodificación" <<server>> as GEO
node "fueleconomy.gov" <<server>> as FE
node "MapTiler" <<server>> as MT
node "Servicios Android\n(Location, Speech, TTS, Sensores)" as ANDR

UI --> NAV
UI --> REPO
UI --> CALC
UI --> ROUTE
UI --> GEOS
UI --> VEHS
UI --> SENS
UI --> VOICE
UI --> TILES_C
VOICE --> REPO
VOICE --> CALC
REPO --> ROOM
REPO --> CRES
REPO --> LOC

CRES ..> CRE : HTTPS
ROUTE ..> OSRM : HTTPS
GEOS ..> GEO : HTTPS
VEHS ..> FE : HTTPS
TILES_C ..> MT : HTTPS (teselas)
LOC ..> ANDR
VOICE ..> ANDR
SENS ..> ANDR
@enduml
```

---

# 3. DISEÑO DETALLADO

## 3.1 Descomposición en módulos

El sistema se descompone en módulos funcionales cohesivos con bajo acoplamiento. A continuación se detallan los tres módulos nucleares de ZitGas, especificando sus responsabilidades y sus modelos estáticos y dinámicos en notación UML formal.

### 3.1.1 Módulo de Mapeo, Directorio y Navegación Geolocalizada

Este módulo tiene la responsabilidad de sincronizar el catálogo nacional de estaciones desde la interfaz externa de la Comisión Reguladora de Energía, almacenarlo de manera persistente en SQLite mediante Room, mantener el rastreo continuo de la posición geográfica del conductor, ordenar el directorio de gasolineras por proximidad real, trazar la polilínea vial mediante el servicio OSRM, detectar desviaciones superiores a cien metros para ejecutar el recálculo automático de ruta y ofrecer tanto guía interna paso a paso como redirección inmediata hacia Google Maps. La presentación cartográfica se resuelve con OSMDroid sobre las teselas de MapTiler definidas en `TileSources`, tanto en el mapa de conducción como en el minimapa de Configuración, que además dibujan la ubicación del usuario y las gasolineras cercanas. La descarga completa del catálogo se dispara al iniciar la aplicación únicamente cuando la base local contiene menos de 200 estaciones de origen API.

**Diagrama de Componentes del Módulo de Mapeo y Directorio**

```plantuml
@startuml
skinparam monochrome true
skinparam shadowing false
skinparam defaultFontName "Times New Roman"
title Diagrama de Componentes - Módulo de Mapeo, Directorio y Navegación

package "Módulo de Mapeo y Directorio" {
  component "PantallaMapa /\nPantallaCatalogo\n(Compose UI)" as UI_MAP
  component "PantallaConfiguracion\n(Buscador y Minimapa)" as UI_CFG
  component "TileSources\n(MapTiler claro / oscuro y atribución)" as TILE_S
  component "GasolineraRepository\n(Coordinador Offline-First)" as REPO
  component "UbicacionGpsHelper\n(LocationListener Continuo)" as GPS_H
  component "CreApiService\n(Cliente CRE; calcularDistanciaKm por Haversine)" as CRE_S
  component "OsrmRoutingService\n(Trazado y Re-routing)" as OSRM_S
  component "CiudadGeocodingService\n(Autocompletado Zonas)" as GEO_S
  component "GasolineraDao\n(Room SQLite)" as DAO_G
}

UI_MAP --> REPO : consulta cercanas y observa posición (configuracionUbicacion)
UI_MAP --> OSRM_S : solicita polilínea y pasos
UI_MAP --> TILE_S : teselas según el tema
UI_CFG --> TILE_S : teselas del minimapa
UI_CFG --> REPO : consulta cercanas para marcadores
UI_CFG --> GEO_S : busca ciudades
UI_CFG --> REPO : actualiza zona activa y rastreo
REPO --> GPS_H : activa / detiene rastreo continuo
REPO --> DAO_G : lee / inserta lotes
REPO --> CRE_S : descarga catálogo nacional
node "API CRE" <<server>> as CRE_EXT
node "OSRM" <<server>> as OSRM_EXT
node "Geocodificación" <<server>> as GEO_EXT
CRE_S ..> CRE_EXT : HTTPS
OSRM_S ..> OSRM_EXT : HTTPS
GEO_S ..> GEO_EXT : HTTPS
node "MapTiler" <<server>> as MT_EXT
TILE_S ..> MT_EXT : HTTPS (teselas)
@enduml
```

**Diagrama de Secuencia del Módulo de Mapeo y Navegación**

```plantuml
@startuml
skinparam monochrome true
skinparam shadowing false
skinparam defaultFontName "Times New Roman"
title Diagrama de Secuencia - Trazado de Ruta y Recálculo Automático

actor "Conductor" as USR
participant "PantallaMapa" as UI
participant "UbicacionGpsHelper" as GPS
participant "GasolineraRepository" as REPO
participant "OsrmRoutingService" as OSRM
participant "VozAsistenteHelper" as VOZ

USR -> UI : Selecciona estación cercana y pulsa Conducir
activate UI
UI -> REPO : activarRastreoGpsContinuo()
REPO -> GPS : iniciarRastreoContinuo()
activate GPS
GPS --> REPO : onUbicacionCambiada(lat, lon)
REPO --> UI : actualiza configuracionUbicacion
UI -> OSRM : calcularRutaConduccion(origen, destino)
activate OSRM
OSRM --> UI : RutaConduccion(polilinea, distanciaKm, pasos)
deactivate OSRM
UI -> VOZ : hablar(instruccionInicial)
activate VOZ
VOZ --> USR : Reproduce audio de primera maniobra
deactivate VOZ

loop Monitoreo GPS continuo (mínimo 4 s y desplazamiento >= 8 m)
  GPS --> REPO : nuevaUbicacion(latActual, lonActual)
  REPO --> UI : notifica nueva coordenada
  UI -> OSRM : calcularDesviacionRutaMetros(latActual, lonActual, polilinea)
  activate OSRM
  OSRM --> UI : desviacionMetros
  deactivate OSRM
  alt desviacionMetros > 100.0 m y >= 8 s desde el último recálculo
    UI -> VOZ : hablar("Te desviaste de la ruta, recalculando")
    UI -> OSRM : calcularRutaConduccion(ubicacionActual, destino)
    activate OSRM
    OSRM --> UI : nuevaRutaConduccion
    deactivate OSRM
    UI -> VOZ : hablar(nuevaInstruccionInicial)
  else distanciaAlSiguientePaso <= 45.0 m
    UI -> UI : incrementa pasoActualIdx
    UI -> VOZ : hablar(instruccionSiguientePaso)
  else distanciaAlDestino <= 35.0 m
    UI -> VOZ : hablar("Has llegado a tu destino")
    UI -> UI : finaliza modoConduccionGuiada
  end
end
deactivate GPS
deactivate UI
@enduml
```

**Diagrama de Actividad del Módulo de Mapeo y Navegación**

```plantuml
@startuml
skinparam monochrome true
skinparam shadowing false
skinparam defaultFontName "Times New Roman"
title Diagrama de Actividad - Flujo de Localización y Guía Vial

start
:Iniciar pantalla de Mapa y Conducción;
if (¿Permiso de ubicación concedido?) then (Sí)
  :Activar escucha continua de GPS;
else (No)
  :Usar zona configurada por buscador o minimapa;
endif
:Obtener estaciones activas desde Room;
:Calcular distancia Haversine y ordenar por proximidad;
:Mostrar estación más cercana seleccionada;
:Solicitar ruta vial a OSRM;
if (¿Respuesta OSRM exitosa?) then (Sí)
  :Dibujar polilínea por calles y cargar maniobras;
else (No)
  :Trazar vector geodésico de respaldo por rumbo cardinal;
endif
if (¿Usuario elige Google Maps externo?) then (Sí)
  :Lanzar Intent implícito hacia Google Maps;
  stop
else (Conducción interna)
  :Anunciar primera indicación mediante TTS;
  repeat
    :Recibir nueva coordenada GPS;
    if (¿Distancia a polilínea > 100 m y >= 8 s desde el último recálculo?) then (Sí)
      :Avisar desvío y recalcular ruta en OSRM;
    else (No)
      if (¿Distancia a siguiente giro <= 45 m?) then (Sí)
        :Avanzar paso y dictar maniobra por voz;
      endif
    endif
  repeat while (¿Distancia al destino > 35 m y guía activa?) is (Sí)
  :Anunciar llegada a la estación y cerrar guía;
endif
stop
@enduml
```

### 3.1.2 Módulo de Calculadora Financiera de Desvíos y Perfil Vehicular

Este módulo tiene la responsabilidad de administrar en la base de datos local Room el registro técnico del automóvil del conductor (marca, modelo, año, capacidad de tanque, combustible preferido y litros habituales de carga) mediante la entidad relacional `vehiculos`, deducir su rendimiento combinado en kilómetros por litro mediante el catálogo automotriz integrado o consulta externa, ejecutar el modelo matemático financiero que determina el costo total real de abastecimiento sumando el importe del combustible cargado más el costo monetario del combustible consumido en el trayecto redondo de desvío, y persistir el historial de cálculos realizados en la tabla relacional `historial_calculos`.

**Diagrama de Componentes del Módulo de Calculadora Financiera**

```plantuml
@startuml
skinparam monochrome true
skinparam shadowing false
skinparam defaultFontName "Times New Roman"
title Diagrama de Componentes - Módulo de Calculadora Financiera y Vehículo

package "Módulo Financiero y Vehicular" {
  component "PantallaMiVehiculo\n(Compose UI)" as UI_VEH
  component "PantallaCalculadoraDesvios /\nPantallaInicio\n(Compose UI)" as UI_CALC
  component "CatalogoVehiculosService\n(Deducción km/L)" as CAT_V
  component "CalculosEngine\n(Motor Matemático)" as ENG
  component "GasolineraRepository\n(Estado Vehículo, Precios e Historial)" as REPO_V
  component "VehiculoDao\n(Room SQLite v2)" as DAO_VEH
  component "HistorialCalculoDao\n(Room SQLite v2)" as DAO_HIST
}

UI_VEH --> CAT_V : investiga rendimiento km/L
UI_VEH --> REPO_V : guarda VehiculoUsuario y lee historial
REPO_V --> DAO_VEH : persiste / actualiza perfil vehicular
REPO_V --> DAO_HIST : inserta / consulta historial_calculos
UI_CALC --> REPO_V : lee vehículo, cercanas y registra cálculo
UI_CALC --> ENG : ejecuta compararDesvios()
@enduml
```

**Diagrama de Secuencia del Módulo de Calculadora Financiera**

```plantuml
@startuml
skinparam monochrome true
skinparam shadowing false
skinparam defaultFontName "Times New Roman"
title Diagrama de Secuencia 1 de 2 - Registro vehicular
actor "Conductor" as USR
participant "PantallaMiVehiculo" as UI_V
participant "CatalogoVehiculosService" as SVC_V
participant "GasolineraRepository" as REPO
participant "VehiculoDao (Room)" as DAO_V

USR -> UI_V : Ingresa marca, modelo y año y pulsa Investigar
activate UI_V
UI_V -> SVC_V : investigarRendimientoVehiculo(marca, modelo, anio)
activate SVC_V
SVC_V --> UI_V : EspecificacionVehiculo(rendimientoKmL, combustible)
deactivate SVC_V
USR -> UI_V : Confirma litros habituales y pulsa Guardar
UI_V -> REPO : guardarVehiculoUsuario(vehiculo)
activate REPO
REPO -> DAO_V : actualizar(VehiculoEntity) / insertar(VehiculoEntity)
activate DAO_V
DAO_V --> REPO : idVehiculo
deactivate DAO_V
REPO --> UI_V : actualiza estado reactivo
deactivate REPO
deactivate UI_V
@enduml
```

```plantuml
@startuml
skinparam monochrome true
skinparam shadowing false
skinparam defaultFontName "Times New Roman"
title Diagrama de Secuencia 2 de 2 - Cálculo real e historial en Room
actor "Conductor" as USR
participant "PantallaCalculadoraDesvios" as UI_C
participant "GasolineraRepository" as REPO
participant "CalculosEngine" as CALC
participant "HistorialCalculoDao (Room)" as DAO_H

USR -> UI_C : Consulta mejor opción y guarda cálculo
activate UI_C
UI_C -> REPO : obtenerGasolinerasCercanas() y vehiculoUsuario
activate REPO
REPO --> UI_C : listaEstaciones, vehiculo
deactivate REPO
UI_C -> CALC : compararDesvios(listaEstaciones, combustible, litros, rendimientoKmL)
activate CALC
loop Para cada estación activa con precio válido
  CALC -> CALC : costoCarga = litros * precioLitro
  CALC -> CALC : distIdaVuelta = distanciaDesvioIdaKm * 2.0
  CALC -> CALC : litrosDesvio = distIdaVuelta / rendimientoKmL
  CALC -> CALC : costoExtra = litrosDesvio * precioLitro
  CALC -> CALC : costoTotal = costoCarga + costoExtra
end
CALC -> CALC : ordena ascendente por costoTotal y asigna ranking
CALC --> UI_C : List<ResultadoDesvio>
deactivate CALC
UI_C -> REPO : registrarCalculoEnHistorial(mejorEstacion, combustible, litros, precio, costoTotal)
activate REPO
REPO -> DAO_H : insertar(HistorialCalculoEntity)
activate DAO_H
DAO_H --> REPO : idCalculo
deactivate DAO_H
REPO --> UI_C : actualiza listaHistorialCalculos
deactivate REPO
UI_C --> USR : Muestra estación óptima, ahorro neto e historial actualizado
deactivate UI_C
@enduml
```

**Diagrama de Actividad del Módulo de Calculadora Financiera**

```plantuml
@startuml
skinparam monochrome true
skinparam shadowing false
skinparam defaultFontName "Times New Roman"
title Diagrama de Actividad - Evaluación Financiera de Desvío y Registro en Historial

start
:Obtener perfil activo de VehiculoUsuario desde Room;
if (¿Vehículo tiene rendimiento km/L > 0?) then (No)
  :Buscar marca y modelo en catálogo automotriz;
  if (¿Existe coincidencia en catálogo o API?) then (Sí)
    :Asignar rendimiento combinado deducido;
  else (No)
    :Solicitar captura manual de km/L (> 0);
  endif
  :Persistir VehiculoEntity en tabla vehiculos (Room);
else (Sí)
endif
:Leer litros deseados y tipo de combustible;
:Filtrar estaciones cercanas activas con precio > 0;
if (¿Existen estaciones válidas?) then (No)
  :Mostrar aviso de datos insuficientes para ese combustible;
  stop
else (Sí)
  while (¿Quedan estaciones por evaluar?) is (Sí)
    :Calcular costo directo de carga (litros * precio);
    :Calcular distancia redonda (desvío ida * 2);
    :Calcular litros quemados en desvío (distancia / km/L);
    :Calcular costo monetario del desvío;
    :Sumar costo directo + costo de desvío = Costo Total Real;
  endwhile (No)
  :Ordenar resultados de menor a mayor Costo Total Real;
  :Identificar empates dentro de tolerancia numérica;
  :Presentar estación ganadora y ahorro neto al conductor;
  if (¿Usuario o asistente por voz registra el cálculo?) then (Sí)
    :Insertar HistorialCalculoEntity en tabla historial_calculos (Room);
  endif
endif
stop
@enduml
```

### 3.1.3 Módulo de Asistente Inteligente de Control por Voz

Este módulo tiene la responsabilidad de gestionar los permisos de grabación de audio, capturar las expresiones habladas del conductor mediante el servicio de reconocimiento de voz del sistema operativo, normalizar el texto recibido para clasificar la intención semántica de la consulta, invocar los cálculos financieros o de proximidad correspondientes y sintetizar en español una respuesta hablada que justifique matemática y económicamente la recomendación emitida.

**Diagrama de Componentes del Módulo de Asistente de Voz**

```plantuml
@startuml
skinparam monochrome true
skinparam shadowing false
skinparam defaultFontName "Times New Roman"
title Diagrama de Componentes - Módulo de Asistente de Voz (STT / TTS)

package "Módulo de Control por Voz" {
  component "Barra Superior / Tarjeta Voz\n(Compose UI)" as UI_VOZ
  component "VozAsistenteHelper\n(Coordinador STT/TTS)" as HELPER_VOZ
    component "SpeechRecognizer\n(Android STT)" as STT_C
  component "TextToSpeech\n(Android TTS es-MX)" as TTS_C
}

component "GasolineraRepository" as REPO_EXT
component "CalculosEngine" as CALC_EXT
component "Navigation.kt\n(ZitGasApp)" as NAV_EXT

UI_VOZ --> HELPER_VOZ : escucharConsulta()
HELPER_VOZ --> STT_C : inicia captura de audio
STT_C --> HELPER_VOZ : texto reconocido
note "procesarConsulta(texto)\n(normaliza e identifica intención)" as NOTA_PROC
HELPER_VOZ .. NOTA_PROC
HELPER_VOZ --> REPO_EXT : obtiene cercanas y vehículo
HELPER_VOZ --> CALC_EXT : calcula ahorro y desvíos
HELPER_VOZ --> NAV_EXT : onNavegar(Pantalla.Mapa) si pide ruta
HELPER_VOZ --> TTS_C : hablar(justificacionFinanciera)
@enduml
```

**Diagrama de Secuencia del Módulo de Asistente de Voz**

```plantuml
@startuml
skinparam monochrome true
skinparam shadowing false
skinparam defaultFontName "Times New Roman"
title Diagrama de Secuencia - Consulta Hablada y Respuesta Justificada

actor "Conductor" as USR
participant "Interfaz Compose" as UI
participant "VozAsistenteHelper" as VOZ
participant "SpeechRecognizer" as STT
participant "GasolineraRepository" as REPO
participant "CalculosEngine" as CALC
participant "TextToSpeech" as TTS

USR -> UI : Pulsa botón Hablar / Voz
activate UI
UI -> VOZ : escucharConsulta(context)
activate VOZ
VOZ -> STT : startListening(RecognizerIntent es-MX)
activate STT
USR -> STT : Pronuncia "¿Cuál gasolinera me conviene más?"
STT --> VOZ : onResults("Cuál gasolinera me conviene más")
deactivate STT

VOZ -> VOZ : normalizarTexto() e identificar intención
VOZ -> REPO : obtenerGasolinerasCercanas() y vehiculoUsuario
activate REPO
REPO --> VOZ : estacionesActivas, vehiculo
deactivate REPO

VOZ -> CALC : compararDesvios(estacionesActivas, combustible, litros, kmL)
activate CALC
CALC --> VOZ : rankingResultados
deactivate CALC

VOZ -> VOZ : construye explicación con precio, distancia y ahorro neto
VOZ -> TTS : speak(explicacionDetallada, QUEUE_FLUSH)
activate TTS
TTS --> USR : Reproduce respuesta hablada por altavoz
deactivate TTS
VOZ --> UI : devuelve texto de respuesta para mostrar en pantalla
deactivate VOZ
UI --> USR : Visualiza resumen escrito de respaldo
deactivate UI
@enduml
```

**Diagrama de Actividad del Módulo de Asistente de Voz**

```plantuml
@startuml
skinparam monochrome true
skinparam shadowing false
skinparam defaultFontName "Times New Roman"
title Diagrama de Actividad - Procesamiento de Consultas por Voz

start
:Conductor activa consulta por voz;
if (¿Permiso RECORD_AUDIO otorgado?) then (No)
  :Solicitar permiso de micrófono en tiempo de ejecución;
  if (¿Permiso concedido?) then (No)
    :Habilitar entrada rápida táctil de respaldo;
    stop
  endif
endif
:Detener cualquier locución previa de TTS;
:Capturar audio mediante SpeechRecognizer (es-MX);
if (¿Se reconoció texto válido?) then (No)
  :Informar error de escucha y permitir reintento;
  stop
else (Sí)
  :Normalizar texto (minúsculas y eliminación de acentos);
  if (¿Pregunta por datos del vehículo?) then (Sí)
    :Formular respuesta con marca, modelo y km/L;
  elseif (¿Pregunta por estación más cercana?) then (Sí)
    :Seleccionar primera estación por proximidad;
    :Formular respuesta con distancia exacta y tarifa;
  elseif (¿Pregunta por precio más barato por litro?) then (Sí)
    :Filtrar tarifa mínima del combustible solicitado;
    :Formular respuesta con precio por litro y distancia;
  else (Consulta de conveniencia / ahorro total)
    :Ejecutar cálculo de costo total real con desvío;
    :Comparar ganadora contra estación más cercana;
    :Formular justificación financiera con ahorro en pesos;
  endif
  if (¿Incluye orden de conducción o ruta?) then (Sí)
    :Navegar automáticamente a PantallaMapa con guía activa;
  endif
  :Sintetizar respuesta mediante motor TextToSpeech;
endif
stop
@enduml
```

## 3.2 Modelo de Navegación del Sistema

El modelo de navegación se centraliza en un contenedor raíz con cajón lateral y barra superior persistente. El gesto de deslizar para abrir el cajón está desactivado en las pantallas de Mapa y Configuración, porque el deslizamiento se reserva para mover el mapa y el minimapa; en ellas el menú se abre únicamente con el botón de menú de la barra superior. La pantalla inicial presenta únicamente la información operativa inmediata para el conductor, mientras que el acceso al resto de módulos y al panel de configuración se gestiona mediante transiciones de estado controladas por una clase sellada de rutas (`Pantalla`). El menú lateral permite acceder directamente a cualquier pantalla, por lo que el diagrama muestra únicamente la navegación contextual y el regreso a Inicio.

```plantuml
@startuml
skinparam monochrome true
skinparam shadowing false
skinparam defaultFontName "Times New Roman"
title Diagrama de Estados 1 de 2 - Inicio y menú lateral
left to right direction
[*] --> Inicio : Arranque en MainActivity
state "Inicio (Home Minimalista)" as Inicio
state "Mapa y Conducción" as Mapa
state "Mi Vehículo" as Vehiculo
state "Catálogo de Gasolineras" as Catalogo
state "Detalle de Estación" as Detalle
state "Precios y Rankings" as Rankings
state "Calculadora y Desvíos" as Calculadora
state "Recomendaciones" as Recomendaciones
state "Servicio y Evaluaciones" as Evaluaciones
state "Saturación y Espera" as Saturacion
state "Configuración" as Configuracion

Inicio --> Mapa : Conducir / Ver mapa / Orden de voz de ruta
Inicio --> Detalle : Tocar tarjeta de estación
Inicio --> Configuracion : Tocar chip de ubicación
Inicio --> Vehiculo : Tocar chip de vehículo
Inicio --> Catalogo : Menú lateral
Inicio --> Rankings : Menú lateral
Inicio --> Calculadora : Menú lateral
Inicio --> Recomendaciones : Menú lateral
Inicio --> Evaluaciones : Menú lateral
Inicio --> Saturacion : Menú lateral
Inicio --> [*] : Salir de la aplicación

Mapa --> Inicio : Menú lateral
Vehiculo --> Inicio : Menú lateral
Configuracion --> Inicio : Menú lateral
Calculadora --> Inicio : Menú lateral
Evaluaciones --> Inicio : Menú lateral
Saturacion --> Inicio : Menú lateral
Catalogo --> Inicio : Menú lateral
Rankings --> Inicio : Menú lateral
Recomendaciones --> Inicio : Menú lateral
Detalle --> Inicio : Menú lateral
@enduml
```

```plantuml
@startuml
skinparam monochrome true
skinparam shadowing false
skinparam defaultFontName "Times New Roman"
title Diagrama de Estados 2 de 2 - Flujo de estaciones
state "Catálogo de Gasolineras" as Catalogo
state "Detalle de Estación" as Detalle
state "Formulario Alta / Edición" as Formulario
state "Mapa y Conducción" as Mapa
state "Servicio y Evaluaciones" as Evaluaciones
state "Saturación y Espera" as Saturacion
state "Precios y Rankings" as Rankings
state "Recomendaciones" as Recomendaciones

Catalogo --> Detalle : Seleccionar estación
Catalogo --> Formulario : Botón flotante Agregar / Editar
Catalogo --> Mapa : Botón Conducir en tarjeta
Detalle --> Mapa : Ver en mapa / Conducir
Detalle --> Formulario : Editar estación
Detalle --> Evaluaciones : Ir a evaluaciones
Detalle --> Saturacion : Ir a reportes de espera
Detalle --> Catalogo : Volver al catálogo
Formulario --> Detalle : Guardado exitoso
Formulario --> Catalogo : Cancelar alta
Rankings --> Detalle : Seleccionar estación
Recomendaciones --> Detalle : Seleccionar estación sugerida
Mapa --> Detalle : Ver detalle de estación
@enduml
```

## 3.3 Interfaces de Usuario

Las interfaces de usuario se construyen de forma declarativa empleando Jetpack Compose y los componentes estandarizados de Material Design 3, garantizando adaptabilidad a distintos tamaños de pantalla, soporte nativo para modo claro y oscuro y jerarquía visual enfocada en reducir la carga cognitiva del conductor.

### 3.3.1 Pantalla de Inicio Minimalista (Home)

La pantalla de inicio se estructura mediante una lista vertical desplazable (`LazyColumn`) contenida dentro de un andamiaje (`Scaffold`) con barra superior (`TopAppBar`) y menú lateral (`ModalNavigationDrawer`). En la franja superior presenta dos fichas interactivas (`AssistChip`) que muestran la ubicación activa y el vehículo registrado con su rendimiento. Debajo se ubica una tarjeta destacada (`Card`) para el asistente de voz con un botón de acción primaria (`Button`) para activar el micrófono y fichas de consulta rápida (`SuggestionChip`) y un campo de texto (`OutlinedTextField`) para escribir la consulta cuando no se usa el micrófono. A continuación se dispone un selector horizontal de tipo de combustible (`FilterChip`), seguido de una tarjeta principal resaltada que expone la mejor opción financiera calculada para el vehículo del usuario con botones para escuchar la explicación o iniciar conducción. Finalmente se listan las tarjetas de las estaciones más cercanas ordenadas por distancia ascendente, cada una con insignia de semáforo (`Surface`) y botones de conducción interna y redirección a Google Maps.

`[Placeholder de Prototipo Visual: Figura 3.1 - Wireframe de Pantalla de Inicio Minimalista en Jetpack Compose]`

### 3.3.2 Pantalla de Mapa y Conducción Guiada

Esta interfaz presenta el visor cartográfico interactivo (`MapView` de OSMDroid, incrustado mediante `AndroidView`) a pantalla completa dentro de un contenedor (`Box`), y sobre él se superponen capas flotantes que no empujan ni redimensionan el mapa. Las teselas provienen de MapTiler (estilo `streets-v2` en modo claro y `streets-v2-dark` en modo oscuro) y la atribución "© MapTiler © OpenStreetMap contributors" se muestra de forma permanente en la parte inferior. En el mapa se dibuja la ruta vial con un contorno blanco bajo la polilínea, la posición del usuario como un círculo azul y cada gasolinera como un círculo con el color del semáforo de precio de Regular respecto al promedio de las estaciones mostradas (gris cuando no hay dato). Los marcadores no despliegan burbujas de información: al tocarlos seleccionan la estación y sus datos aparecen en la tarjeta inferior.

La capa superior contiene, cuando la guía está activa, un banner compacto (`Surface`) de una sola línea con la maniobra vigente y los botones "Más" (o "Menos") y de finalizar guía; al expandirlo muestra el destino, la distancia y el tiempo estimados, el rumbo actual de la brújula y los controles de paso anterior, repetir por voz y paso siguiente. Un indicador lineal de progreso (`LinearProgressIndicator`) aparece durante el cálculo o recálculo de la ruta. Cuando la guía está activa y el usuario arrastra el mapa, aparece un botón flotante (`SmallFloatingActionButton`) para volver a centrar en su ubicación. El mapa se centra al cambiar la estación seleccionada (sin guía) o la ubicación del usuario (con guía y seguimiento activo), y no en cada recomposición.

La capa inferior contiene el botón "Ocultar lista" / "Mostrar gasolineras" y, cuando está visible, un panel elevado con fichas horizontales ordenadas por cercanía (`FilterChip`) y una tarjeta resumen (`Card`) con las tarifas de la estación seleccionada y dos botones: conducir con guía por voz en ZitGas y abrir la ruta externa en Google Maps.

`[Placeholder de Prototipo Visual: Figura 3.2 - Wireframe de Pantalla de Mapa Interactivo y Banner de Guía por Voz]`

### 3.3.3 Pantalla de Configuración y Selección de Zona

Esta pantalla agrupa en tarjetas temáticas (`Card`) dispuestas sobre un contenedor desplazable (`Column` con `verticalScroll`) todos los ajustes técnicos retirados del inicio. La primera tarjeta controla la ubicación: incluye un interruptor (`Switch`) para el monitoreo continuo de GPS, un campo de texto con contorno (`OutlinedTextField`) para buscar ciudades con lista desplegable de coincidencias autocompletadas, un botón secundario (`OutlinedButton`) que despliega un minimapa interactivo para elegir coordenadas con un toque y un control deslizante (`Slider`) para definir el radio de búsqueda en kilómetros (entre 5 y 100 km). El minimapa (`MapView` dentro de una tarjeta) usa las mismas teselas de MapTiler según el tema claro u oscuro y muestra debajo la atribución; dibuja la ubicación guardada como un círculo azul y las gasolineras cercanas con el color del semáforo de precio de Regular. Se centra únicamente cuando cambia la ubicación guardada (por el buscador, una sugerencia o un toque en el mapa) y, mientras el dedo está sobre el mapa, solicita al contenedor que no desplace la página. La segunda tarjeta agrupa los interruptores de respuestas por voz, modo oscuro manual y modo oscuro automático gobernado por el sensor de luz ambiental. La tercera tarjeta muestra el estado del catálogo nacional almacenado en Room y el botón de actualización completa desde la API de la CRE.

`[Placeholder de Prototipo Visual: Figura 3.3 - Wireframe de Panel de Configuración con Buscador de Ciudad y Minimapa]`

## 3.4 Tipografía y Estilo de Colores

El sistema visual se basa en Material Design 3. El tema (`ZitGasTheme`) activa por defecto el color dinámico en Android 12 o superior; en versiones anteriores, o si se desactiva, se emplea la paleta predeterminada del proyecto (modo claro: `Purple40`, `PurpleGrey40`, `Pink40`; modo oscuro: `Purple80`, `PurpleGrey80`, `Pink80`). La tipografía usa la familia predeterminada del sistema y solo redefine el estilo `bodyLarge` (16sp, regular, interlineado de 24sp); los demás estilos conservan los valores de Material 3.

Los colores semánticos fijos que se usan para la clasificación de precios, los niveles de saturación y la guía de conducción son los siguientes:

| Rol de Color | Valor (Hexadecimal) | Uso en la Interfaz |
|---|---|---|
| Semántico Verde (Bajo) | `#2E7D32` | Semáforo de precio barato (< promedio -2%) y saturación baja |
| Semántico Ámbar (Medio) | `#F57F17` | Semáforo de precio promedio (±2%) y saturación media |
| Semántico Rojo (Alto) | `#C62828` | Semáforo de precio caro (> promedio +2%) y saturación alta |
| Verde de guía | `#15803D` | Banner superior de conducción guiada |
| Ámbar de recálculo | `#D97706` | Banner durante el recálculo de ruta por desvío |

Estos valores se aplican igual en modo claro y oscuro; no se encontraron variantes específicas para modo oscuro en el código.

En el mapa de conducción y en el minimapa se emplean además los siguientes colores, que no cambian con el tema; lo único que cambia con el tema es el estilo de las teselas (`streets-v2` o `streets-v2-dark`):

| Elemento del mapa | Valor (Hexadecimal) | Uso |
|---|---|---|
| Usuario | `#2563EB` | Posición del usuario y ubicación guardada en el minimapa |
| Gasolinera barata | `#16A34A` | Semáforo de precio de Regular por debajo del promedio |
| Gasolinera promedio | `#F59E0B` | Semáforo de precio de Regular dentro del promedio |
| Gasolinera cara | `#DC2626` | Semáforo de precio de Regular por encima del promedio |
| Gasolinera sin dato | `#6B7280` | Estación sin precio de Regular |
| Ruta con guía activa | `#16A34A` | Polilínea durante la conducción guiada |
| Ruta sin guía | `#2563EB` | Polilínea de la ruta mostrada |
| Contorno de ruta | `#FFFFFF` | Contorno blanco bajo la polilínea |

---

# 4. DICCIONARIO DE DATOS

## 4.1 Entidades Principales

A continuación se especifican las estructuras físicas de las tablas principales gestionadas en SQLite a través de Room.

### Tabla: `gasolineras`

| Campo | Tipo SQLite | Atributos y Restricciones | Descripción |
|---|---|---|---|
| `id` | `INTEGER` | `PRIMARY KEY AUTOINCREMENT NOT NULL` | Identificador único interno de la estación en la base local. |
| `nombre` | `TEXT` | `NOT NULL` | Razón social o nombre comercial de la gasolinera. |
| `marca` | `TEXT` | `NOT NULL` | Franquicia o marca comercial deducida o registrada. |
| `direccion` | `TEXT` | `NOT NULL` | Domicilio o referencia de coordenadas y permiso regulatorio. |
| `municipio` | `TEXT` | `NOT NULL` | Municipio o zona geográfica asociada al registro. |
| `precio_regular` | `REAL` | `NULL` | Precio vigente por litro de gasolina Regular en pesos mexicanos. |
| `precio_premium` | `REAL` | `NULL` | Precio vigente por litro de gasolina Premium en pesos mexicanos. |
| `precio_diesel` | `REAL` | `NULL` | Precio vigente por litro de Diésel en pesos mexicanos. |
| `distancia_desvio_ida_km` | `REAL` | `NOT NULL` | Distancia calculada en kilómetros desde la posición activa del usuario. |
| `activa` | `INTEGER` | `NOT NULL DEFAULT 1` | Bandera booleana (`1` activa, `0` inactiva) para incluirla en cálculos. |
| `place_id_cre` | `INTEGER` | `NULL`, sin índice declarado | Identificador numérico único asignado por la API de la CRE. |
| `cre_id` | `TEXT` | `NOT NULL` | Código oficial del permiso de expendio otorgado por la CRE. |
| `latitud` | `REAL` | `NULL` | Latitud geográfica en grados decimales (WGS84). |
| `longitud` | `REAL` | `NULL` | Longitud geográfica en grados decimales (WGS84). |
| `es_dato_api` | `INTEGER` | `NOT NULL DEFAULT 0` | Indica si el registro proviene de sincronización oficial (`1`) o captura manual (`0`). |
| `es_dato_semilla` | `INTEGER` | `NOT NULL` | Indica si el registro es un dato ficticio de semilla (`1`), eliminado durante la sincronización con la API. |

### Tabla: `vehiculos`

| Campo | Tipo SQLite | Atributos y Restricciones | Descripción |
|---|---|---|---|
| `id` | `INTEGER` | `PRIMARY KEY AUTOINCREMENT NOT NULL` | Identificador único del vehículo registrado por el conductor. |
| `marca` | `TEXT` | `NOT NULL` | Fabricante del vehículo (por ejemplo, Nissan, Chevrolet, Toyota). |
| `modelo` | `TEXT` | `NOT NULL` | Nombre del modelo comercial del vehículo. |
| `anio` | `INTEGER` | `NOT NULL` | Año modelo del automóvil comprendido entre 1970 y 2030. |
| `rendimiento_km_l` | `REAL` | `NOT NULL` | Rendimiento combinado de combustible en kilómetros por litro (> 0). |
| `capacidad_tanque_l` | `REAL` | `NOT NULL` | Capacidad nominal del tanque de combustible en litros (> 0). |
| `combustible_preferido` | `TEXT` | `NOT NULL` | Tipo de combustible utilizado (`REGULAR`, `PREMIUM` o `DIESEL`). |
| `litros_habituales` | `REAL` | `NOT NULL` | Cantidad de litros que el usuario acostumbra abastecer en cada carga. |

### Tabla: `historial_calculos`

| Campo | Tipo SQLite | Atributos y Restricciones | Descripción |
|---|---|---|---|
| `id` | `INTEGER` | `PRIMARY KEY AUTOINCREMENT NOT NULL` | Identificador único del cálculo financiero almacenado en Room. |
| `vehiculo_id` | `INTEGER` | `NOT NULL`, `FOREIGN KEY REFERENCES vehiculos(id) ON DELETE CASCADE`, `INDEX` | Vehículo con cuyo rendimiento se ejecutó el cálculo. |
| `estacion_id` | `INTEGER` | `NOT NULL`, `FOREIGN KEY REFERENCES gasolineras(id) ON DELETE CASCADE`, `INDEX` | Estación evaluada o seleccionada en el cálculo de carga o desvío. |
| `nombre_estacion` | `TEXT` | `NOT NULL` | Nombre comercial de la estación al momento del cálculo para consulta inmediata. |
| `vehiculo_descripcion` | `TEXT` | `NOT NULL` | Descripción resumida de marca, modelo, año y rendimiento del vehículo aplicado. |
| `combustible` | `TEXT` | `NOT NULL` | Tipo de carburante cotizado (`REGULAR`, `PREMIUM` o `DIESEL`). |
| `litros` | `REAL` | `NOT NULL` | Volumen de combustible evaluado en litros (> 0). |
| `precio_litro` | `REAL` | `NOT NULL` | Precio unitario por litro vigente en el instante del cálculo. |
| `costo_total` | `REAL` | `NOT NULL` | Importe total estimado en pesos mexicanos (carga directa o carga más desvío redondo). |
| `fecha_hora` | `TEXT` | `NOT NULL` | Marca temporal de ejecución del cálculo en formato `dd/MM/yyyy HH:mm`. |

### Tabla: `evaluaciones_servicio`

| Campo | Tipo SQLite | Atributos y Restricciones | Descripción |
|---|---|---|---|
| `id` | `INTEGER` | `PRIMARY KEY AUTOINCREMENT NOT NULL` | Identificador único de la evaluación de calidad de servicio. |
| `gasolinera_id` | `INTEGER` | `NOT NULL`, `FOREIGN KEY REFERENCES gasolineras(id) ON DELETE CASCADE`, `INDEX` | Estación evaluada a la que pertenece la calificación. |
| `atencion` | `INTEGER` | `NOT NULL` | Calificación otorgada al trato del personal (escala entera de 1 a 5). |
| `limpieza` | `INTEGER` | `NOT NULL` | Calificación otorgada a la limpieza de instalaciones (escala entera de 1 a 5). |
| `rapidez` | `INTEGER` | `NOT NULL` | Calificación otorgada a la velocidad de despacho (escala entera de 1 a 5). |
| `comentario` | `TEXT` | `NOT NULL` | Observación textual opcional capturada por el usuario. |
| `fecha` | `TEXT` | `NOT NULL` | Marca temporal de captura en formato `dd/MM/yyyy HH:mm`. |
| `es_dato_semilla` | `INTEGER` | `NOT NULL` | Indica si la evaluación es un dato ficticio de semilla (`1`). |

### Tabla: `reportes_saturacion`

| Campo | Tipo SQLite | Atributos y Restricciones | Descripción |
|---|---|---|---|
| `id` | `INTEGER` | `PRIMARY KEY AUTOINCREMENT NOT NULL` | Identificador único del reporte de fila y tiempo de espera. |
| `gasolinera_id` | `INTEGER` | `NOT NULL`, `FOREIGN KEY REFERENCES gasolineras(id) ON DELETE CASCADE`, `INDEX` | Estación sobre la cual se reporta el nivel de congestión. |
| `vehiculos_en_espera` | `INTEGER` | `NOT NULL` | Número entero de vehículos formados antes de recibir servicio (>= 0). |
| `espera_minutos` | `INTEGER` | `NOT NULL` | Tiempo estimado de espera en minutos reportado por el conductor (>= 0). |
| `fecha_hora` | `TEXT` | `NOT NULL` | Fecha y hora de emisión del reporte en formato `dd/MM/yyyy HH:mm`. |
| `es_dato_semilla` | `INTEGER` | `NOT NULL` | Indica si el reporte es un dato ficticio de semilla (`1`). |

## 4.2 Dominios de Valores

| Dominio | Tipo Base | Valores Permitidos / Rango | Regla de Aplicación |
|---|---|---|---|
| `TipoCombustible` | Enumeración (`TEXT`) | `REGULAR`, `PREMIUM`, `DIESEL` | Clasifica las tarifas por octanaje o tipo de carburante. |
| `SemaforoPrecio` | Enumeración | `VERDE` (< prom - 2%), `AMARILLO` (±2%), `ROJO` (> prom + 2%) | Clasificación estadística relativa al promedio de la zona activa. |
| `NivelSaturacion` | Enumeración | `BAJA` (0 a 2 autos), `MEDIA` (3 a 5 autos), `ALTA` (6 o más autos) | Categoriza la congestión vehicular a partir del último reporte. |
| `CalificacionEstrellas` | Entero (`INTEGER`) | `[1, 5]` | Aplicable estrictamente a los atributos `atencion`, `limpieza` y `rapidez`. |
| `PrecioCombustible` | Real (`REAL`) | `(0.0, 100.0]` o `NULL` | Todo precio registrado debe ser estrictamente positivo; `NULL` indica no disponible. |
| `RendimientoVehicular` | Real (`REAL`) | `[4.0, 45.0]` km/L (estrictamente `> 0.0`) | El rango `[4.0, 45.0]` se impone únicamente al valor obtenido de la API externa; el registro manual solo exige `> 0.0`. Evita divisiones por cero en el cálculo de litros consumidos por trayecto. |
| `CoordenadasWGS84` | Real (`REAL`) | Latitud `[-90.0, 90.0]`, Longitud `[-180.0, 180.0]` | Rango geodésico válido para posicionamiento GPS y cálculo Haversine. |

## 4.3 Reglas de Integridad

Las reglas de integridad que gobiernan de manera obligatoria el almacenamiento y procesamiento de datos en ZitGas se dividen en tres categorías:

1. Integridad de entidad: Toda fila almacenada en `gasolineras`, `vehiculos`, `evaluaciones_servicio`, `reportes_saturacion` e `historial_calculos` debe poseer un identificador primario único no nulo (`id`) gestionado automáticamente por el motor SQLite.
2. Integridad referencial: Toda evaluación de servicio y todo reporte de saturación debe hacer referencia a un identificador existente en la tabla `gasolineras` mediante la restricción `FOREIGN KEY (gasolinera_id) REFERENCES gasolineras(id) ON DELETE CASCADE`. Asimismo, cada registro en `historial_calculos` exige integridad referencial doble hacia `vehiculos(id)` y `gasolineras(id)` con `ON DELETE CASCADE` e índices dedicados (`index_historial_calculos_vehiculo_id` e `index_historial_calculos_estacion_id`), mientras que las actualizaciones del perfil vehicular emplean sentencias `UPDATE` en lugar de reemplazo destructivo para preservar el historial acumulado del automóvil. Aunque la interfaz bloquea el borrado manual de estaciones por parte del usuario para proteger el catálogo nacional, las cláusulas en cascada garantizan a nivel de motor SQLite que jamás existan registros huérfanos.
3. Integridad de dominio y negocio: Ninguna estación puede guardarse sin al menos uno de los tres combustibles con valor numérico estrictamente mayor que cero; durante la sincronización masiva con la API de la CRE, la coincidencia por `place_id_cre` actualiza precios y coordenadas preservando el `id` primario local para mantener intacto el vínculo con sus evaluaciones y reportes; y todo cálculo de desvío exige que tanto los litros solicitados como el rendimiento en kilómetros por litro del vehículo sean estrictamente mayores que cero.

