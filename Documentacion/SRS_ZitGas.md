UNIVERSIDAD / INSTITUCIÓN EDUCATIVA

FACULTAD / DIVISIÓN DE INGENIERÍA

PROGRAMA ACADÉMICO: Ingeniería en Sistemas Computacionales

# Documento de Especificación de Requisitos de Software (SRS)

## Aplicación móvil ZitGas

Asistente inteligente para la comparación de gasolineras y el cálculo del costo real de carga

Autor(es): [Nombre(s) del equipo]

Asignatura: [Nombre de la asignatura]

Docente: [Nombre del docente]

Ciudad y fecha: [Ciudad], diciembre de 2026

Versión del documento: 1.0

---

# 1. INTRODUCCIÓN

## 1.1 Propósito

El presente documento tiene como propósito especificar de manera completa, verificable y no ambigua los requisitos del sistema ZitGas, una aplicación móvil nativa para el sistema operativo Android que funciona como asistente inteligente para conductores. Este documento está dirigido al equipo de desarrollo, al docente evaluador y a cualquier persona interesada en comprender qué hace el sistema, bajo qué condiciones opera y cuáles son sus límites.

El software ZitGas tiene como objetivo ayudar al conductor a decidir en qué gasolinera conviene cargar combustible. Para lograrlo, compara estaciones de servicio, calcula costos reales mediante rutas geolocalizadas, consume información de una interfaz de programación externa y ofrece asistencia total por voz, de modo que el usuario pueda consultar y recibir respuestas sin quitar las manos del volante.

## 1.2 Alcance

El sistema ZitGas incluye las siguientes capacidades: la descarga automática del catálogo de gasolineras desde una API externa y su almacenamiento local persistente, con alta y edición manual de estaciones; el monitoreo continuo de la ubicación del usuario; la búsqueda de zonas mediante una caja de texto con autocompletado o mediante un minimapa; un menú principal minimalista que muestra únicamente las gasolineras cercanas y sus precios; el trazado gráfico de rutas en un mapa interno a pantalla completa, con teselas de MapTiler y su atribución, y con ordenamiento por proximidad; la redirección rápida hacia Google Maps; la guía de navegación por voz; el registro del vehículo del usuario para deducir su rendimiento en kilómetros por litro; el cálculo del costo total real de cargar en cada estación; y el control del sistema mediante consultas de voz con respuestas habladas.

El sistema excluye lo siguiente: la eliminación de estaciones por parte del usuario, ya que el usuario puede registrar y editar estaciones manualmente, pero no eliminarlas; el procesamiento de pagos o facturación; la verificación física de los litros despachados por las bombas; la integración con tráfico vehicular en tiempo real dentro del cálculo interno de desvío; y la sincronización de información entre varios usuarios mediante servicios en la nube. Asimismo, la aplicación no está diseñada para sistemas operativos distintos de Android.

## 1.3 Personal Involucrado

A continuación se describen los integrantes del equipo y sus roles. Los nombres deben completarse con los datos reales del equipo.

| Nombre | Rol | Responsabilidad breve |
|---|---|---|
| [Integrante 1] | Líder de proyecto y desarrollador | Coordinación general, arquitectura y desarrollo en Kotlin |
| [Integrante 2] | Desarrollador móvil | Interfaz con Jetpack Compose, integración de mapas y voz |
| [Integrante 3] | Analista de sistemas | Levantamiento de requisitos y elaboración del SRS |
| [Integrante 4] | Responsable de pruebas | Diseño y ejecución de pruebas unitarias y funcionales |
| [Docente] | Asesor académico | Revisión y validación del proyecto |

## 1.4 Definiciones, acrónimos y abreviaturas

| Término | Definición |
|---|---|
| API | Interfaz de Programación de Aplicaciones; mecanismo mediante el cual dos sistemas intercambian datos. |
| CRE | Comisión Reguladora de Energía; organismo que publica los precios y ubicaciones de las estaciones de servicio en México. |
| GPS | Sistema de Posicionamiento Global; tecnología para obtener la ubicación geográfica del dispositivo. |
| Room | Biblioteca de persistencia de Android Jetpack que abstrae el acceso a una base de datos SQLite. |
| SQLite | Motor de base de datos relacional embebido en Android. |
| STT | Speech-to-Text; conversión de la voz del usuario en texto. |
| TTS | Text-to-Speech; síntesis de voz a partir de texto. |
| HttpURLConnection | Clase estándar de Java/Android empleada para realizar peticiones HTTP a servicios web. |
| Jetpack Compose | Kit de herramientas declarativo de Android para construir interfaces de usuario. |
| OSRM | Open Source Routing Machine; motor de cálculo de rutas basado en datos de OpenStreetMap. |
| MapTiler | Proveedor de teselas cartográficas, basadas en datos de OpenStreetMap, que se utiliza como mapa base. |
| Tesela | Fragmento cuadrado de imagen que, junto con otros, forma el mapa base. |
| Haversine | Fórmula que calcula la distancia sobre la superficie de una esfera a partir de coordenadas. |
| km/L | Kilómetros recorridos por cada litro de combustible; medida del rendimiento del vehículo. |
| Re-routing | Recálculo automático de la ruta cuando el conductor se aleja de la trayectoria prevista. |
| SRS | Software Requirements Specification; Especificación de Requisitos de Software. |

