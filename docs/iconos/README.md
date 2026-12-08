# Propuestas de icono

Las tres propuestas están en SVG y PNG de 512×512. La app usa de momento la
**propuesta 1** como icono provisional; la elección final se hace en la Fase 0.

| Propuesta | Fichero | Idea |
|---|---|---|
| 1 (elegida) | `icono-elegido.svg` | Sol a la derecha, nube geométrica y horizonte que sugiere la ría |
| 2 | `propuesta-2-nube-galicia.svg` | Nube con la silueta de Galicia; muy identificable, pero se emborrona a tamaños pequeños |
| 3 | `propuesta-3-gota-sol.svg` | Gota y sol minimalistas; limpio pero menos distintivo |

La propuesta 1 es la elegida: sol y nube estilizados, formas gruesas y legibles
a 48 dp. `icono-elegido.png` es la vista de 512×512; el icono real es el
adaptativo vectorial, con capa monocroma para los iconos tematizados de
Android 13+.

`propuestas.png` es una vista conjunta para comparar.

El icono adaptativo vive en `app/src/main/res/mipmap-anydpi-v26/` con capa de
fondo, frontal y monocroma. Al ser vectorial no hacen falta PNG por densidad.
