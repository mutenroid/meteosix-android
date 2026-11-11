# Plan de construcción — MeteoSix Weather para Android

Documento de traspaso. Está pensado para que **otra sesión de OpenCode en otro
equipo** pueda continuar el trabajo sin contexto previo. Léelo entero antes de
tocar nada, y luego lee `AGENTS.md`.

- **Estado:** plan aprobado, implementación **no iniciada**.
- **Última actualización:** 2026-11-11
- **Repo:** <https://github.com/mutenroid/meteosix-android> (privado)

---

## 1. Objetivo

Aplicación Android con la previsión oficial de MeteoGalicia (MeteoSix), con la
misma información y el mismo comportamiento que la extensión de GNOME Shell ya
existente, adaptada a móvil y con widget de pantalla de inicio.

No es un rediseño: es una **paridad funcional** con el widget de escritorio. La
extensión es la especificación de referencia.

---

## 2. Decisiones cerradas

Estas decisiones están tomadas y **no se reabren** sin petición explícita del
usuario.

| Tema | Decisión |
|---|---|
| Nombre de la app | **MeteoSix Weather** |
| Package id | **`com.mutenroid.meteosix`** |
| Mínimo | **Android 8** (`minSdk 26`) |
| Target | **`targetSdk 36`** (obligatorio desde el 31/08/2026 para apps nuevas) |
| Lenguaje / UI | **Kotlin + Jetpack Compose + Material 3** |
| Compilación | **Todo en Podman rootless**. Cero instalaciones en el host |
| JDK | **21 dentro del contenedor**. No tocar asdf ni el JDK 25 del host |
| Google Play Services | **Prohibido**. Nada de Firebase ni FusedLocation |
| Ubicación | `LocationManager` de AOSP |
| Clave API | **Cada usuario mete la suya**. Nunca embebida en el APK |
| Distribución | **GitHub Releases** + Obtainium. F-Droid opcional más adelante |
| Google Play Store | **Descartado** (burocracia y coste) |
| Idiomas | **Español y gallego** |
| Licencia | **GPLv3** |
| Icono | Adaptativo + capa monocroma. Se elige entre 3 propuestas en la Fase 0 |

### Por qué sin Play Services

Es un requisito derivado de la distribución elegida: F-Droid exige builds sin
dependencias propietarias, y el usuario descartó Play Store. Cualquier
dependencia de `com.google.android.gms` rompe ese objetivo. Si en el futuro se
quiere añadir, será una decisión nueva y consciente.

---

## 3. Proyecto de referencia (la especificación)

Repo: <https://github.com/mutenroid/meteosix-weather> (privado, cuenta
`mutenroid`).

Es una extensión de GNOME Shell 49–50 en JavaScript. **Contiene todo lo que hay
que replicar**: parser, iconos, textos, formato y reglas de negocio.

```sh
export GH_TOKEN=$(gh auth token --user mutenroid)
git clone https://github.com/mutenroid/meteosix-weather.git ~/dev/meteosix-weather
```

### Ficheros que importan

| Fichero | Qué aporta |
|---|---|
| `lib/meteosix.js` | Cliente HTTP, construcción de URL, `findPlaces()`, `fetchForecast()`, `parseForecast()`. **La fuente de verdad del parser** |
| `lib/skyicons.js` | Mapa `sky_state` → icono y etiqueta en español |
| `lib/format.js` | Formato de temperatura, viento, lluvia, horas, días, "hace N min" |
| `lib/locations.js` | Ciudades guardadas, `normalizeMunicipality()`, `formatPlace()` |
| `lib/mock.js` | Datos simulados del modo demostración |
| `lib/geoclue.js` | Validación de la caja de Galicia (`isInGalicia`) |
| `tests/fixtures/forecast.json` | **Respuesta real** de la API. Copiarla al proyecto Android como fixture de test |
| `tests/parser.test.js` | Casos de test ya validados. **Portarlos a JUnit** |
| `CHANGELOG.md` | Historial de la extensión; útil para paridad de comportamiento |