## 1.5 Referencias

Los documentos y fuentes técnicas que sirven de base para este SRS son la documentación oficial para desarrolladores de Android (Android Developers) en lo relativo a Jetpack Compose, Room, servicios de ubicación, reconocimiento de voz y síntesis de voz; la documentación del proyecto OSRM para el cálculo de rutas; y los datos abiertos de precios y ubicaciones de estaciones de servicio publicados por la Comisión Reguladora de Energía (CRE).

---

# 2. DESCRIPCIÓN GENERAL

## 2.1 Perspectiva del producto

ZitGas es un producto independiente y autocontenido que se ejecuta en el dispositivo móvil del conductor. No reemplaza a otro sistema existente; en cambio, complementa las aplicaciones de navegación al incorporar un criterio económico que estas no consideran: el costo real de cargar combustible tomando en cuenta tanto el precio por litro como la gasolina que se consume al desviarse hacia la estación.

### 2.1.1 Interacciones del Sistema con Entidades Externas

El sistema interactúa con cinco entidades externas. La primera es la API de datos de gasolineras, de la cual obtiene el catálogo de estaciones con sus ubicaciones y precios vigentes. La segunda es el servicio de cálculo de rutas, que devuelve la trayectoria por calles, la distancia, el tiempo estimado y las maniobras. La tercera es el sensor de ubicación del dispositivo, que entrega las coordenadas del usuario de manera continua. La cuarta son los servicios de voz del sistema operativo, que permiten reconocer las consultas del usuario y reproducir las respuestas habladas. La quinta es el proveedor de teselas MapTiler, que entrega las imágenes del mapa base en estilo claro u oscuro. Adicionalmente, el sistema se comunica con la aplicación Google Maps instalada en el dispositivo para delegar la navegación externa cuando el usuario así lo solicita.

### 2.1.2 Interfaces Externas Restringidas

Las interfaces externas están sujetas a las siguientes restricciones. La descarga del catálogo y de las teselas del mapa base requiere conexión a internet, y las teselas además requieren una clave de MapTiler configurada en el entorno de compilación; sin ella, el sistema opera únicamente con los datos almacenados localmente. Las funciones de ubicación requieren que el usuario conceda el permiso de ubicación precisa o aproximada. El reconocimiento de voz requiere que el usuario conceda el permiso de micrófono y que el dispositivo disponga de un servicio de reconocimiento de voz. La redirección a Google Maps depende de que dicha aplicación o un navegador web estén instalados.

### 2.1.3 Diagrama de contexto del sistema (descriptivo)

En el centro del diagrama de contexto se encuentra el sistema ZitGas. A su izquierda se ubica el actor Conductor, que le envía consultas por voz o por pantalla, el registro de su vehículo y la selección de zonas, y recibe de él recomendaciones, rutas e indicaciones habladas. En la parte superior se ubica la API de gasolineras, que envía al sistema el catálogo de estaciones y precios. En la parte inferior derecha se ubica el servicio de rutas, al que el sistema envía coordenadas de origen y destino y del que recibe la trayectoria y las maniobras, junto con el proveedor de teselas, del que recibe las imágenes del mapa base. En la parte superior derecha se ubica el sensor de ubicación, que alimenta continuamente las coordenadas actuales. Finalmente, en la parte inferior izquierda se encuentran los servicios de voz del sistema operativo y la aplicación Google Maps, con los cuales el sistema intercambia audio, texto y solicitudes de navegación externa.

## 2.2 Funcionalidad del producto

El producto se organiza en los siguientes módulos funcionales:

