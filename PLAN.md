# Plan de construcción — MeteoSix Weather para Android

Documento de traspaso. Está pensado para que **otra sesión de OpenCode en otro
equipo** pueda continuar el trabajo sin contexto previo. Léelo entero antes de
tocar nada, y luego lee `AGENTS.md`.

- **Estado:** plan revisado (v3) y aprobado. Implementación **no iniciada**.
- **Última actualización:** 2026-12-08
- **Repo:** <https://github.com/mutenroid/meteosix-android> (privado)
- **Extensión de referencia congelada en:** `v1.2.0` (`c8d0fe8`)

---

## 0. Cambios de las revisiones

### Revisión v3 (2026-12-08)

Correcciones tras contrastar el plan con el código de la extensión y los
artefactos reales del SDK:

1. `tests/parser.test.js` tiene **43 comprobaciones** (5 `assert` + 38
   `assertEquals`), no 46.
2. `tests/fixtures/forecast.json` es una respuesta **sintética**, no real.
3. Compose 1.13 y core 1.19 exigen **`compileSdk 37`**, no 37.1. Se mantiene
   37.1 como versión fijada y se documenta cómo se declara (`compileSdkMinor`).
4. El intervalo mínimo de refresco pasa a **15 min**, el mínimo de WorkManager.
5. Se añade **caché persistente para el widget** y se descarta pedir ubicación
   en segundo plano.
6. Fechas y horas se fijan a **`Europe/Madrid`**, también en los tests.
7. Versiones actualizadas a los últimos parches: AGP **9.5.3**, Gradle
   **9.9.3** y Compose BOM **2026.12.00** (Compose 1.13.1). Kotlin se queda en
   2.4.21; 2.5.0 queda para probar en la Fase 0.
8. Se añade un catálogo de dependencias (`libs.versions.toml`) con OkHttp 5.5.1,
   kotlinx.serialization 1.13.0, Navigation Compose 2.10.2, WorkManager 2.12.0,
   DataStore 1.3.0 y Lifecycle 2.11.1.
9. Se documentan los requisitos de Android 16 (`targetSdk 36`): edge-to-edge
   obligatorio, predictive back y permisos/privacidad.
10. El emulador puede usar **API 37.0**; se mantiene **API 36** como principal.
11. Se corrige el enlace del manual (v5.1) y se añaden los límites y errores
    reales de la API (214, 215, máximo de días).

### Revisión v2 (2026-11-24)

La revisión de 2026-11-24 detectó que tanto la extensión como el ecosistema
Android habían evolucionado desde que se escribió la v1. Resumen de lo
corregido:

1. La extensión pasó a **v1.2.0**: nueva operación **`getSolarInfo`**, **iconos
   día/noche** e **horizonte real de 96 h (~4 días)**. El cálculo de `endTime`
   cambió para evitar el error 215.
2. El ecosistema Android saltó una generación: **AGP 9.5**, **Gradle 9.9**,
   **Kotlin 2.4**, **Compose BOM 2026.11.01**, que exige **`compileSdk 37`**
   como mínimo (se fija 37.1).
3. **AGP 9 trae *built-in Kotlin***: ya **no** se aplica el plugin
   `org.jetbrains.kotlin.android`. Aplicarlo rompe el build.
4. Verificado que **`minSdk 26` sigue siendo válido**: el nuevo mínimo por
   defecto de AndroidX es **24**, no 26 o superior.
5. El coste de red por refresco sube a **3 peticiones por ciudad** (previsión,
   solar y lugares) en lugar de 1–2. Hay que diseñar la caché con eso en mente.
6. El token de la cuenta `mutenroid` caducó y hubo que reautenticarlo. Ver
   sección 13.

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
| Target | **`targetSdk 36`** (base elegida; Play lo exige desde el 31/08/2026, pero la app no va a Play. Se revisará 37 tras probar Android 17) |
| Compile | **`compileSdk 37.1`** (mínimo de Compose 1.13: 37; 37.1 es la versión fijada) |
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
`mutenroid`). **Congelado en `v1.2.0`.**

Es una extensión de GNOME Shell 49–50 en JavaScript. **Contiene todo lo que hay
que replicar**: parser, iconos, textos, formato y reglas de negocio.

```sh
gh auth login -h github.com -u mutenroid
git clone https://github.com/mutenroid/meteosix-weather.git ~/dev/meteosix-weather
cd ~/dev/meteosix-weather && git checkout v1.2.0
```

### Ficheros que importan

| Fichero | Qué aporta |
|---|---|
| `lib/meteosix.js` | Cliente HTTP, URL, `findPlaces()`, `fetchForecast()`, **`fetchSolarInfo()`**, `parseForecast()`, **`parseSolarInfo()`**, `buildForecastEndTime()`. **Fuente de verdad del parser** |
| `lib/skyicons.js` | Mapa `sky_state` → icono y etiqueta. Incluye **`NIGHT_ICONS`** y `skyIconName(state, isNight)` |
| `lib/format.js` | Formato de temperatura, viento, lluvia, horas, días, "hace N min", **`isNight()`**, `isTomorrow()` |
| `lib/locations.js` | Ciudades guardadas, `normalizeMunicipality()`, `formatPlace()` |
| `lib/mock.js` | Datos simulados, incluido **`createMockSolarInfo()`** |
| `lib/geoclue.js` | Validación de la caja de Galicia (`isInGalicia`) |
| `tests/fixtures/forecast.json` | **Respuesta sintética** con la estructura de la API (2 días, 7 instantes). Copiar al proyecto Android; no cubre las 96 h |
| `tests/parser.test.js` | Casos ya validados, incluidos los de sol/noche. **Portar a JUnit** |
| `tests/locations.test.js` | Ciudades guardadas, `normalizeMunicipality()`, `formatPlace()`. **Portar también** |
| `CHANGELOG.md` | Historial; útil para paridad de comportamiento |