Los tests de la extensión se ejecutan con `gjs` y **pasan**, así que sus
resultados son el criterio de aceptación del port a Kotlin.

---

## 4. La API de MeteoSix

- **Base:** `https://servizos.meteogalicia.gal/apiv5/`
- **Documentación:** <https://www.meteogalicia.gal/web/modelos-numericos/meteosix>
- **Manual v5 (PDF):** <https://meteo-estaticos.xunta.gal/datosred/infoweb/meteo/proxectos/meteosix/API_MeteoSIX_v5_es.pdf>
- **Clave gratuita** pidiéndola por correo a
  `administracion-web.meteogalicia@xunta.gal`. Va ligada al correo del
  solicitante y es **de uso privado**.

### Operaciones usadas

- `findPlaces` — buscador de localidades.
- `getNumericForecastInfo` — previsión numérica horaria.

### Variables solicitadas

`sky_state`, `temperature`, `wind`, `precipitation_amount`,
`relative_humidity`, `air_pressure_at_sea_level`, `cloud_area_fraction`.

### Estructura de la respuesta

```text
features[0].properties.days[].variables[].values[]
```

### Detalles que ya han causado problemas (no repetirlos)

- `wind` usa `moduleValue` y `directionValue`, **no** `value`.
- `timeInstant` trae el desfase sin dos puntos (`+01`); hay que normalizarlo
  antes de construir la fecha.
- `findPlaces` devuelve `"features": null` (no `[]`) cuando no hay resultados.
  Busca **localidades**, no concellos: `coruna` no encuentra nada, `Lugo` sí.
- `sky_state` puede traer valores nuevos; si aparece uno, añadirlo al mapa con
  un fallback.
- Máximo **7 días** de previsión, 20 puntos por petición.
- La cobertura es **solo Galicia**.

### Códigos de error

| Código | Significado | Mensaje para el usuario |
|---|---|---|
| `005` | Falta la clave | "Falta la clave API" |
| `006` | Clave inválida | "La clave API no es válida" |
| `200`/`201` | Sin ubicación / ambas | Error de configuración |
| `215` | Rango de días fuera de límite | Limitar a 4 días |
| `216` | Sin datos | "No hay datos para esta ubicación" |
| `217` | Fuera de cobertura | "MeteoSix solo cubre Galicia" |

---

## 5. Stack de compilación aislado (Podman)

**Verificado en el equipo de origen** (Fedora 44, Podman 5.8.9 rootless):

| Comprobación | Resultado |
|---|---|
| Podman rootless operativo | ✅ |
| `docker.io/library/eclipse-temurin:21-jdk` | ✅ Ejecutada, OpenJDK 21.0.13 |
| `dl.google.com` (SDK y Maven de Google) | ✅ HTTP 200 |
| `/dev/kvm` accesible por el usuario (modo 0666) | ✅ |
| `/dev/kvm` dentro de un contenedor Podman | ✅ |
| Imagen pública con SDK de Android lista | ❌ Ninguna de 7 probadas |
| Imagen pública de emulador válida | ⚠️ Solo `budtmo/docker-android`, y **solo llega a Android 14** |
| System image API 26 `x86_64` | ✅ Disponible, variante `default` (sin Google APIs) |
| System image API 36 `x86_64` | ✅ Disponible |

**Conclusión:** hay que construir las imágenes nosotros. No existe atajo.

### Estructura prevista

```text
meteosix-android/
├── Containerfile           # JDK 21 + cmdline-tools + platform 36 + build-tools
├── emulator/
│   └── Containerfile       # emulador + system-images api-26 / api-36
├── build.sh                # ./build.sh assembleDebug | test | lint | bundleRelease
├── emulator.sh             # ./emulator.sh start | stop | shot | tap | window
├── gradle/  gradlew  gradlew.bat
├── app/  core/  ...
├── docs/                   # arquitectura, compilación, emulador
└── dist/                   # APK/AAB (ignorado por git)
```

### Reglas del stack

