# Estado de Cambios y Avance — ZitGas

## 1. Cambios Realizados en esta Iteración

1. **Eliminación de borrado de estaciones:**
   - Se eliminó por completo la opción/botón de eliminar gasolineras y el diálogo de eliminación en cascada en `Components.kt`, `PantallaCatalogo.kt`, `PantallaDetalleEstacion.kt` y `GasolineraRepository.kt`.
2. **Sin límite de 30 estaciones y descarga nacional completa de la API CRE:**
   - Se eliminaron las restricciones antiguas de memoria (`MAX_GASOLINERAS = 30`, `MAX_EVALUACIONES`, `MAX_REPORTES`).
   - `CreApiService.obtenerTodasLasGasolinerasCre()` y `GasolineraRepository.sincronizarTodasLasGasolinerasCre()` ahora descargan e insertan en bloque **todas las gasolineras con precios vigentes de México (~15,000 estaciones, cifra aproximada no verificada en el código)** directamente en Room SQLite al iniciar la app si aún no están cargadas.
3. **Comprobación continua de ubicación (GPS en todo momento):**
   - `UbicacionGpsHelper.iniciarRastreoContinuo()` mantiene un `LocationListener` activo (`FUSED_PROVIDER` / `GPS_PROVIDER` / `NETWORK_PROVIDER`) que detecta movimientos automáticamente, recalcula en vivo las distancias a las estaciones y avanza los pasos de navegación.
4. **Selección de ubicación por buscador de ciudad o Mini-Mapa (sin cajas de latitud/longitud):**
   - Nuevo `CiudadGeocodingService.kt` con catálogo local de ciudades mexicanas + autocompletado en línea con OpenStreetMap Nominatim.
   - Nuevo selector con **Mini-Mapa interactivo (`MapView` + `MapEventsOverlay`)** en `PantallaConfiguracion.kt` para elegir cualquier punto con un toque.
5. **Gasolineras más cercanas primero + Conducción guiada (Gráfica y por Voz) + Botón Google Maps:**
   - Todas las vistas priorizan primero las estaciones más cercanas a la posición actual.
   - Nuevo `OsrmRoutingService.kt` + mejoras en `PantallaMapa.kt`: traza la **ruta real por calles** en el mapa, muestra un **banner superior estilo Google Maps** con cada maniobra, dicta las indicaciones por voz (`TextToSpeech`) y ofrece junto a él el botón directo **"Google Maps"** para abrir la ruta externa.
6. **Registro de Vehículo e investigación de consumo (`km/L`) + Comparativa real Precio vs Distancia:**
   - Nuevo `CatalogoVehiculosService.kt` y `PantallaMiVehiculo.kt`: permite registrar marca, modelo, año, combustible y litros de carga; incluye base de datos de vehículos comunes en México e investigación en línea vía API de `fueleconomy.gov` (conversión automática a `km/L` y litros por kilómetro).
   - Calcula automáticamente qué estación conviene más descontando la gasolina consumida en el trayecto de ida y vuelta con el rendimiento real del vehículo registrado.
7. **Consultas y respuestas 100% por Voz:**
   - Nuevo `VozAsistenteHelper.kt` (`SpeechRecognizer` + `TextToSpeech` en español `es-MX`): permite preguntar por voz (desde el botón global **Voz** en la barra superior o desde Inicio) cuál está más cerca, cuál es más barata, cuál conviene más y por qué, cuánto gasta tu auto o pedir *"Llévame a la mejor opción"*, respondiendo todo con voz.
8. **Home limpio centrado en el usuario y panel de Configuración separado:**
   - Se eliminaron de `PantallaInicio.kt` y del menú lateral todos los contadores técnicos de registros/memoria.
   - `PantallaInicio.kt` ahora muestra únicamente ubicación/auto activos, asistente de voz, tarjeta de **Mejor Opción Real para tu Auto** y la lista de **Gasolineras Más Cercanas** con botones rápidos para conducir o abrir Google Maps.
   - Nueva `PantallaConfiguracion.kt` concentra ajustes de ubicación (buscador de ciudad / mini-mapa / rastreo continuo), voz, modo oscuro manual/automático por sensor de luz y actualización del catálogo nacional CRE.
9. **Renombre del paquete de código:**
   - El paquete pasó de `com.example.gazosmart` a `com.example.zitgas` (código, pruebas, `applicationId`/`namespace` en `build.gradle.kts` y carpeta `app/schemas/com.example.zitgas.data.room.ZitGasDatabase/`).
10. **Mapa base con MapTiler:**
   - Los servidores públicos de OpenStreetMap bloqueaban la app con HTTP 403 ("Access blocked"). Se cambió la fuente de teselas a MapTiler (`data/map/TileSources.kt`, estilo `streets-v2`).
   - La clave se lee de `local.properties` (`maptiler.key`) y se expone con `BuildConfig`; el archivo está ignorado por git.
   - Verificado en el Xiaomi: el mapa carga calles y la ruta OSRM se dibuja sin marca de agua.
11. **Mapa a pantalla completa con capas flotantes:**
   - El banner de guía y la barra de progreso ya no empujan el mapa; se dibujan como capa superior fija.
   - La lista de gasolineras es una capa inferior con botón **Ocultar lista / Mostrar gasolineras**, para mover el mapa libremente.
   - Verificado en el Xiaomi: el banner no se mueve al deslizar el mapa y la lista se oculta y se muestra.
