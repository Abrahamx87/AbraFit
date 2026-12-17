# AbraFit

App de gym personal de Abraham, basada en [LibreFit](https://github.com/LibreFitOrg/LibreFit) (GPL-3.0-or-later).

- Rotación Full Body A → B → C con tarjeta "Siguiente sesión" y reglas de compensación.
- Rutinas precargadas con superseries (A1 → 60 s → A2 → 2 min), rangos de reps y RIR.
- Resultados al terminar: series, reps, volumen vs la vez pasada, récords (1RM estimado) y aviso de "sube peso".
- Actualizaciones dentro de la app desde las releases de este repo (`org.librefit.update`).

## Publicar una versión

Cambia `abraFitVersion` en `app/build.gradle.kts` y sube el cambio a `main`: GitHub Actions compila,
firma y publica la release `v<versión>`; la app la encuentra en menos de un minuto.
