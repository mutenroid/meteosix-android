# Contribuir

## Ramas y PRs

- Cada cambio va en **una rama** y **una PR**. Nunca se commitea a `main`.
- Nombres: `feature/...`, `fix/...`, `docs/...`, `chore/...`.
- No se mergea ni se etiqueta una versión sin petición explícita.

## Commits

- En español, imperativo y con [Conventional Commits][cc]:
  `feat:`, `fix:`, `docs:`, `build:`, `chore:`.
- Identidad: `mutenroid <1957796+mutenroid@users.noreply.github.com>`.

## Antes de una PR

```sh
./build.sh test
./build.sh lint
```

- Si el cambio es visible para el usuario, actualizar `CHANGELOG.md`.
- La descripción de la PR debe decir qué cambia, cómo se ha verificado y qué
  queda pendiente.
- No commitear claves, `keystore`, `.env`, `local.properties` ni `dist/`.

## Estilo

- Kotlin oficial, Compose y Material 3.
- Sin dependencias de Google Play Services.
- Las decisiones nuevas se documentan en `PLAN.md` o en `docs/`.

[cc]: https://www.conventionalcommits.org/es/v1.0.0/
