# Proceso de desarrollo y uso de Codex

## Organización y trazabilidad

El proyecto se desarrolló individualmente sobre `main`. El historial local muestra una identidad de autor y las referencias `main` y `origin/main`. Los commits agrupan entregas por funcionalidades o hitos de validación. [AGENTS.md](../AGENTS.md) define las convenciones y exige validación antes de cerrar tareas. [TASKS.md](../TASKS.md) organiza el trabajo y recoge los resultados de validación.

| Fase | Entrega observable en el historial |
| --- | --- |
| 1. Base | Arquitectura inicial y navegación en `2a00ddf` |
| 2. Datos | Entidades, DAO y persistencia Room en `40748a7` |
| 3. Funciones principales | Lista y creación en `73b9c8e`, edición y ciclo de vida en `c09ea4f`, proyectos en `965a26a` |
| 4. Funciones adicionales | Inicio en `8d62fb1`, calendario en `991ccc0`, búsqueda en `a50e340` y recordatorios en `eb4d6e2` |
| 5. Validación | Pruebas en `a9c2815`, mejoras de interfaz en `10da3b2` y registro de pruebas manuales en `ae97318` |

GitHub Issues complementó la hoja de ruta. Los mensajes de commit enlazan **Notifications** con [#1](https://github.com/SergioDamasoGuerra/TaskPlannerApp/issues/1), **Unit and Integration Tests** con [#2](https://github.com/SergioDamasoGuerra/TaskPlannerApp/issues/2), **UI Improvements** con [#3](https://github.com/SergioDamasoGuerra/TaskPlannerApp/issues/3) y **Manual Testing** con [#4](https://github.com/SergioDamasoGuerra/TaskPlannerApp/issues/4). La referencia al cierre se obtiene del historial local.

## Participación de Codex y del desarrollador

Codex CLI fue la herramienta principal de generación e implementación. Gran parte del código de la aplicación fue generado por Codex bajo requisitos e instrucciones del desarrollador, que definió y ordenó el alcance, fijó restricciones, revisó las entregas y se reservó la creación de commits. El desarrollador llevó a cabo la validación manual final que quedó registrada en `TASKS.md`.

Entre las contribuciones de Codex figuran el armazón Compose y la navegación, la capa Room, los flujos de tareas y proyectos, el dashboard, calendario, filtros, recordatorios y casos de prueba. La validación registrada combinó compilaciones con el wrapper, pruebas unitarias e instrumentadas y comprobaciones puntuales en el emulador. [Detalle de pruebas](TESTING.md)

### Ejemplos reales de instrucciones

Fragmentos literales de solicitudes empleadas durante el desarrollo:

- «Primero, analiza la estructura actual del proyecto, la configuración de Gradle y las dependencias.»
- «Vamos a implementar la Phase 2 - Data de TASKS.md.»
- «Implementa únicamente "Search and filters" de la Phase 4 en TASKS.md.»
- «La aplicación ya es funcional y ha superado las pruebas automatizadas. La prioridad es conservar esa estabilidad.»

Las solicitudes delimitaban el alcance de cada iteración, enumeraban criterios de aceptación y pedían ejecutar las comprobaciones pertinentes antes de actualizar la hoja de ruta.

## Decisiones técnicas verificables

- **Un módulo y MVVM ligero.** La navegación está centralizada en `TaskPlannerNavHost`, y `TaskPlannerApplication` realiza la inyección manual. La UI observa ViewModels y los repositorios encapsulan Room y DataStore.
- **Persistencia local con evolución de esquema.** Room exporta los esquemas v1 y v2. La migración conserva las tareas, y la relación opcional con proyectos usa `ON DELETE SET NULL`.
- **Fechas de calendario y recordatorios nativos.** La fecha límite se mantiene como `LocalDate`. La hora y la zona local se aplican al calcular el instante de un aviso. `AlarmManager.setAndAllowWhileIdle(RTC_WAKEUP)` permite programarlo con el proceso cerrado, sujeto a las restricciones de Android.
- **Validación incremental.** El registro distingue las pruebas de cálculo, la integración con Room y Android y el recorrido manual. [Registro en TASKS.md](../TASKS.md)

## Límites y puntos por confirmar

El historial y la hoja de ruta identifican entregas, pero el repositorio no conserva el registro completo de cada sesión de Codex, la revisión de cada línea ni una métrica de autoría por archivo. Los ejemplos citados son extractos de las solicitudes disponibles.

La comprobación de higiene se limitó a los archivos versionados del árbol actual y a patrones habituales de claves y credenciales. No aparecieron coincidencias en esa revisión puntual ni APK, AAB, almacenes de claves, `local.properties` o cachés de compilación versionados. El wrapper y los esquemas Room son artefactos versionados necesarios. Esta comprobación no cubre todo el historial Git ni equivale a una auditoría de secretos.

Queda por confirmar con el desarrollador el contenido remoto de los issues y cualquier detalle de revisiones que quiera añadir a la memoria académica. La versión de la aplicación declarada en Gradle es `1.0` con `versionCode = 1`. La identificación de la entrega mediante un tag o release queda a cargo del desarrollador.