1. Módulo de catálogo y persistencia: descarga del catálogo desde la API y almacenamiento local en Room, con alta y edición manual de estaciones y sin posibilidad de eliminación por el usuario.
2. Módulo de ubicación y zonas: monitoreo continuo de ubicación, búsqueda de zonas con autocompletado y selección mediante minimapa.
3. Módulo de inicio: pantalla minimalista con las gasolineras cercanas y sus precios.
4. Módulo de rutas y navegación: mapa interno a pantalla completa con capas flotantes y marcadores por semáforo de precio, trazado gráfico de la ruta, ordenamiento por proximidad, guía de voz con banner compacto, recálculo automático, recentrado y redirección a Google Maps.
5. Módulo de vehículo y calculadora: registro de marca y modelo, deducción del rendimiento y cálculo del costo total real.
6. Módulo de control por voz: consultas por micrófono y respuestas habladas con la justificación financiera.
7. Módulo de configuración: ajustes de ubicación, voz, apariencia y actualización del catálogo.

## 2.3 Características de los usuarios

El usuario objetivo es el conductor particular o de trabajo de un vehículo de combustión en México que carga gasolina o diésel con regularidad. No se requieren conocimientos técnicos avanzados; basta con saber utilizar un teléfono inteligente. Se espera que el usuario utilice la aplicación con frecuencia mientras conduce o antes de iniciar un trayecto, por lo que valora respuestas breves, claras y habladas. El usuario conoce la marca y el modelo de su vehículo, pero normalmente desconoce su consumo exacto en kilómetros por litro, motivo por el cual el sistema debe deducirlo.

## 2.4 Restricciones

### 2.4.1 Restricciones de Software

El sistema debe desarrollarse con Android Studio, en lenguaje Kotlin y con Jetpack Compose para la interfaz, organizando el código en paquetes por responsabilidad. La persistencia local debe implementarse con Room sobre SQLite. El consumo de servicios web debe realizarse mediante `HttpURLConnection`. Para la ubicación se emplean los servicios de ubicación de Android (`LocationManager`) y para los mapas la biblioteca OSMDroid, con teselas del proveedor MapTiler (la clave se configura en `local.properties`, fuera del control de versiones). Para la voz se utilizan los componentes de reconocimiento y síntesis de voz del sistema operativo. El sistema debe ejecutarse en Android 7.0 (nivel de API 24) o superior.

### 2.4.2 Restricciones de Hardware Mínimo

El dispositivo debe contar con al menos 2 GB de memoria RAM, 200 MB de almacenamiento libre para la aplicación y el catálogo local, receptor de ubicación (GPS o equivalente), micrófono y altavoz funcionales, pantalla táctil y conectividad a internet para la descarga inicial del catálogo y el cálculo de rutas.

---

# 3. REQUISITOS ESPECÍFICOS

## 3.1 Descripción de Cada Caso de Uso

### Caso de uso CU-01: Consultar y comparar gasolineras cercanas

| Campo | Descripción |
|---|---|
| Nombre | Consultar y comparar gasolineras cercanas |
| Código | CU-01 |
| Actores | Conductor; sensor de ubicación |
| Descripción | El conductor abre la aplicación y visualiza las gasolineras más cercanas a su ubicación actual, ordenadas por proximidad, con sus precios por tipo de combustible. |
| Precondiciones | El catálogo de gasolineras está almacenado localmente. El permiso de ubicación fue concedido o existe una zona seleccionada manualmente. |
| Flujo principal | 1. El conductor abre la aplicación. 2. El sistema obtiene la ubicación actual. 3. El sistema consulta el catálogo local. 4. El sistema calcula la distancia a cada estación. 5. El sistema ordena las estaciones de la más cercana a la más lejana. 6. El sistema muestra la lista con nombre, distancia y precio del combustible seleccionado. 7. El conductor puede cambiar el tipo de combustible y la lista se actualiza. |
| Postcondiciones | El conductor visualiza las estaciones cercanas ordenadas por proximidad con sus precios vigentes. |
| Excepciones | E1. Sin permiso de ubicación: el sistema solicita el permiso o usa la última zona seleccionada. E2. Catálogo vacío: el sistema inicia la descarga y muestra un indicador de progreso. E3. Sin estaciones en el radio: el sistema muestra las más cercanas disponibles. |
| Entradas / Salidas | Entradas: ubicación del dispositivo, tipo de combustible, radio de búsqueda. Salidas: lista ordenada de estaciones con distancia y precio. |

### Caso de uso CU-02: Calcular la mejor opción de carga

