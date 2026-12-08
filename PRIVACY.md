# Privacidad

MeteoSix Weather no incluye analítica, publicidad ni servicios de terceros.

## Qué datos usa

- **Ubicación:** solo si el usuario lo autoriza, y de forma **aproximada**. Se
  usa para pedir la previsión de su concello y no se envía a ningún servidor
  propio. Las coordenadas se envían a la API de MeteoGalicia porque son
  necesarias para la consulta.
- **Ciudades guardadas:** se quedan en el dispositivo.
- **Clave API:** la introduce cada usuario. Se guarda cifrada con Android
  Keystore en DataStore y no se comparte.

## Qué no hace

- No hay cuentas, ni registro, ni seguimiento.
- No se piden permisos de ubicación en segundo plano.
- No se activan copias de seguridad de los ajustes (`allowBackup=false`).
- No se registran la clave ni las coordenadas en logs.

## Contacto

Para dudas o problemas, abre un issue en el repositorio del proyecto.
