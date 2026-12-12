# Distribución

## Artefactos

```sh
./build.sh assembleRelease   # dist/meteosix-release.apk
./build.sh bundleRelease     # dist/meteosix-release.aab
```

La firma se toma de `~/keystores/meteosix`, montada de solo lectura en el
contenedor. El keystore y sus contraseñas **no** están en el repositorio. Hay
que guardar una copia offline: sin ella no se pueden publicar actualizaciones
con la misma firma.

## Versión

- `versionName`: `0.5.2`.
- `versionCode`: `10`.
- Próximas versiones: `major*10000 + minor*100 + patch` y tag `vX.Y.Z`.
- No se crea ningún tag ni release sin petición explícita.

## GitHub Releases + Obtainium

El APK se adjunta a un release de GitHub y Obtainium puede seguirlo. El
repositorio es público y la licencia es GPLv3, así que los releases y el código
son accesibles para cualquiera.

## F-Droid

Requisitos: código fuente público, licencia libre, sin dependencias
propietarias y build reproducible. La app cumple GPLv3 y no usa Google Play
Services, pero F-Droid necesita un repositorio público y metadatos en
`fdroiddata`. Es una tarea posterior, no bloqueante.

## Checklist de release

- [ ] `./build.sh test` y `./build.sh lint` en verde.
- [ ] `./build.sh assembleRelease` y `bundleRelease`.
- [ ] Verificar la firma con `apksigner verify`.
- [ ] Instalar el APK release en un dispositivo/emulador.
- [ ] Probar modo demo, clave real, ciudades, ajustes y widget.
- [ ] Actualizar `CHANGELOG.md` y `versionCode`.
- [x] Repositorio público con licencia GPLv3.
- [x] Crear el release y el tag `v0.5.2`.

La **clave API de MeteoSix nunca se sube al repositorio**: cada usuario la
introduce en Ajustes y se guarda cifrada en el dispositivo.
