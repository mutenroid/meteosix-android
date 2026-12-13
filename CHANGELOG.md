# Changelog

Todos los cambios relevantes de **MeteoSix Weather**. El formato sigue la idea
de [Keep a Changelog](https://keepachangelog.com/es-ES/1.0.0/) y el proyecto
usa versionado semántico.

## [0.5.3] - 2026-12-13

### Corregido

- Las horas del widget quedan alineadas aunque solo algunas lleven `+1d`.
- Las flechas de ciudad del widget ya no tienen fondo, son más grandes y más
  fáciles de pulsar.
- La etiqueta `Demo` se muestra debajo de la temperatura para no romper la
  línea del estado del cielo.

## [0.5.2] - 2026-12-12

### Corregido

- A Coruña se puede buscar y añadir siempre: en modo demostración, sin clave
  o cuando la API no la devuelve.
- La búsqueda usa la clave configurada aunque el modo demostración esté activo.

## [0.5.1] - 2026-12-12

### Añadido

- Versión de la app alineada a la derecha de Ajustes en el menú lateral.

### Corregido

- La búsqueda de ubicaciones se lanza con la acción «Buscar» del teclado y
  oculta el teclado al buscar.
- Buscar «Coruña» prueba también «A Coruña» y variantes sin acentos.

## [0.5.0] - 2026-12-12

### Añadido

- Menú lateral con las ubicaciones guardadas, gestión de ubicaciones y Ajustes.
- La barra superior muestra el nombre de la app y el botón de menú.
- La franja de próximas horas se desplaza horizontalmente con swipe en la app.
- Al tocar la franja de horas del widget se pasa a la siguiente página.

### Cambiado

- "Ciudades" pasa a llamarse "Ubicaciones" en toda la app.
- La hora de actualización se muestra como `22:57h`, junto al botón de refresco.
- Al abrir la app se usan los datos cacheados; solo se consulta la API si no hay
  caché para la ubicación activa.
- Se eliminan las flechas izquierda/derecha de la franja horaria del widget.

### Corregido

- Solo se muestra un indicador de carga; la capa bloqueante prevalece.
- En próximos días se muestra primero la temperatura máxima y después la mínima.
- El botón de actualizar del widget vuelve a estar sin fondo.

## [0.4.0] - 2026-12-08

### Añadido

- Hora de actualización junto al botón de refresco del widget.
- El widget vuelve solo a la franja horaria actual tras 5 minutos sin uso.
- Marcador `+1d` en las horas del día siguiente del widget.
- Animación bloqueante mientras se consultan datos.
- Selector de tema: sistema, claro u oscuro.
- Botón de refresco con icono en la pantalla principal.

### Corregido

- Se elimina la etiqueta "Datos guardados".
- Botones del widget con áreas táctiles más grandes y fondo sutil, sin
  aumentar la altura.

## [0.3.1] - 2026-12-08

### Corregido

- Al reanudar la app se sincroniza la ciudad activa con la elegida en el
  widget, sin llamar a la API.

## [0.3.0] - 2026-12-08

### Añadido

- El correo de solicitud de clave incluye un cuerpo redactado.
- Caché por ciudad: cambiar de ciudad usa los datos guardados y no llama a la API.
- El refresco manual y el programado cargan y cachean todas las ciudades.
- Volver de Ajustes sin cambios ya no refresca la previsión.
- Flechas de ciudad contiguas en la app y en el widget.
- Widget 4×2 con viento, lluvia, humedad, presión, seis horas y actualización.
- Pull-to-refresh en la pantalla principal.

### Corregido

- Las flechas de ciudad del widget cambian la ciudad sin llamar a la API.
- R8 conserva las acciones del widget.

## [0.2.1] - 2026-12-08

### Corregido

- R8 eliminaba las clases `ActionCallback` del widget en la build de release;
  las flechas de ciudad/horas y el refresco del widget no funcionaban. Se
  añaden reglas de retención.

## [0.2.0] - 2026-12-08

### Añadido

- Mostrar u ocultar la clave API mientras se escribe.
- Validación de la clave contra la API antes de guardarla.
- Modo demostración automático si la clave deja de ser válida.
- Cambio de ciudad con gesto horizontal y flechas suaves, con transición.
- Nombre de la ciudad activa siempre visible.
- Hora real de la última actualización.
- Widget 4×2 con flechas de ciudad y de horas, refresco y apertura de la app.
- Actualización de la previsión al tirar hacia abajo.

### Corregido

- La pantalla de error ya no bloquea el acceso a Ajustes y Ciudades.
- La clave API se recorta antes de guardarla y enviarla.

## [0.1.1] - 2026-12-08

### Corregido

- La clave API se recorta antes de guardarla y de enviarla; los espacios o
  saltos de línea del correo ya no provocan el error 006.
- Las pantallas de carga, error y vacío mantienen siempre el acceso a
  **Ajustes** y **Ciudades**, para poder corregir o borrar la clave sin borrar
  los datos de la app.

## [0.1.0] - 2026-12-08

### Añadido

- Andamiaje Gradle para AGP 9.5.3, Gradle 9.9.3 y Kotlin 2.4.21 con built-in
  Kotlin.
- Catálogo de versiones en `gradle/libs.versions.toml`.
- Contenedor Podman con JDK 21, SDK 37.1 y build-tools 37.0.0.
- `build.sh` para compilar, testear y pasar lint sin instalar nada en el host.
- Proyecto Compose con Material 3, tema claro/oscuro, splash y edge-to-edge.
- Tres propuestas de icono en `docs/iconos/`.
- Documentación base: compilación, arquitectura, contribución y privacidad.
- Pantalla del tiempo con tiempo actual, próximas 24 h en tres páginas y hasta
  cuatro días, con iconos de día y noche.
- Ciudades guardadas, búsqueda con `findPlaces` y cambio de ciudad activa.
- Ajustes con clave API cifrada con Android Keystore, modo demostración, días
  de previsión y intervalo de refresco.
- Ubicación aproximada, caché persistente y refresco periódico con WorkManager.
- Emulador Android 36 en Podman con capturas y comandos de interacción.
- Widget 3×2 con el tiempo actual y las próximas horas, con botón para
  añadirlo desde Ajustes.
- Firma de release con Keystore, R8, APK y AAB; traducción completa de la
  interfaz al gallego.