| Campo | Descripción |
|---|---|
| Nombre | Calcular la mejor opción de carga |
| Código | CU-02 |
| Actores | Conductor |
| Descripción | El sistema calcula, con base en el vehículo registrado, cuál estación representa el menor costo total real al sumar el costo de los litros deseados y el costo de la gasolina consumida en el desvío. |
| Precondiciones | El conductor registró su vehículo o existe un rendimiento válido. Existen estaciones con precio para el combustible elegido. |
| Flujo principal | 1. El conductor registra marca, modelo y año de su vehículo. 2. El sistema deduce el rendimiento en km/L. 3. El conductor indica los litros deseados. 4. El sistema calcula la distancia de ida y vuelta a cada estación. 5. El sistema calcula los litros consumidos en el trayecto. 6. El sistema calcula el costo total real de cada estación. 7. El sistema ordena las estaciones de menor a mayor costo total. 8. El sistema presenta la mejor opción con su desglose. |
| Postcondiciones | El conductor conoce la estación con menor costo total real y el ahorro frente a las demás. |
| Excepciones | E1. Rendimiento no encontrado: el sistema permite capturarlo manualmente. E2. Rendimiento menor o igual a cero: el sistema rechaza el valor y solicita uno válido. E3. Ninguna estación vende el combustible: el sistema informa que no hay datos suficientes. |
| Entradas / Salidas | Entradas: marca, modelo, año, litros deseados, tipo de combustible, distancias. Salidas: costo total real por estación, ranking y ahorro estimado. |

### Caso de uso CU-03: Navegar a una gasolinera con guía de voz

| Campo | Descripción |
|---|---|
| Nombre | Navegar a una gasolinera con guía de voz |
| Código | CU-03 |
| Actores | Conductor; servicio de rutas; sensor de ubicación; servicios de voz; Google Maps |
| Descripción | El conductor selecciona una estación y el sistema traza la ruta en el mapa interno, indica cada maniobra por voz y recalcula la ruta si el conductor se desvía. |
| Precondiciones | Existe una estación seleccionada. Hay conexión a internet para calcular la ruta. La ubicación está disponible. |
| Flujo principal | 1. El conductor selecciona una estación y pulsa Conducir. 2. El sistema solicita la ruta al servicio de rutas. 3. El sistema dibuja la ruta en el mapa. 4. El sistema anuncia por voz la distancia, el tiempo y la primera maniobra. 5. El sistema monitorea la ubicación de manera continua. 6. Al acercarse a cada maniobra, el sistema anuncia la siguiente indicación. 7. Al llegar al destino, el sistema anuncia la llegada y finaliza la guía. |
| Postcondiciones | El conductor llega a la estación seleccionada guiado por voz y de forma gráfica. |
| Excepciones | E1. Servicio de rutas no disponible: el sistema traza una línea directa y da una indicación por rumbo. E2. Desviación mayor a 100 metros: el sistema anuncia el desvío y recalcula la ruta. E3. Usuario desea otra aplicación: el sistema abre Google Maps con el destino. |
| Entradas / Salidas | Entradas: estación destino, ubicación actual. Salidas: ruta gráfica, indicaciones habladas, aviso de recálculo y aviso de llegada. |

### Caso de uso CU-04: Consultar el sistema por voz

| Campo | Descripción |
|---|---|
| Nombre | Consultar el sistema por voz |
| Código | CU-04 |
| Actores | Conductor; servicios de voz |
| Descripción | El conductor formula una pregunta hablada y el sistema responde por voz explicando la justificación matemática y financiera de la recomendación. |
| Precondiciones | El permiso de micrófono fue concedido. El servicio de reconocimiento de voz está disponible. |
| Flujo principal | 1. El conductor pulsa el botón de voz. 2. El sistema escucha la consulta. 3. El sistema convierte la voz en texto. 4. El sistema interpreta la intención (más cercana, más barata, la que más conviene, ruta). 5. El sistema ejecuta el cálculo correspondiente. 6. El sistema responde en voz alta con el resultado y su justificación. 7. Si el conductor lo pidió, el sistema inicia la navegación. |
| Postcondiciones | El conductor recibe una respuesta hablada y, si corresponde, inicia la navegación. |
| Excepciones | E1. No se entendió la consulta: el sistema solicita repetirla. E2. Sin permiso de micrófono: el sistema lo solicita. E3. Servicio de voz ausente: el sistema ofrece consultas escritas o rápidas. |
| Entradas / Salidas | Entradas: audio del usuario. Salidas: respuesta hablada y texto de la respuesta. |

### Caso de uso CU-05: Seleccionar la zona de búsqueda