12. **Pulido de interacción y estilos del mapa:**
   - Banner de guía compacto: una línea con la maniobra y el botón **Más** para ver destino y pasos.
   - Marcadores diferenciados: la posición del usuario en azul y las gasolineras con el color del semáforo de precio (verde, amarillo, rojo o gris sin dato).
   - Estilo oscuro de MapTiler en modo oscuro y estilo claro en modo claro, en el mapa y en el mini-mapa de Configuración.
   - Botón **Ocultar lista / Mostrar gasolineras** con su color original del tema.
   - Atribución visible "© MapTiler © OpenStreetMap contributors" en el mapa y en el mini-mapa.
   - Botón flotante para recentrar en la ubicación del usuario: aparece durante la guía cuando el usuario arrastra el mapa. El mapa se centra al cambiar la estación seleccionada (sin guía) o la ubicación (con guía), no en cada recomposición.
   - Ruta con contorno blanco bajo la polilínea.
   - Marcadores sin burbujas de información: los datos se muestran en la tarjeta inferior. Mini-mapa con marcadores de la ubicación guardada y de las gasolineras cercanas.
   - Mini-mapa de Configuración: el arrastre no desplaza la página y el mapa se centra al cambiar la ubicación guardada (buscador, sugerencia o toque).
   - Mapa principal: se centra al cambiar la estación seleccionada y, durante la guía, en la posición del usuario.
   - El gesto de deslizar para abrir el menú lateral queda desactivado en el mapa y en Configuración; el botón ☰ sigue disponible.
   - Verificado en el Xiaomi: cambio de ubicación con sugerencias, arrastre del mapa sin mover la página, estilos claro y oscuro y banner compacto.

---

## 2. Lo que ya está al 100%

- [x] Eliminación total de botones y lógica de borrado de estaciones.
- [x] Eliminación del límite de 30 estaciones y carga masiva nacional de la API oficial de la CRE (~15,000 estaciones, cifra aproximada no verificada en el código) en Room SQLite.
- [x] Rastreo continuo de ubicación GPS en tiempo real con recálculo automático de distancias.
- [x] Buscador de ciudades con sugerencias autocompletadas y selección visual en Mini-Mapa (sin campos manuales de latitud/longitud).
- [x] Ordenamiento automático poniendo primero las gasolineras más cercanas.
- [x] Conducción guiada dentro de la app (polilínea por calles OSRM + banner gráfico paso a paso + indicaciones habladas por TTS) y botón directo a Google Maps.
- [x] Registro de vehículo del usuario (marca, modelo, año, investigación de `km/L`) integrado con el cálculo de ahorro neto (precio por litro vs combustible gastado por distancia).
- [x] Consultas por voz (`SpeechRecognizer`) y respuestas habladas (`TextToSpeech`) en toda la aplicación.
- [x] Pantalla de Inicio limpia orientada al conductor y módulo independiente de Configuración.
- [x] **Recálculo automático de ruta (Re-routing > 100 m):** detecta en tiempo real la desviación perpendicular sobre los tramos de la polilínea activa y recalcula automáticamente la ruta OSRM + indicaciones por voz al superar los 100 metros.
- [x] **Mapa base MapTiler** (`data/map/TileSources.kt`, estilos `streets-v2` y `streets-v2-dark`, clave en `local.properties` expuesta con `BuildConfig`) con atribución visible en el mapa y en el mini-mapa.
- [x] **Mapa a pantalla completa con capas flotantes:** banner de guía compacto ("Más"/"Menos"), botón "Ocultar lista / Mostrar gasolineras", botón de recentrar durante la guía, ruta con contorno blanco y marcadores por semáforo de precio (usuario en azul).
- [x] **Mini-mapa de Configuración:** marcadores de ubicación y gasolineras cercanas, centrado al cambiar la ubicación guardada y contención del scroll mientras el dedo está sobre el mapa.
- [x] Gesto de deslizar para abrir el menú lateral desactivado en Mapa y Configuración (el botón ☰ sigue activo) y estilo de mapa según el tema claro/oscuro.
- [x] **Migración de Vehículo e Historial de Cálculos a Room SQLite v2 (`zitgas_room.db`):** el perfil vehicular (`vehiculos`) se migró de `SharedPreferences` a Room con migración no destructiva `MIGRATION_1_2`, habilitando además la tabla relacional `historial_calculos` conectada a `PantallaCalculadoraDesvios.kt`, `PantallaMiVehiculo.kt` y `VozAsistenteHelper.kt`.

---

## 3. Lo que falta / Mejoras Opcionales Futuras

- [ ] **Pruebas de micrófono y GPS en calle con dispositivo físico:** en el emulador el audio de micrófono y movimiento GPS requieren simulación (por ello se incluyeron también chips/entrada rápida en el asistente y controles de paso en la guía); probar en celular físico permitirá validar el reconocimiento de voz en ambiente real con ruido vehicular.
- [ ] **Sincronización en la nube multiusuario para evaluaciones y filas:** las reseñas de servicio y reportes de espera siguen siendo locales en SQLite; si en el futuro se desea compartir reportes entre distintos conductores en tiempo real, faltaría conectar un backend compartido (ej. Firebase/Supabase).