Los tests de la extensión se ejecutan con `gjs` y **pasan**, así que sus
resultados son el criterio de aceptación del port a Kotlin.

---

## 4. La API de MeteoSix

- **Base:** `https://servizos.meteogalicia.gal/apiv5/`
- **Documentación:** <https://www.meteogalicia.gal/web/modelos-numericos/meteosix>
- **Manual v5.1 (PDF):** <https://meteo-estaticos.xunta.gal/datosred/infoweb/meteo/proxectos/meteosix/API_MeteoSIX_v5.1_es.pdf>
- **Clave gratuita** pidiéndola por correo a
  `administracion-web.meteogalicia@xunta.gal`. Va ligada al correo del
  solicitante y es **de uso privado**.
- **Comprobado el 2026-12-08:** `apiv5` es la versión vigente y `apiv6`
  responde 404. Sin clave, la API devuelve `005` con HTTP 200. El certificado
  TLS es de GlobalSign y encadena con los CA del sistema; no hace falta
  pinning.

### Límites comprobados en el manual v5.1

- `getNumericForecastInfo`: máximo **7 días** por petición (96 h reales).
- `getSolarInfo`: máximo **365 días**.
- `coords` y `locationIds`: máximo **20** por petición.
- `startTime` es opcional; si se omite, empieza en el instante actual.
- `endTime` anterior a hoy exige `startTime`.
- `lang` admite `es`, `gl` y `en`; por defecto, `en`.
- `format` por defecto, `application/json`.

### Operaciones usadas (tres)

| Operación | Para qué | Notas |
|---|---|---|
| `getNumericForecastInfo` | Previsión horaria | La principal |
| **`getSolarInfo`** | Amanecer y atardecer por día | **Opcional**: si falla, se usan iconos diurnos |
| `findPlaces` | Buscador de localidades | Solo en la pantalla de ciudades |

### Variables solicitadas

`sky_state`, `temperature`, `wind`, `precipitation_amount`,
`relative_humidity`, `air_pressure_at_sea_level`, `cloud_area_fraction`.

### Estructura de la respuesta

```text
features[0].properties.days[].variables[].values[]
```

`getSolarInfo` usa una forma distinta: `days[].variables[0].sunrise` y
`.sunset`, ambos instantes ISO.

### Detalles que ya han causado problemas (no repetirlos)

- `wind` usa `moduleValue` y `directionValue`, **no** `value`.
- `timeInstant` trae el desfase sin dos puntos (`+01`); normalizarlo antes de
  construir la fecha. En la extensión lo hace `normalizeInstant()`.
- `findPlaces` devuelve `"features": null` (no `[]`) cuando no hay resultados.
  Busca **localidades**, no concellos: `coruna` no encuentra nada, `Lugo` sí.
- `sky_state` puede traer valores nuevos; si aparece uno, añadirlo al mapa con
  un fallback (`dialog-question-symbolic` / "Sin datos").
- **`endTime`**: no es `ahora + días`. Se calcula como el **final del último
  día natural solicitado**, es decir, medianoche del día `hoy + días` menos un
  segundo. Con `ahora + días` la API devuelve el error **215**.
- **Horizonte real: 96 h (~4 días).** La API acepta hasta 7 días, pero los
  modelos WRF solo publican 96 h. Los días sin datos **no se muestran**, no se
  rellenan con ceros.
- MeteoSix devuelve **salidas de modelos, no observaciones**: el «tiempo
  actual» es la previsión de la hora en curso. Se indica en «Acerca de».
- La cobertura es **solo Galicia**.

### Códigos de error

| Código | Significado | Mensaje para el usuario |
|---|---|---|
| `005` | Falta la clave | "Falta la clave API" |
| `006` | Clave inválida | "La clave API no es válida" |
| `200`/`201` | Sin ubicación / ambas | Error de configuración |
| `214` | `endTime` anterior a hoy | Usar `startTime` o ampliar el rango |
| `215` | Intervalo mayor que el máximo de la API (7 días) | Limitar a 7 días; la app pide 4 reales |
| `216` | Sin datos | "No hay datos para esta ubicación" |
| `217` | Fuera de cobertura | "MeteoSix solo cubre Galicia" |

Cualquier código no listado se muestra como error genérico con el mensaje que
devuelva la API; no se oculta.

---

## 5. Stack de compilación aislado (Podman)

**Verificado en el equipo de origen** (Fedora 44, Podman 5.8.9 rootless):