| Campo | Descripción |
|---|---|
| Nombre | Seleccionar la zona de búsqueda |
| Código | CU-05 |
| Actores | Conductor |
| Descripción | El conductor cambia la ubicación de referencia escribiendo el nombre de una ciudad con autocompletado o tocando un punto en el minimapa. |
| Precondiciones | El conductor se encuentra en el panel de Configuración. |
| Flujo principal | 1. El conductor escribe el nombre de una ciudad. 2. El sistema muestra sugerencias de coincidencia. 3. El conductor elige una sugerencia o abre el minimapa y toca un punto. 4. El sistema actualiza la ubicación de referencia. 5. El sistema recalcula las distancias y reordena las estaciones. |
| Postcondiciones | La lista de estaciones se actualiza según la nueva zona. |
| Excepciones | E1. Sin conexión: se usan únicamente las sugerencias locales. E2. Sin coincidencias: el sistema informa que no se encontró la ciudad. |
| Entradas / Salidas | Entradas: texto de ciudad o punto en el mapa. Salidas: nueva ubicación de referencia y lista reordenada. |

## 3.2 Requisitos Funcionales

| Campo | Descripción |
|---|---|
| Número | RF-01 |
| Nombre | Descarga del catálogo de gasolineras |
| Descripción | El sistema debe descargar desde la API externa el catálogo de estaciones con sus ubicaciones y precios. |
| Tipo | Requisito |
| Fuente | Objetivo del sistema; datos abiertos de la CRE |
| Prioridad | Alta |
| Complejidad | Alta |

| Campo | Descripción |
|---|---|
| Número | RF-02 |
| Nombre | Persistencia local automática |
| Descripción | El sistema debe guardar automáticamente el catálogo descargado en Room (SQLite) y consultarlo sin conexión. |
| Tipo | Requisito |
| Fuente | Funcionalidad clave 1 |
| Prioridad | Alta |
| Complejidad | Media |

| Campo | Descripción |
|---|---|
| Número | RF-03 |
| Nombre | Catálogo de solo lectura |
| Descripción | El sistema no debe ofrecer al usuario ninguna opción para eliminar estaciones del catálogo. |
| Tipo | Restricción |
| Fuente | Funcionalidad clave 1 |
| Prioridad | Alta |
| Complejidad | Baja |

| Campo | Descripción |
|---|---|
| Número | RF-04 |
| Nombre | Monitoreo continuo de ubicación |
| Descripción | El sistema debe monitorear la ubicación del dispositivo de manera continua y actualizar las distancias a las estaciones cuando el usuario se desplace. |
| Tipo | Requisito |
| Fuente | Funcionalidad clave 2 |
| Prioridad | Alta |
| Complejidad | Alta |

| Campo | Descripción |
|---|---|
| Número | RF-05 |
| Nombre | Búsqueda de zonas con autocompletado |
| Descripción | El sistema debe permitir buscar una ciudad mediante una caja de texto que muestre sugerencias de coincidencia. |
| Tipo | Requisito |
| Fuente | Funcionalidad clave 2 |
| Prioridad | Media |
| Complejidad | Media |

| Campo | Descripción |
|---|---|
| Número | RF-06 |
| Nombre | Selección de zona mediante minimapa |
| Descripción | El sistema debe permitir fijar la ubicación de referencia tocando un punto en un minimapa que muestre la ubicación guardada y las gasolineras cercanas, se centre al cambiar la ubicación guardada, muestre la atribución del proveedor de teselas y no desplace la página de Configuración mientras el usuario lo arrastra. |
| Tipo | Requisito |
| Fuente | Funcionalidad clave 2 |
| Prioridad | Media |
| Complejidad | Media |

| Campo | Descripción |
|---|---|
| Número | RF-07 |
| Nombre | Pantalla de inicio minimalista |
| Descripción | El sistema debe mostrar en la pantalla de inicio únicamente las gasolineras cercanas y sus precios, trasladando todos los ajustes al panel de Configuración. |
| Tipo | Requisito |
| Fuente | Funcionalidad clave 3 |
| Prioridad | Alta |
| Complejidad | Baja |

| Campo | Descripción |
|---|---|
| Número | RF-08 |
| Nombre | Ordenamiento por proximidad |
| Descripción | El sistema debe ordenar las estaciones de la más cercana a la más lejana respecto de la ubicación vigente. |
| Tipo | Requisito |
| Fuente | Funcionalidad clave 4 |
| Prioridad | Alta |
| Complejidad | Baja |

| Campo | Descripción |
|---|---|
| Número | RF-09 |
| Nombre | Trazado gráfico de rutas |
| Descripción | El sistema debe trazar en el mapa interno la ruta por calles desde la ubicación del usuario hasta la estación seleccionada, con un contorno blanco bajo la trayectoria. El mapa debe usar teselas de MapTiler en estilo claro u oscuro según el tema de la aplicación y mostrar de forma visible la atribución "© MapTiler © OpenStreetMap contributors". La ubicación del usuario debe indicarse en azul y cada gasolinera con el color del semáforo de precio de Regular respecto al promedio (verde, amarillo, rojo o gris si no hay dato), sin ventanas de información emergentes; los datos de la estación seleccionada se muestran en una tarjeta inferior que puede ocultarse. |
| Tipo | Requisito |
| Fuente | Funcionalidad clave 4 |
| Prioridad | Alta |
| Complejidad | Alta |