- Gradle **siempre** dentro del contenedor. Nunca en el host.
- La caché de Gradle va a un **volumen con nombre** de Podman (`meteosix-gradle`).
- El proyecto se monta con **`:Z`** (SELinux está en *Enforcing*).
- `build.sh` debe funcionar sin argumentos especiales: detecta la imagen, la
  construye si falta y ejecuta la tarea pedida.
- Desmontar todo: `podman rmi` + `podman volume rm`. Nada debe quedar fuera de
  `~/.local/share/containers`.

### Coste esperado

Primera compilación: ~3–4 GB de descarga (imagen base + SDK). Después queda
cacheado. El emulador añade ~1,5 GB más.

### Trampas conocidas

- **JDK 25 no sirve** para Gradle 8.x. Por eso el JDK 21 va dentro de la imagen.
- `cmdline-tools` necesita `yes | sdkmanager --licenses` en el build.
- El emulador en contenedor necesita `--device /dev/kvm` y `-no-window` si es
  headless.
- Modo ventana con Wayland desde Podman rootless: **no verificado**. Plan B:
  XWayland. Plan C: capturas + `adb shell input tap`.

---

## 6. Arquitectura de la aplicación

- **Compose + Material 3**, MVVM con `ViewModel` + `StateFlow`.
- Sin framework de inyección de dependencias pesado (Hilt no es necesario para
  este tamaño). Constructores explícitos y una clase de composición manual.
- Módulos lógicos (paquetes dentro de `app`, no hace falta multi-módulo):

```text
com.mutenroid.meteosix/
├── data/          # cliente HTTP, DTOs, parser, repositorio, cache
├── domain/        # modelos: Forecast, DayForecast, HourForecast, SavedLocation
├── ui/            # pantallas Compose, tema, viewmodels
├── widget/        # Glance
├── location/      # LocationManager + validación de la caja de Galicia
└── settings/      # DataStore + cifrado con Keystore
```

### Pantallas (paridad con el widget)

1. **Tiempo** — lugar, actual con icono y temperatura, próximas 24 h en tres
   páginas de 8 con marca `+1d`, hasta 7 días, última actualización.
2. **Ciudades** — lista, añadir por búsqueda, borrar. Flechas `< >` en la
   cabecera para alternar.
3. **Ajustes** — clave API, días de previsión, intervalo (10–240 min), seguir
   ubicación, modo demostración.
4. **Primeros pasos** — cómo pedir la clave por correo y dónde pegarla.

### Seguridad de la clave

- Cifrada con **Android Keystore** y guardada en DataStore.
- Excluida de logs, de copias de seguridad y de capturas de pantalla.
- Nunca en el repositorio ni en el APK.

---

## 7. Fases de trabajo

**Cada fase es una rama y una PR.** Ver las reglas de trabajo en `AGENTS.md`.

### Fase 0 — Andamiaje y stack

- Crear estructura Gradle, `Containerfile`, `build.sh`, proyecto Compose vacío.
- Generar **3 propuestas de icono** (ver sección 9) y enseñarlas como PNG.
- Documentación base: `AGENTS.md`, `README.md`, `CHANGELOG.md`,
  `CONTRIBUTING.md`, `PRIVACY.md`, `docs/`.

**Aceptación:** `./build.sh assembleDebug` produce un APK sin instalar nada en
el host.

### Fase 1 — Núcleo de datos

- Cliente HTTP (OkHttp o `HttpURLConnection`; decidir y justificar).
- Puerto del parser a Kotlin.
- Copiar `tests/fixtures/forecast.json` de la extensión.
- Portar `tests/parser.test.js` a JUnit.

**Aceptación:** `./build.sh test` verde, con los mismos casos que la extensión.

### Fase 2 — Pantalla Tiempo

- Pantalla principal con paridad visual y de datos.
- Estados de carga, error y vacío.

**Aceptación:** capturas del emulador mostrando datos reales y el modo demo.

### Fase 3 — Ciudades

- Ciudades guardadas, búsqueda con `findPlaces`, borrar, alternar con `< >`.

**Aceptación:** capturas del flujo completo.

### Fase 4 — Ajustes, clave y ubicación

