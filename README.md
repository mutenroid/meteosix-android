# MeteoSix Weather (Android)

Aplicación Android con la previsión oficial de MeteoGalicia (MeteoSix),
equivalente al widget de GNOME Shell del mismo nombre.

> **Estado:** v0.5.0 publicada (firma, R8, APK/AAB, widget y traducciones).
> El plan completo está en [`PLAN.md`](PLAN.md). Si vienes a continuar el
> trabajo, empieza por [`START-HERE.md`](START-HERE.md).

## Qué será

- Previsión oficial para cualquier localidad de Galicia.
- Tiempo actual, próximas 24 horas y hasta 4 días reales.
- Ubicaciones guardadas con cambio rápido entre ellas.
- Iconos de día y de noche según el amanecer y el atardecer.
- Widget de pantalla de inicio.
- Español y gallego.
- Sin Google Play Services, sin analítica, sin publicidad.

> La API acepta hasta 7 días, pero los modelos de MeteoGalicia publican unas
> **96 h (~4 días)**. Los días sin datos no se muestran.

## Requisitos

- **Android 8** o superior.
- Una **clave API de MeteoSix**, gratuita, solicitándola por correo a
  `administracion-web.meteogalicia@xunta.gal`. Es personal y va ligada a tu
  correo. La app **no incluye ninguna clave**: cada usuario la pega en
  **Ajustes → Clave API**, donde se guarda cifrada. La clave nunca se sube al
  repositorio ni viaja en el APK.

## Compilar

Todo el stack de compilación vive en un contenedor Podman. **No hace falta
instalar el SDK de Android, Gradle ni un JDK en el sistema.**

```sh
./build.sh assembleDebug   # APK de depuración en dist/
./build.sh test            # tests unitarios
./build.sh lint            # Android Lint
./build.sh bundleRelease   # AAB de release
```

La primera ejecución construye la imagen Podman y descarga el SDK; después
queda cacheado. Detalles en [`docs/compilacion.md`](docs/compilacion.md).

## Emulador

```sh
./emulator.sh start
./emulator.sh wait
./emulator.sh install
./emulator.sh shot
```

Usa Android 36 en Podman con `/dev/kvm`. Detalles y limitaciones en
[`docs/emulador.md`](docs/emulador.md).

## Instalar

El APK se distribuye por **GitHub Releases**. Descarga el último APK y ábrelo en
el móvil; tendrás que permitir "instalar apps desconocidas". Para actualizaciones
automáticas puedes usar [Obtainium](https://github.com/ImranR98/Obtainium)
apuntando a este repositorio.

> El repositorio es público y el código está bajo GPLv3. Las actualizaciones
> automáticas con Obtainium apuntan a los releases de este repositorio. Ver
> [`docs/distribucion.md`](docs/distribucion.md).

> La app no está en Google Play. Play Protect puede mostrar un aviso al
> instalarla; es normal al instalar software fuera de la tienda.

## Licencia

GPLv3. Ver [`LICENSE`](LICENSE).

## Créditos

Datos meteorológicos: [MeteoGalicia](https://www.meteogalicia.gal/) (Xunta de
Galicia), a través de la API de MeteoSix.