| Campo | Descripción |
|---|---|
| Número | RF-10 |
| Nombre | Guía de navegación por voz y recálculo |
| Descripción | El sistema debe anunciar por voz cada maniobra y recalcular la ruta automáticamente cuando el conductor se aleje más de 100 metros de la trayectoria. La guía debe mostrarse en un banner compacto de una línea con la maniobra vigente y un botón para ver el destino, la distancia, el rumbo y los controles de paso. Si el usuario arrastra el mapa durante la guía, debe aparecer un botón para recentrar en su ubicación. |
| Tipo | Requisito |
| Fuente | Funcionalidad clave 4 |
| Prioridad | Alta |
| Complejidad | Alta |

| Campo | Descripción |
|---|---|
| Número | RF-11 |
| Nombre | Redirección a Google Maps |
| Descripción | El sistema debe ofrecer un botón que abra la ruta hacia la estación seleccionada en Google Maps. |
| Tipo | Requisito |
| Fuente | Funcionalidad clave 4 |
| Prioridad | Media |
| Complejidad | Baja |

| Campo | Descripción |
|---|---|
| Número | RF-12 |
| Nombre | Registro del vehículo y deducción del rendimiento |
| Descripción | El sistema debe permitir registrar la marca, el modelo y el año del vehículo y deducir su rendimiento en km/L, permitiendo además su captura manual. |
| Tipo | Requisito |
| Fuente | Funcionalidad clave 5 |
| Prioridad | Alta |
| Complejidad | Media |

| Campo | Descripción |
|---|---|
| Número | RF-13 |
| Nombre | Cálculo del costo total real |
| Descripción | El sistema debe calcular para cada estación el costo total real, sumando el costo de los litros deseados y el costo de la gasolina quemada en la ruta de desvío, y señalar la mejor opción. |
| Tipo | Requisito |
| Fuente | Funcionalidad clave 5 |
| Prioridad | Alta |
| Complejidad | Alta |

| Campo | Descripción |
|---|---|
| Número | RF-14 |
| Nombre | Consultas por voz |
| Descripción | El sistema debe reconocer consultas habladas del usuario, tales como cuál es la mejor opción, cuál está más cerca o cuál es más barata. |
| Tipo | Requisito |
| Fuente | Funcionalidad clave 6 |
| Prioridad | Alta |
| Complejidad | Alta |

| Campo | Descripción |
|---|---|
| Número | RF-15 |
| Nombre | Respuestas habladas con justificación |
| Descripción | El sistema debe responder en voz alta y explicar la justificación matemática y financiera de la recomendación. |
| Tipo | Requisito |
| Fuente | Funcionalidad clave 6 |
| Prioridad | Alta |
| Complejidad | Media |

| Campo | Descripción |
|---|---|
| Número | RF-16 |
| Nombre | Panel de configuración |
| Descripción | El sistema debe concentrar en un panel de Configuración los ajustes de ubicación, voz, apariencia y actualización del catálogo. |
| Tipo | Requisito |
| Fuente | Funcionalidad clave 3 |
| Prioridad | Media |
| Complejidad | Baja |

## 3.3 Requisitos no Funcionales

| Campo | Descripción |
|---|---|
| Número | RNF-01 |
| Nombre | Rendimiento de consulta |
| Descripción | La lista de estaciones cercanas debe mostrarse en menos de 2 segundos al abrir la aplicación con el catálogo ya almacenado. |
| Tipo | Rendimiento |
| Fuente | Experiencia de usuario |
| Prioridad | Alta |
| Complejidad | Media |

| Campo | Descripción |
|---|---|
| Número | RNF-02 |
| Nombre | Disponibilidad sin conexión |
| Descripción | El sistema debe permitir consultar estaciones, precios y cálculos con el catálogo local aun sin conexión a internet. |
| Tipo | Disponibilidad |
| Fuente | Arquitectura Offline-First |
| Prioridad | Alta |
| Complejidad | Media |

| Campo | Descripción |
|---|---|
| Número | RNF-03 |
| Nombre | Usabilidad durante la conducción |
| Descripción | Las funciones principales deben poder operarse por voz, con textos legibles y controles de tamaño adecuado para minimizar la distracción. El gesto de deslizar para abrir el menú lateral debe estar desactivado en las pantallas de Mapa y Configuración para no interferir con el arrastre del mapa; el botón de menú debe seguir disponible. |
| Tipo | Usabilidad |
| Fuente | Perfil del conductor |
| Prioridad | Alta |
| Complejidad | Media |

