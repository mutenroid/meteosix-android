# Capturas

Capturas del emulador Android 36 (API 36, `x86_64`) con la app en **modo
demostración**, tomadas durante la Fase 3/4.

| Fichero | Pantalla |
|---|---|
| `tiempo.png` | Tiempo actual, próximas horas y próximos días |
| `horas-pagina-2.png` | Segunda página de horas, con `+1d` |
| `dias.png` | Lista de días y fuente de datos |
| `ciudades.png` | Ciudades en modo demostración |
| `ajustes.png` | Ajustes, clave API y sliders |
| `widget.png` | Widget 3×2 en la pantalla de inicio |
| `galego.png` | Interfaz en gallego |
| `release.png` | APK release firmado, en modo demostración |
| `error-ajustes.png` | Error de clave con acceso a Ajustes y Ciudades |
| `ajustes-clave.png` | Clave visible y validación |
| `clave-invalida.png` | Resultado de una clave no válida |
| `ajustes-tema.png` | Selector de tema en modo oscuro |

Para regenerarlas:

```sh
./build.sh assembleDebug
./emulator.sh start
./emulator.sh wait
./emulator.sh install
./emulator.sh shot
```