- DataStore + cifrado, pantalla de ajustes, primeros pasos.
- `LocationManager` con validación de Galicia.
- Refresco periódico con WorkManager.
- Manejo de errores 005/006/215/216/217.

**Aceptación:** capturas de cada estado de error.

### Fase 5 — Emulador en contenedor

- `emulator.sh` con modo headless y modo ventana.
- Documentar en `docs/emulador.md` cómo lo usa el usuario.

**Aceptación:** el usuario abre el emulador con ventana y navega por la app.

### Fase 6 — Widget de pantalla de inicio

- Glance widget con el tiempo actual y las próximas horas.

**Aceptación:** captura del widget en la pantalla de inicio del emulador.

### Fase 7 — Idiomas y distribución

- Traducción completa a gallego (`values-gl`), revisión de `values-es`.
- Keystore, R8, APK y AAB firmados.
- Release en GitHub con el APK adjunto y notas.

**Aceptación:** APK instalable en un móvil real.

---

## 8. Documentación a producir

| Fichero | Contenido |
|---|---|
| `PLAN.md` | Este documento |
| `AGENTS.md` | Traspaso técnico y reglas de trabajo para agentes |
| `README.md` | Qué es, cómo compilar, cómo instalar |
| `CHANGELOG.md` | Keep a Changelog, en español |
| `CONTRIBUTING.md` | Ramas, PRs, estilo, commits |
| `PRIVACY.md` | Ubicación, sin analítica, sin terceros |
| `docs/arquitectura.md` | Capas, modelos, decisiones |
| `docs/compilacion.md` | El stack Podman, paso a paso |
| `docs/emulador.md` | Cómo arrancar el emulador |
| `docs/api-meteosix.md` | Endpoints, variables, códigos de error |

---

## 9. Icono

Requisitos: icono **adaptativo** (capa de fondo + frontal, zona segura del
66 %), **capa monocroma** para iconos tematizados de Android 13+, y legible a
48 dp.

Tres propuestas, a generar en la Fase 0 como SVG y exportar con ImageMagick
(disponible en el equipo de origen) a todas las densidades (`mdpi`…`xxxhdpi`)
más un PNG de 512×512:

1. **Sol y nube con horizonte** (recomendada) — degradado azul cielo, sol bajo,
   nube geométrica, línea de horizonte que sugiere la ría.
2. **Nube con la silueta de Galicia** — muy identificable, pero se emborrona a
   tamaños pequeños.
3. **Gota y sol minimalistas** — pictograma limpio, menos distintivo.

---

## 10. Distribución

- **Canal principal:** GitHub Releases con el APK adjunto.
- **Actualizaciones automáticas:** Obtainium apuntando al repo.
- **F-Droid:** opcional, más adelante. El APK ya cumple los requisitos
  (GPLv3, sin Play Services, sin dependencias propietarias).
- Requisito que impone esto: **cero dependencias de `com.google.android.gms`**.

Aviso a documentar en el README: instalar fuera de Play exige activar "instalar
apps desconocidas" y Play Protect puede avisar.

---

## 11. Contexto del equipo de origen

Por si sirve para reproducir el entorno:

- Fedora 44, 16 núcleos, 31 GB RAM, 118 GB libres.
- GNOME Shell 50 en Wayland, `gjs` 1.88.
- Podman 5.8.9 rootless, SELinux en *Enforcing*.
- Node 24 (asdf), Java 25 (asdf), ImageMagick, Python 3 con Pillow.
- `sudo` **pide contraseña**: cualquier instalación en el host la hace el
  usuario, no el agente.

---

## 12. Qué hacer al empezar

1. Lee este `PLAN.md` completo y `AGENTS.md`.
2. Clona el proyecto de referencia `mutenroid/meteosix-weather` (privado) para
   tener el parser, los fixtures y los tests originales.
3. Comprueba que Podman funciona en el equipo nuevo:
   `podman run --rm docker.io/library/eclipse-temurin:21-jdk java -version`.
4. Crea la rama `feature/fase-0-andamiaje` y empieza por la Fase 0.
5. **No mergees ni etiquetes nada** hasta que el usuario lo pida.