| Campo | Descripción |
|---|---|
| Número | RNF-04 |
| Nombre | Fiabilidad de la ubicación |
| Descripción | El sistema debe tolerar la ausencia temporal de señal de ubicación usando la última posición conocida sin cerrarse inesperadamente. |
| Tipo | Fiabilidad |
| Fuente | Funcionalidad clave 2 |
| Prioridad | Media |
| Complejidad | Media |

| Campo | Descripción |
|---|---|
| Número | RNF-05 |
| Nombre | Eficiencia energética |
| Descripción | El monitoreo continuo debe configurarse para limitar la frecuencia de actualización y detenerse cuando el usuario lo desactive. |
| Tipo | Eficiencia |
| Fuente | Restricciones de dispositivo móvil |
| Prioridad | Media |
| Complejidad | Media |

| Campo | Descripción |
|---|---|
| Número | RNF-06 |
| Nombre | Privacidad y permisos |
| Descripción | El sistema debe solicitar explícitamente los permisos de ubicación y micrófono y no transmitir la ubicación del usuario a terceros, salvo el área del mapa visible, que se envía a los proveedores de teselas (MapTiler) y de rutas (OSRM) para mostrar el mapa y calcular la ruta. |
| Tipo | Seguridad |
| Fuente | Normativa de plataforma Android |
| Prioridad | Alta |
| Complejidad | Baja |

| Campo | Descripción |
|---|---|
| Número | RNF-07 |
| Nombre | Mantenibilidad |
| Descripción | El código debe organizarse en paquetes por responsabilidad (pantallas, datos locales, servicios externos, ubicación, voz y sensores), con las reglas de cálculo aisladas en un motor independiente, y contar con pruebas unitarias de las reglas de cálculo. |
| Tipo | Mantenibilidad |
| Fuente | Tecnologías del proyecto |
| Prioridad | Media |
| Complejidad | Media |

| Campo | Descripción |
|---|---|
| Número | RNF-08 |
| Nombre | Compatibilidad |
| Descripción | El sistema debe funcionar en dispositivos con Android 7.0 (API 24) o superior y adaptarse a modo claro y oscuro, incluido el estilo del mapa base. |
| Tipo | Portabilidad |
| Fuente | Restricciones de software |
| Prioridad | Media |
| Complejidad | Baja |

## 3.4 Requisitos de Dominio

| Campo | Descripción |
|---|---|
| Número | RD-01 |
| Nombre | Fórmula del costo total real |
| Descripción | El costo total real de una estación es igual al costo de los litros deseados (litros por precio por litro) más el costo de la gasolina quemada en el desvío (litros consumidos en el trayecto por precio por litro). |
| Tipo | Regla de negocio |
| Fuente | Planteamiento del proyecto |
| Prioridad | Alta |
| Complejidad | Media |

| Campo | Descripción |
|---|---|
| Número | RD-02 |
| Nombre | Distancia de desvío ida y vuelta |
| Descripción | La distancia adicional por desvío se calcula como el doble de la distancia de ida, ya que el conductor debe regresar a su trayectoria original. |
| Tipo | Regla de negocio |
| Fuente | Planteamiento del proyecto |
| Prioridad | Alta |
| Complejidad | Baja |

| Campo | Descripción |
|---|---|
| Número | RD-03 |
| Nombre | Consumo de combustible por trayecto |
| Descripción | Los litros consumidos en el trayecto se calculan dividiendo la distancia recorrida entre el rendimiento del vehículo en km/L; el rendimiento debe ser estrictamente mayor que cero. |
| Tipo | Regla automotriz |
| Fuente | Física del consumo vehicular |
| Prioridad | Alta |
| Complejidad | Baja |

| Campo | Descripción |
|---|---|
| Número | RD-04 |
| Nombre | Validez de precios |
| Descripción | Solo se consideran estaciones con precio mayor que cero para el combustible evaluado; una estación sin precio de un combustible no participa en comparaciones de ese combustible. |
| Tipo | Regla de negocio |
| Fuente | Datos de la CRE |
| Prioridad | Alta |
| Complejidad | Baja |

| Campo | Descripción |
|---|---|
| Número | RD-05 |
| Nombre | Cálculo de distancia geográfica |
| Descripción | La distancia entre dos coordenadas se calcula con la fórmula de Haversine con radio terrestre de 6371 km. |
| Tipo | Regla de dominio |
| Fuente | Geodesia |
| Prioridad | Alta |
| Complejidad | Media |