| Comprobación | Resultado |
|---|---|
| Podman rootless operativo | ✅ |
| `docker.io/library/eclipse-temurin:21-jdk` | ✅ Ya descargada, OpenJDK 21.0.13 |
| `dl.google.com` (SDK y Maven de Google) | ✅ HTTP 200 |
| `/dev/kvm` accesible por el usuario (modo 0666) | ✅ |
| `/dev/kvm` dentro de un contenedor Podman | ✅ |
| Imagen pública con SDK de Android lista | ❌ Ninguna de 7 probadas |
| Imagen pública de emulador válida | ⚠️ Solo `budtmo/docker-android`, y **solo llega a Android 14** |
| System image API 26 `x86_64` | ✅ Disponible, variante `default` (sin Google APIs) |
| System image API 28 `x86_64` | ✅ Disponible |
| System image API 36 `x86_64` | ✅ Disponible |
| System image API 37.0 `x86_64` | ✅ Disponible, variante `default` |

**Conclusión:** hay que construir las imágenes nosotros. No existe atajo.

### Versiones a fijar (verificadas el 2026-12-08)

| Componente | Versión |
|---|---|
| AGP | **9.5.3** |
| Gradle | **9.9.3** (AGP 9.5 exige ≥ 9.6.0) |
| Kotlin | **2.4.21** (KGP mínimo que trae AGP 9: 2.2.10; 2.5.0 disponible, se evalúa en Fase 0 y solo se sube si Compose/AGP lo aceptan) |
| Compose BOM | **2026.12.00** (Compose 1.13.1, Material3 1.5.0; exige Kotlin ≥ 2.2 y `compileSdk 37` como mínimo) |
| Glance | **1.2.0** (estable) + `glance-material3` **1.2.0** |
| `activity-compose` | 1.13.0 |
| `core-ktx` | 1.19.1 |
| Build Tools | **37.0.0** |
| Platform | **`platforms;android-37.1`** |
| `cmdline-tools` | `latest` |

### Dependencias de la app (a fijar en el catálogo)

| Componente | Versión | Uso |
|---|---|---|
| WorkManager | **2.12.0** | Refresco periódico; mínimo 15 min |
| DataStore | **1.3.0** | Preferencias y caché persistente |
| Lifecycle | **2.11.1** | `viewmodel-compose` y `runtime-compose` |
| Navigation Compose | **2.10.2** | Navegación entre las cuatro pantallas |
| OkHttp | **5.5.1** | HTTP y `MockWebServer` en tests |
| kotlinx.serialization | **1.13.0** | DTOs y caché JSON; plugin 2.4.21 |
| kotlinx.coroutines | **1.11.0** | `android` y `test` |
| core-splashscreen | **1.2.0** | Arranque en Android 12+ |

Tests: JUnit 4.13.2, Truth 1.4.5, Turbine 1.2.1, `androidx.test.ext:junit`
1.3.0, Espresso 3.7.0 y Compose UI Test (BOM). Todo se declara en
`gradle/libs.versions.toml`; sin versiones dinámicas (`+`, `latest.release`).

### Estructura prevista

