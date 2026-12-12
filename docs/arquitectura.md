# Arquitectura

Aplicación Android en Kotlin con Jetpack Compose y Material 3, MVVM con
`ViewModel` + `StateFlow`. Sin inyección de dependencias pesada: constructores
explícitos.

## Estructura

```text
com.mutenroid.meteosix/
├── data/          # cliente HTTP, DTOs, parser, repositorio, caché
├── domain/        # Forecast, DayForecast, HourForecast, SavedLocation, SolarDay
├── ui/            # pantallas Compose, tema, viewmodels
├── widget/        # Glance
├── location/      # LocationManager + validación de Galicia
└── settings/      # DataStore + cifrado con Keystore
```

En la Fase 0 solo existe `MainActivity` y el tema; el resto se añade en las
fases 1–6.

## Capas

- **data:** OkHttp 5.5.1, kotlinx.serialization 1.13.0, parser de MeteoSix y
  caché en memoria + DataStore.
- **domain:** modelos inmutables; sin dependencias de Android.
- **ui:** Compose, `StateFlow`, estados de carga/error/vacío/datos.
- **widget:** Glance, `GlanceStateDefinition` y WorkManager.
- **location:** `LocationManager` con ubicación aproximada y caja de Galicia.
- **settings:** DataStore con la clave cifrada en Keystore.

## Decisiones

- **Sin Google Play Services:** ni Firebase, ni FusedLocation, ni analítica.
- **Sin KSP/Room/Hilt:** el tamaño del proyecto no lo justifica y AGP 9
  built-in Kotlin todavía tiene aristas con KSP.
- **`Europe/Madrid`** para todo el parseo y formato; no se usa la zona del
  dispositivo.
- **Compose + Material 3**, edge-to-edge y predictive back desde el primer día.
- **Menú lateral** para ubicaciones y Ajustes; la barra superior solo muestra el
  nombre de la app y el botón de menú.
- **Abrir la app usa la caché:** solo se consulta la API si no hay datos de la
  ubicación activa. El refresco manual y el programado siguen cargando todo.
- **Widget:** los `RemoteViews` no admiten `HorizontalScrollView`, así que la
  franja de horas no puede tener swipe horizontal. Se toca la franja para pasar
  a la siguiente página.

Ver `PLAN.md` para el detalle y las fases.
