# MeteoSix Weather (Android)

Aplicación Android con la previsión oficial de MeteoGalicia (MeteoSix),
equivalente al widget de GNOME Shell del mismo nombre.

> **Estado:** en construcción. El plan de trabajo completo está en
> [`PLAN.md`](PLAN.md).

## Qué será

- Previsión oficial para cualquier localidad de Galicia.
- Tiempo actual, próximas 24 horas y hasta 7 días.
- Ciudades guardadas con cambio rápido entre ellas.
- Widget de pantalla de inicio.
- Español y gallego.
- Sin Google Play Services, sin analítica, sin publicidad.

## Requisitos

- **Android 8** o superior.
- Una **clave API de MeteoSix**, gratuita, solicitándola por correo a
  `administracion-web.meteogalicia@xunta.gal`. Es personal y va ligada a tu
  correo.

## Compilar

Todo el stack de compilación vive en un contenedor Podman. **No hace falta
instalar el SDK de Android, Gradle ni un JDK en el sistema.**

```sh
./build.sh assembleDebug   # APK de depuración en dist/
./build.sh test            # tests unitarios
./build.sh bundleRelease   # AAB de release
```

Detalles en [`docs/compilacion.md`](docs/compilacion.md) (a crear en la Fase 0).

## Instalar

El APK se distribuye por **GitHub Releases**. Descarga el último APK y ábrelo en
el móvil; tendrás que permitir "instalar apps desconocidas". Para actualizaciones
automáticas puedes usar [Obtainium](https://github.com/ImranR98/Obtainium)
apuntando a este repositorio.

> La app no está en Google Play. Play Protect puede mostrar un aviso al
> instalarla; es normal al instalar software fuera de la tienda.

## Licencia

GPLv3. Ver [`LICENSE`](LICENSE) (se añade en la Fase 0).

## Créditos

Datos meteorológicos: [MeteoGalicia](https://www.meteogalicia.gal/) (Xunta de
Galicia), a través de la API de MeteoSix.