```text
meteosix-android/
├── Containerfile           # JDK 21 + cmdline-tools + platform 37.1 + build-tools 37
├── emulator/
│   └── Containerfile       # emulador + system-images api-26 / api-36 / api-37.0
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

- **JDK 25 no sirve** para Gradle 9.x en esta configuración. Por eso el JDK 21
  va dentro de la imagen. AGP 9.5 pide **JDK 17 como mínimo**.
- **AGP 9 usa *built-in Kotlin***: **no aplicar** `org.jetbrains.kotlin.android`
  ni `kotlin-android`. Si se aplica, el build falla. Para fijar Kotlin 2.4.21,
  lo más fiable es declarar `org.jetbrains.kotlin.plugin.compose` 2.4.21 en la
  raíz con `apply false`: Gradle alinea KGP a esa versión. Si se opta por
  `buildscript { classpath(...) }`, añadir también `kotlinCompilerClasspath`
  para que el compilador embebido no se quede atrás.
- **Sin KSP, Room, Hilt ni kapt en la Fase 0.** AGP 9 built-in Kotlin exige KSP
  2.3.10+ y todavía tiene aristas; este proyecto no los necesita. Si se añaden,
  verificar compatibilidad y documentarlo.
- **`compileSdk 37.1` no es un entero.** AGP 9 lo declara con
  `compileSdk = 37` + `compileSdkMinor = 1`, o con el bloque
  `compileSdk { version = release(37) { minorApiLevel = 1 } }`. El mínimo que
  exigen Compose 1.13 y core 1.19 es 37; 37.1 es la versión fijada, no un
  requisito de las librerías.
- `cmdline-tools` necesita `yes | sdkmanager --licenses` en el build.
- El emulador en contenedor necesita `--device /dev/kvm` y `-no-window` si es
  headless.
- Modo ventana con Wayland desde Podman rootless: **no verificado**. Plan B:
  XWayland. Plan C: capturas + `adb shell input tap`.
- **`platforms;android-37.1`** existe y **también hay system image de API 37.0**
  (`default`, `x86_64`). Para el emulador se usa API 36 como principal (coincide
  con `targetSdk 36`) y API 37.0 como secundaria para probar Android 17.
- **`local.properties` no debe existir en el contenedor.** El SDK se localiza por
  `ANDROID_HOME` / `ANDROID_SDK_ROOT`. Si se copia un `local.properties` del
  host con `sdk.dir`, apunta a una ruta inexistente y el build falla. Está en
  `.gitignore`, pero conviene no crearlo nunca.
- **Caché de Gradle y `--userns`:** con Podman rootless el UID del contenedor
  puede no coincidir con el del host y dejar ficheros sin permisos. Montar el
  volumen de caché con `--userns=keep-id` (o usar `--user $(id -u):$(id -g)`).
  Si aparecen errores de permisos en `.gradle`, es esto.
- **Primera ejecución sin red:** el contenedor descarga dependencias de Maven en
  cada build hasta que la caché se llena. Un build en frío tarda bastante más
  que los siguientes.

### Riesgo de la combinación (decisión tomada)

`compileSdk 37.1` + AGP 9.5 + Compose 2026.12 es una combinación **muy
reciente**, y es probable que aparezcan problemas de configuración poco
documentados.

**Decisión del usuario (2026-11-24): se va con Compose 1.13.** No se baja a
Compose 1.11 ni a `compileSdk 36`. Si aparece un problema, se resuelve, no se
esquiva. Cualquier solución temporal debe quedar documentada en
`docs/compilacion.md` con su motivo y la condición para revertirla.

---

## 6. Arquitectura de la aplicación

- **Compose + Material 3**, MVVM con `ViewModel` + `StateFlow`.
- `SavedStateHandle` para la ciudad y la página de horas seleccionadas, de modo
  que sobrevivan a la muerte del proceso.
- Sin framework de inyección de dependencias pesado (Hilt no es necesario para
  este tamaño). Constructores explícitos y una clase de composición manual.
- Módulos lógicos (paquetes dentro de `app`, no hace falta multi-módulo):

```text
com.mutenroid.meteosix/
├── data/          # cliente HTTP, DTOs, parser, repositorio, cache
├── domain/        # modelos: Forecast, DayForecast, HourForecast, SavedLocation, SolarDay
├── ui/            # pantallas Compose, tema, viewmodels
├── widget/        # Glance
├── location/      # LocationManager + validación de la caja de Galicia
└── settings/      # DataStore + cifrado con Keystore
```

### Pantallas (paridad con el widget)

1. **Tiempo** — lugar, actual con icono y temperatura, próximas 24 h en tres
   páginas de 8 con marca `+1d`, hasta 4 días reales, última actualización.
2. **Ciudades** — lista, añadir por búsqueda, borrar. Flechas `< >` en la
   cabecera para alternar.
3. **Ajustes** — clave API, días de previsión, intervalo (15–240 min), seguir
   ubicación, modo demostración. Aviso de que el horizonte real es ~4 días.
4. **Primeros pasos** — cómo pedir la clave por correo y dónde pegarla.

### Iconos día/noche

- Android no trae los iconos simbólicos de Adwaita. Se usan **Material Symbols**
  (Apache 2.0) o vectores propios, con un mapa `sky_state` → `ImageVector` y
  variantes nocturnas para `SUNNY`, `HIGH_CLOUDS` y `PARTLY_CLOUDY`.
- Se consulta `getSolarInfo` **en paralelo** con la previsión (la extensión lanza
  ambas y espera la solar después).
- `isNight(epoch, solar)` devuelve noche si el instante es **anterior al
  amanecer** o **posterior/igual al atardecer** de ese día.
- De noche, solo `SUNNY`, `HIGH_CLOUDS` y `PARTLY_CLOUDY` cambian de icono (luna
  y luna con nubes). El resto mantiene el icono diurno.
- Si `getSolarInfo` falla, **no es un error**: se mantienen los iconos diurnos y
  la previsión se muestra igual.

### Caché por ciudad (2 × N)

Cada refresco pide, **por ciudad**: previsión + solar (+ lugares solo al buscar).
Con N ciudades guardadas eso son `2 × N` peticiones por ciclo. Reglas:

- Previsión y solar se piden **en paralelo**; la previsión se pinta en cuanto
  llega, sin esperar al sol.
- La caché se **poda**: las ciudades que ya no existen se descartan.
- Cambiar de ciudad **usa la caché**, no lanza petición nueva.
- Si la solar falla, se conserva la anterior si la había.
- **Intervalo mínimo: 15 min.** Es el mínimo de `WorkManager` para trabajo
  periódico. Para bajar a 10 min haría falta `AlarmManager` o un servicio en
  primer plano, y no compensa.
- WorkManager es *best-effort*: Doze o el ahorro de batería pueden retrasar el
  refresco; la UI muestra siempre la hora real de la última actualización.
- **Caché persistente para el widget.** Además de la caché en memoria, se
  guarda la última previsión y el sol por ciudad en DataStore (JSON). El widget
  pinta desde ahí sin red y sigue mostrando datos tras reiniciar el proceso;
  WorkManager la actualiza.
- **Sin ubicación en segundo plano.** No se solicita
  `ACCESS_BACKGROUND_LOCATION`: el refresco periódico usa la última ubicación
  conocida (`getLastKnownLocation`) o la ciudad activa. La ubicación precisa
  solo se pide con la app en primer plano.

### Fechas y zona horaria

- Todo el parseo y el formato usan **`Europe/Madrid`**
  (`ZoneId.of("Europe/Madrid")`), igual que el parámetro `tz` de la API. No se
  usa la zona del dispositivo.
- Afecta a la agrupación por días, `parseSolarInfo`, `isNight`, `formatHour` e
  `isTomorrow`.
- Los tests fijan esa zona o inyectan un `Clock`; el contenedor de compilación
  suele estar en UTC y no debe decidir el resultado.

### Red, datos y errores

- **OkHttp 5.5.1** con timeouts de 20 s, `User-Agent`
  `MeteoSix-Android/<versionName> (Android <sdk>)` y reintento con espera
  exponencial solo para timeouts y 5xx. Los errores de clave o de rango no se
  reintentan.
- **kotlinx.serialization 1.13.0** para DTOs y caché. `ignoreUnknownKeys = true`,
  campos numéricos anulables y `features: null` tratado como lista vacía.
- La clave viaja en la query. En release **no se activa** el interceptor de
  logs; en debug se redacta `API_KEY`. Tampoco se registra la URL completa.
- Si falla la red, se pinta la última caché con la marca de hora y un aviso de
  «sin conexión»; no se borra lo que ya había.

### Permisos y privacidad

- Permisos: `INTERNET`, `ACCESS_NETWORK_STATE` y `ACCESS_COARSE_LOCATION`.
  **No** se pide ubicación precisa, ubicación en segundo plano ni notificaciones.
- Ubicación aproximada (suficiente para una previsión por concello). Si el
  usuario la deniega, se usa la ciudad guardada o la búsqueda manual.
- `android:allowBackup="false"` (o reglas que excluyan ajustes y caché),
  `FLAG_SECURE` en la pantalla de la clave y `usesCleartextTraffic="false"`.
- Sin analítica, sin publicidad, sin terceros y sin enviar la ubicación a
  ningún servidor propio.

### UI en Android 16+

- `targetSdk 36` obliga a **edge-to-edge**: `enableEdgeToEdge()` y tratar los
  insets con `Scaffold`/`WindowInsets`. No hay opt-out en Android 16.
- **Predictive back** activo por defecto: usar `OnBackPressedDispatcher`,
  `BackHandler` o Navigation Compose. No sobrescribir `onBackPressed()`.
- Material 3 con color dinámico en Android 12+ y paleta propia de reserva;
  tema claro/oscuro, escala de fuente y rotación.
- Accesibilidad: descripciones en iconos, contraste y tamaños táctiles;
  `core-splashscreen` para el arranque.

### Internacionalización

- `values/` es el **español base** y `values-gl/` el gallego. No se duplica
  `values-es`; solo tendría sentido con un base en inglés.
- `android:localeConfig` + `res/xml/locales_config.xml` para el selector de
  idioma por app de Android 13+. En Android 8–12 se sigue el idioma del sistema;
  no se añade AppCompat solo para esto.
- Las etiquetas de `sky_state` van a recursos, no al código. El `lang` de la API
  sigue al idioma de la UI (`es`/`gl`) para los nombres de lugar.
- El formato numérico mantiene la paridad con la extensión (`17°`,
  `13 km/h SO`, `0.8 l/m²`) usando `Locale.ROOT` para el decimal, con tests
  explícitos.

### Seguridad de la clave

- Cifrada con **Android Keystore**: clave AES/GCM, y en DataStore solo el
  ciphertext y el IV. No se usa `EncryptedSharedPreferences` (deprecado).
- Si el Keystore invalida la clave (restauración, cambio de bloqueo), se borra
  el valor y se pide de nuevo; no se cae la app.
- Excluida de logs, de copias de seguridad y de capturas de pantalla.
- Nunca en el repositorio ni en el APK: la introduce cada usuario.

### Widget

- Glance 1.2.0 + `glance-material3`. `GlanceAppWidgetReceiver` exportado y
  `appwidget-provider` con tamaños, `targetCellWidth/Height`, `resizeMode`,
  `previewImage` y descripción.
- `updatePeriodMillis = 0`: el sistema no refresca; lo hace WorkManager cada
  15 min o al abrir la app.
- Estado en `GlanceStateDefinition` sobre DataStore; pinta la última previsión
  sin red y muestra la hora de actualización.
- Tema claro/oscuro, tamaños 2×1 y 4×2 como mínimo, y descripciones de
  accesibilidad.
- El widget no pide ubicación: usa la ciudad activa o la última conocida.

### Pruebas

- Unitarios JVM: parser, solar, formato, `normalizeMunicipality`/`formatPlace`,
  DTOs y mapeo de errores. `Clock` fijo y `Europe/Madrid`; casos de cambio de
  hora (marzo/octubre) y de medianoche.
- Cliente HTTP con `MockWebServer` (005, 006, 215, 216, 217, JSON inválido y
  timeout) y `Turbine` para los `Flow`.
- UI Compose: estados de carga/error/vacío/datos, cambio de ciudad y ajustes.
  Capturas opcionales.
- `./build.sh test` y `./build.sh lint` en cada PR. CI opcional con GitHub
  Actions solo para test+lint (los runners no tienen `/dev/kvm`); el emulador
  se queda en local.

---

## 7. Fases de trabajo

**Cada fase es una rama y una PR.** Ver las reglas de trabajo en `AGENTS.md`.

### Fase 0 — Andamiaje y stack

- Estructura Gradle para **AGP 9.5.3 + Gradle 9.9.3 + Kotlin 2.4.21**, **sin**
  plugin de Kotlin (built-in).
- `compileSdk 37.1` (`compileSdkMinor = 1`), `targetSdk 36`, `minSdk 26`.
- Catálogo `gradle/libs.versions.toml` con todas las versiones de la sección 5.
- `Containerfile`, `build.sh`, proyecto Compose vacío con tema, splash y
  `enableEdgeToEdge()`.
- Generar **3 propuestas de icono** (sección 9) y enseñarlas como PNG.
- Crear el **keystore de release** y guardarlo fuera del repo desde el primer
  día; perderlo impide actualizar la app.
- Documentación base: `AGENTS.md`, `README.md`, `CHANGELOG.md`,
  `CONTRIBUTING.md`, `PRIVACY.md`, `docs/`.

**Aceptación:** `./build.sh assembleDebug` produce un APK y `./build.sh test` +
`./build.sh lint` pasan sin instalar nada en el host. Si surge un problema con
la combinación de versiones, **se resuelve**; no se baja de versión (decisión de
la sección 5).

### Fase 1 — Núcleo de datos

- Cliente HTTP con **OkHttp 5.5.1** y DTOs con **kotlinx.serialization**.
- Puerto del parser a Kotlin: `parseForecast`, `buildForecastEndTime`,
  `normalizeInstant`/`instantToEpoch`.
- **`fetchSolarInfo` + `parseSolarInfo`**.
- Copiar `tests/fixtures/forecast.json` y portar `createMockForecast` /
  `createMockSolarInfo`.
- Portar `tests/parser.test.js` a JUnit, **incluidos los casos de sol/noche**.
- Portar `tests/locations.test.js` (ciudades guardadas, `normalizeMunicipality`,
  `formatPlace`).
- Tests de cliente con `MockWebServer`: 005, 006, 214, 215, 216, 217, JSON
  inválido y timeout.
- Casos de cambio de hora (marzo/octubre) y de medianoche.

**Aceptación:** `./build.sh test` verde, con los 43 casos del parser, los de
`locations` y los del cliente. Los tests fijan `Europe/Madrid`.

### Fase 2 — Pantalla Tiempo

- Pantalla principal con paridad visual y de datos.
- **Iconos día/noche** con fallback a diurnos.
- Estados de carga, error y vacío.
- Edge-to-edge y predictive back (Android 16+).
- Material 3 con color dinámico y paleta propia de reserva.
- Accesibilidad, escala de fuente y rotación.

**Aceptación:** capturas del emulador mostrando datos reales y el modo demo,
con fuente grande y en horizontal.

### Fase 3 — Ciudades

- Ciudades guardadas, búsqueda con `findPlaces`, borrar, alternar con `< >`.
- Caché con precarga y poda (sección 6).

**Aceptación:** capturas del flujo completo.

### Fase 4 — Ajustes, clave y ubicación

- DataStore + cifrado AES/GCM con Keystore, pantalla de ajustes, primeros pasos.
- `LocationManager` con ubicación aproximada y validación de Galicia.
- Refresco periódico con WorkManager (mínimo 15 min), usando la última
  ubicación conocida y sin pedir ubicación en segundo plano.
- Manejo de errores 005/006/214/215/216/217.
- `allowBackup="false"`, `FLAG_SECURE` en la pantalla de la clave y
  `usesCleartextTraffic="false"`.
- Aviso del horizonte real de ~4 días.

**Aceptación:** capturas de cada estado de error.

### Fase 5 — Emulador en contenedor

- `emulator.sh` con modo headless y modo ventana.
- System image **API 36** como principal y **API 37.0** como secundaria.
- Flags base: `-no-window -no-audio -no-boot-anim -gpu swiftshader_indirect
  -no-snapshot`; capturas con `adb exec-out screencap -p`.
- Documentar en `docs/emulador.md` cómo lo usa el usuario.

**Aceptación:** el usuario abre el emulador con ventana y navega por la app;
también funciona headless para capturas.

### Fase 6 — Widget de pantalla de inicio

- Glance 1.2.0 + `glance-material3` con el tiempo actual y las próximas horas.
- Iconos día/noche también en el widget.
- `GlanceAppWidgetReceiver` y `appwidget-provider` con tamaños, preview y
  `updatePeriodMillis = 0`.
- Estado en `GlanceStateDefinition` sobre DataStore; WorkManager refresca.
- El widget pinta desde la caché persistente sin red, incluso tras reiniciar
  el proceso.

**Aceptación:** captura del widget en la pantalla de inicio del emulador, en
claro y oscuro, tras reiniciar el proceso y sin red.

### Fase 7 — Idiomas y distribución

- Traducción completa a gallego (`values-gl`) sobre el español base (`values/`),
  `localeConfig` e idioma por app. No crear `values-es`.
- Keystore, R8 con reglas para `@Serializable`, `versionCode`/`versionName`
  (`major*10000 + minor*100 + patch`, tag `vX.Y.Z`), APK y AAB firmados.
- Release en GitHub con el APK adjunto y notas; metadatos de F-Droid y
  Obtainium.
- Atribución a MeteoGalicia y licencia GPLv3 visibles en «Acerca de».

**Aceptación:** APK instalable en un móvil real, actualizable con Obtainium y
con el idioma por app funcionando en Android 13+.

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
| `docs/compilacion.md` | El stack Podman, paso a paso y versiones fijadas |
| `docs/emulador.md` | Cómo arrancar el emulador |
| `docs/api-meteosix.md` | Endpoints, variables, `endTime`, códigos de error |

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

**La implementación NO se hace aquí.** Este apartado existe solo como
referencia de un entorno donde el stack se verificó, no como requisito.

- Fedora 44, 16 núcleos, 31 GB RAM, 143 GB libres.
- GNOME Shell 50 en Wayland, `gjs` 1.88.
- Podman 5.8.9 rootless, SELinux en *Enforcing*.
- Node 24 (asdf), Java 25 (asdf), ImageMagick, Python 3 con Pillow.
- `sudo` **pide contraseña**: cualquier instalación en el host la hace el
  usuario, no el agente.

El equipo nuevo **no necesita nada de eso** salvo Podman (sección 12bis). En
particular, `gjs` y GNOME solo hicieron falta para validar la extensión, no para
la app.

---

## 12. Qué hacer al empezar

**La implementación se hace en un equipo distinto del de origen.** Este plan no
asume nada instalado en la máquina nueva. Los pasos están en orden; no saltar
ninguno.

### 12.1. Comprobar la cuenta de GitHub

El repo es **privado** y vive en `mutenroid`. Sin sesión válida, la API devuelve
404 aunque el repo exista.

```sh
gh auth status                      # mutenroid debe ser la cuenta ACTIVA
gh auth switch -u mutenroid         # si aparece manuelamr como activa
```

Si el token ha caducado (*"Invalid username or token"*):

```sh
gh auth login -h github.com -u mutenroid
```

### 12.2. Clonar este repo

```sh
mkdir -p ~/dev && cd ~/dev
git clone https://github.com/mutenroid/meteosix-android.git
cd meteosix-android
```

### 12.3. Clonar la extensión de referencia en `v1.2.0`

Es la **especificación funcional**. Sin ella no se puede portar el parser.

```sh
cd ~/dev
export GH_TOKEN=$(gh auth token --user mutenroid)
git clone https://github.com/mutenroid/meteosix-weather.git
cd meteosix-weather && git checkout v1.2.0
```

Debe contener `lib/meteosix.js`, `lib/skyicons.js`, `lib/format.js`,
`lib/locations.js`, `lib/mock.js` y `tests/fixtures/forecast.json`.

### 12.4. Comprobar Podman

```sh
podman --version                                    # ≥ 5.x
podman run --rm docker.io/library/eclipse-temurin:21-jdk java -version
```

Debe imprimir **OpenJDK 21**. Si no hay Podman, el usuario lo instala; el agente
**no** debe instalarlo en el host.

### 12.5. Comprobar requisitos del emulador (solo si se va a usar)

```sh
ls -l /dev/kvm        # debe existir y ser accesible (no basta con leerlo)
podman run --rm --device /dev/kvm docker.io/library/eclipse-temurin:21-jdk \
    sh -c 'ls -l /dev/kvm'