| Campo | Descripción |
|---|---|
| Número | RD-06 |
| Nombre | Umbral de recálculo de ruta |
| Descripción | Se considera que el conductor se desvió de la ruta cuando su distancia perpendicular a la trayectoria activa supera los 100 metros. |
| Tipo | Regla de negocio |
| Fuente | Funcionalidad clave 4 |
| Prioridad | Media |
| Complejidad | Media |

---

# 4. APÉNDICES

## 4.1 Matriz de Trazabilidad

| Requisito | Descripción corta | Caso de uso relacionado | Prioridad | Objetivo |
|---|---|---|---|---|
| RF-01 | Descarga del catálogo | CU-01 | Alta | Disponer de datos oficiales de estaciones |
| RF-02 | Persistencia local | CU-01 | Alta | Operar sin conexión |
| RF-03 | Catálogo de solo lectura | CU-01 | Alta | Mantener la integridad del catálogo |
| RF-04 | Ubicación continua | CU-01, CU-03 | Alta | Mantener distancias actualizadas |
| RF-05 | Autocompletado de ciudades | CU-05 | Media | Cambiar de zona con facilidad |
| RF-06 | Selección por minimapa | CU-05 | Media | Elegir un punto exacto |
| RF-07 | Inicio minimalista | CU-01 | Alta | Mostrar solo información útil |
| RF-08 | Orden por proximidad | CU-01 | Alta | Priorizar estaciones cercanas |
| RF-09 | Trazado gráfico de ruta | CU-03 | Alta | Visualizar el camino |
| RF-10 | Guía por voz y recálculo | CU-03 | Alta | Guiar sin distracción |
| RF-11 | Redirección a Google Maps | CU-03 | Media | Ofrecer navegación externa |
| RF-12 | Registro de vehículo | CU-02 | Alta | Deducir el rendimiento km/L |
| RF-13 | Costo total real | CU-02 | Alta | Identificar la opción más económica |
| RF-14 | Consultas por voz | CU-04 | Alta | Operar con manos libres |
| RF-15 | Respuestas con justificación | CU-04, CU-02 | Alta | Explicar la recomendación |
| RF-16 | Panel de configuración | CU-05 | Media | Separar ajustes del inicio |
| RNF-01 | Rendimiento de consulta | CU-01 | Alta | Respuesta rápida |
| RNF-02 | Disponibilidad sin conexión | CU-01, CU-02 | Alta | Uso sin internet |
| RNF-03 | Usabilidad al conducir | CU-04 | Alta | Reducir distracciones |
| RNF-04 | Fiabilidad de ubicación | CU-03 | Media | Evitar fallos sin señal |
| RNF-05 | Eficiencia energética | CU-03 | Media | Cuidar la batería |
| RNF-06 | Privacidad y permisos | CU-03, CU-04 | Alta | Proteger datos del usuario |
| RNF-07 | Mantenibilidad | Todos | Media | Facilitar la evolución |
| RNF-08 | Compatibilidad | Todos | Media | Cubrir dispositivos objetivo |
| RD-01 | Fórmula de costo total | CU-02 | Alta | Garantizar un cálculo correcto |
| RD-02 | Desvío ida y vuelta | CU-02 | Alta | Reflejar el costo real del trayecto |
| RD-03 | Consumo por trayecto | CU-02 | Alta | Calcular litros consumidos |
| RD-04 | Validez de precios | CU-01, CU-02 | Alta | Evitar comparaciones inválidas |
| RD-05 | Distancia Haversine | CU-01, CU-03 | Alta | Medir distancias precisas |
| RD-06 | Umbral de recálculo | CU-03 | Media | Detectar desvíos |

## 4.2 Glosario

El catálogo hace referencia al conjunto de estaciones de servicio con sus coordenadas y precios, almacenado localmente. La zona de referencia es el punto geográfico, ya sea el GPS en vivo, una ciudad elegida o un punto del minimapa, a partir del cual se calculan las distancias. El costo total real es la suma del costo del combustible cargado y del combustible consumido al desviarse hacia la estación. El rendimiento es la cantidad de kilómetros que el vehículo recorre por litro. La polilínea es la secuencia de puntos que forma el trazo de la ruta en el mapa. El desvío es la distancia adicional que el conductor debe recorrer para llegar a una estación y regresar a su trayectoria. La guía de voz es el conjunto de indicaciones habladas de navegación. El modo Offline-First es el enfoque de diseño que prioriza el uso de datos locales y utiliza la red solo para actualizarlos.
