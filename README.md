# ZitGas

Asistente inteligente para conductores en Android. Compara gasolineras cercanas y calcula el **costo real de la carga**, incluyendo la gasolina que se consume en el desvío para llegar a la estación, con base en la ruta y el rendimiento de tu vehículo.

> Proyecto académico de la materia *Programación y diseño de aplicaciones móviles* (9N2).

---

## Funcionalidades

- **Catálogo nacional de gasolineras** con precios oficiales de la CRE, guardado en una base de datos local (Room / SQLite) para funcionar sin conexión después de la primera descarga.
- **Mejor opción para tu vehículo:** calcula el costo total real = costo de los litros + costo del combustible del desvío de ida y vuelta.
- **Mi vehículo:** registra marca, modelo, año y combustible. El rendimiento (km/L) se obtiene de un catálogo local o de fueleconomy.gov.
- **Mapa y guía de conducción:** ruta por calles (OSRM), banner de maniobras, indicaciones por voz y recálculo automático si te desvías.
- **Ubicación en vivo:** rastreo GPS continuo que actualiza distancias mientras te mueves.
- **Asistente por voz:** pregunta "¿cuál me conviene más?" o "¿cuál es la más cercana?" por micrófono o escribiendo, y recibe la respuesta hablada y con su justificación.
- **Calculadora de carga y comparador de desvíos**, rankings de precios, evaluaciones de servicio y reportes de saturación.
- **Modo oscuro** manual o automático según el sensor de luz.

## Capturas

*Pendiente: agregar capturas de pantalla de la app en `docs/` o en esta sección.*

---

## Tecnologías

| Área | Tecnología |
|---|---|
| Lenguaje y UI | Kotlin, Jetpack Compose, Material 3 |
| Persistencia | Room (SQLite) con esquema versionado |
| Red | `HttpURLConnection` (CRE, OSRM, Nominatim, fueleconomy.gov) |
| Mapas | OSMDroid 6.1.20 con teselas de MapTiler |
| Voz | `SpeechRecognizer` (STT) y `TextToSpeech` (TTS) en es-MX |
| Sensores | Ubicación (`LocationManager`), luz y brújula |
| Build | Android Gradle Plugin 9.5.0, Kotlin 2.2.10, Gradle con Kotlin DSL |

**Requisitos mínimos del dispositivo:** Android 7.0 (API 24) o superior.

---

## Fuentes de datos

- **CRE (Comisión Reguladora de Energía):** catálogo y precios oficiales de estaciones de servicio.
- **OSRM:** cálculo de rutas por calles y maniobras.
- **OpenStreetMap Nominatim:** autocompletado de ciudades y municipios.
- **fueleconomy.gov:** rendimiento de vehículos.
- **MapTiler:** teselas del mapa (requiere clave de API). Los datos del mapa son de OpenStreetMap.

---

## Compilar y ejecutar

### 1. Requisitos
- Android Studio reciente con el SDK de Android instalado.
- Una clave de API de [MapTiler](https://www.maptiler.com/) (plan gratuito disponible).

### 2. Configurar `local.properties`

Crea el archivo `local.properties` en la raíz del proyecto. **Este archivo no se versiona** (está en `.gitignore`).

```properties
sdk.dir=/ruta/a/tu/Android/Sdk
maptiler.key=TU_CLAVE_DE_MAPTILER
```

Sin `maptiler.key` la app funciona, pero el mapa no mostrará las teselas.

### 3. Compilar desde la terminal

```bash
./gradlew :app:assembleDebug
```

El APK queda en `app/build/outputs/apk/debug/app-debug.apk`.

### 4. Pruebas unitarias

```bash
./gradlew :app:testDebugUnitTest
```

---

## Estructura del proyecto

```
app/src/main/java/com/example/zitgas/
├── MainActivity.kt, Navigation.kt   Arranque y navegación entre pantallas
├── GasolineraRepository.kt          Estado y coordinación (Room, CRE, GPS)
├── CalculosEngine.kt                Cálculos financieros y de ranking
├── Models.kt, Components.kt         Modelos de dominio y componentes Compose
├── data/
│   ├── api/       CRE, OSRM, geocodificación de ciudades
│   ├── room/      Entidades, DAOs, base de datos y mapeadores
│   ├── location/  Rastreo GPS continuo
│   ├── voice/     Asistente de voz (STT / TTS)
│   ├── sensors/   Luz y brújula
│   ├── vehicles/  Catálogo de vehículos y rendimiento
│   └── map/       Fuentes de teselas (MapTiler)
├── screens/       Pantallas (inicio, mapa, catálogo, vehículo, configuración, etc.)
└── ui/theme/      Tema Material 3
```

## Documentación

En la carpeta [`Documentacion/`](Documentacion/):

- `SRS_ZitGas.md` / `.pdf` / `.docx`: especificación de requisitos de software.
- `SDD_ZitGas.md` / `.pdf` / `.docx`: documento de diseño del sistema, con diagramas PlantUML.
- `CAMBIOS_ZITGAS.md`: registro de cambios y estado de avance.

---

## Estado

Versión de desarrollo. Funciones verificadas en un dispositivo Xiaomi con Android: catálogo, cálculo de mejor opción, ubicación en vivo, asistente por texto, ruta con guía, mapa claro y oscuro, mini-mapa de configuración y menú. Pendiente de verificación: reconocimiento de voz hablada y audio de TTS.

## Licencia

Sin licencia definida. Uso académico.