```

Si `/dev/kvm` no es accesible, el emulador irá por software (muy lento) o no
arrancará. El usuario debe añadirse al grupo `kvm` y reiniciar sesión. **En el
equipo de origen no hizo falta** porque el dispositivo está en modo 0666.

### 12.6. Publicar

Las fases 0–7 ya están implementadas. El release está firmado en local, pero
no se ha creado ningún tag ni release. Antes de publicar hay que decidir la
visibilidad del repositorio (ahora privado); ver `docs/distribucion.md`.

### 12.7. Reglas que no cambian

**No mergear ni etiquetar nada** hasta que el usuario lo pida explícitamente.
Cada fase es una rama y una PR.

---

## 12bis. Qué NO hace falta en el equipo nuevo

Para que nadie pierda tiempo instalando cosas:

- **No** hace falta Android Studio.
- **No** hace falta el SDK de Android en el host: va dentro de la imagen.
- **No** hace falta Gradle en el host: lo aporta el wrapper, ejecutado en el
  contenedor.
- **No** hace falta JDK en el host. Ni siquiera el 21: va en la imagen.
- **No** hace falta `gjs` ni GNOME: la extensión solo se lee como referencia,
  no se ejecuta. Sus tests en JS **no** hay que correrlos (ver 12ter).
- **No** hace falta `node` para el proyecto Android.
- **No** hace falta una clave de API de MeteoSix para desarrollar: los tests
  usan el fixture. Solo hace falta para probar contra la API real, y es opcional.

## 12ter. La clave API y los tests

- `tests/fixtures/forecast.json` es una **respuesta sintética** ya guardada
  (2 días, 7 instantes). Los tests del parser **no necesitan red ni clave**.
  No cubre el horizonte de 96 h ni todos los estados; cuando haya clave,
  guardar una respuesta real como fixture adicional (sin clave) para completar
  la cobertura.
- En la extensión, `tests/parser.test.js` **no** usa clave; `tests/api.test.js`
  sí, y se salta si falta `METEOSIX_API_KEY`.
- Para el port a Kotlin: **portar `parser.test.js` y `locations.test.js`**.
  `api.test.js` es una prueba manual contra el servicio real, no un test
  unitario.
- La clave real **nunca** se commitea. Ni en tests, ni en fixtures, ni en
  `build.gradle`.

### Contenido exacto a portar

`tests/parser.test.js` de la extensión tiene **43 comprobaciones** (5 `assert` +
38 `assertEquals`). Como
referencia de lo que debe quedar cubierto en JUnit:

| Grupo | Qué comprueba |
|---|---|
| Lectura del fixture | Concello, valores nulos ignorados, estado del cielo, temperatura, viento (velocidad y dirección), humedad, presión |
| Agrupación por días | Horas desde el instante actual, dos días agrupados, mínima/máxima/precipitación/estado dominante por día |
| Tiempo | Desfase horario `+01` normalizado, rango de 7 días, día que termina hoy, límite de 7 días |
| Marcador `+1d` | La hora de hoy no lo lleva, la de mañana sí |
| **Sol y noche** | `parseSolarInfo`, hora de salida y puesta, mediodía no es noche, madrugada sí |
| **Iconos** | Nocturno despejado, nocturno poco nuboso, diurno despejado, etiqueta de lluvia |
| Formato | Temperatura, viento, precipitación |
| Errores | Respuesta vacía lanza `MeteoSixError` con código `empty` |
| Demo | Datos simulados: 3 días, 24 horas, temperaturas, datos solares |

Además, `tests/locations.test.js` cubre ciudades guardadas,
`normalizeMunicipality` y `formatPlace`; se porta también.

**Criterio de aceptación de la Fase 1:** los 43 casos equivalentes en verde,
más los de `locations` y los del cliente HTTP.

---

## 13. Cuentas y autenticación

Resumen de lo esencial; el detalle operativo está en 12.1.

- El repo vive en la cuenta **`mutenroid`**, no en `manuelamr`.
- `gh auth status` debe mostrar `mutenroid` como **cuenta activa**. Si no:
  `gh auth switch -u mutenroid`.
- **El token caduca.** El 2026-11-24 estaba inválido y hubo que reautenticar con
  `gh auth login -h github.com -u mutenroid`. Si los `git fetch` fallan con
  *"Invalid username or token"*, es esto.
- Los repos son **privados**: sin sesión válida, la API devuelve 404 aunque
  existan.
- Identidad de git en los repos de `mutenroid`:
  ```sh
  git config user.name mutenroid
  git config user.email 1957796+mutenroid@users.noreply.github.com
  ```
  Si se commitea con otra identidad, GitHub no atribuye los commits a la cuenta.

---

## 14. Glosario de decisiones

Por si otra sesión se pregunta «¿y por qué así?»:

| Decisión | Motivo |
|---|---|
| Compose 1.13, sin repliegue | Elección explícita del usuario. Se resuelven los problemas, no se esquivan |
| `minSdk 26` | Petición del usuario (Android 8). Verificado que AndroidX sigue soportándolo |
| Sin Play Services | F-Droid y distribución fuera de Play. FusedLocation queda descartado |
| Cada usuario su clave | El manual de MeteoSix dice que la clave es privada y ligada al correo del solicitante |
| GPLv3 | La extensión de referencia ya es GPLv3; la app es obra derivada |
| Podman y no SDK en el host | Petición del usuario: máximo aislamiento, nada instalado en el sistema |
| GitHub Releases y no Play | El usuario descarta Play por coste y burocracia |
| Sin Hilt | El proyecto es pequeño; constructores explícitos bastan y evitan KSP |
| Español y gallego | Idioma de la comunidad y de la propia Xunta |
| `compileSdk 37.1` | Decisión del usuario; las librerías exigen 37 como mínimo |
| Refresco mínimo 15 min | `WorkManager` no admite trabajo periódico por debajo de 15 min |
| `Europe/Madrid` en el código | La API usa `tz=Europe/Madrid`; la zona del dispositivo no debe alterar agrupación ni formato |
| Caché del widget en disco | El widget debe pintar sin red y sobrevivir a reiniciar el proceso |
| Sin ubicación en segundo plano | Evita un permiso adicional; basta la última ubicación conocida o la ciudad activa |
| OkHttp 5 + kotlinx.serialization | HTTP con timeouts y tests con `MockWebServer`; JSON sin KSP |
| Sin KSP/Room/Hilt | AGP 9 built-in Kotlin todavía tiene aristas con KSP y aquí no hacen falta |
| Navigation Compose 2.10 | Back stack y predictive back con APIs soportadas |
| Edge-to-edge y predictive back | `targetSdk 36` los activa por defecto en Android 16 |
| Ubicación aproximada | Una previsión por concello no necesita precisión |
| `values/` español + `values-gl` | `values` es el fallback; `values-es` sería redundante |
| API 36 principal, 37.0 secundaria | `targetSdk 36` y prueba de Android 17 |
