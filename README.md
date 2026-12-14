# TaskPlanner

TaskPlanner es una aplicación Android nativa en español para organizar tareas personales o de trabajo. Permite agruparlas por proyecto, consultar sus vencimientos y recibir recordatorios locales. La aplicación funciona sin conexión y los datos se guardan en el dispositivo.

## Funcionalidades

- **Inicio.** Contadores de tareas pendientes y completadas, resumen por prioridad y acceso directo a tareas vencidas o próximas. Los vencimientos próximos incluyen hoy y los siete días siguientes.
- **Tareas.** Creación, edición, eliminación con confirmación y cambio de estado. Cada tarea tiene un título obligatorio y admite descripción, prioridad, fecha límite y proyecto.
- **Búsqueda y filtros.** Búsqueda en título y descripción sin distinguir mayúsculas y minúsculas. Se puede combinar con filtros de estado, prioridad, proyecto y fecha límite, incluidas las tareas sin proyecto o sin fecha.
- **Proyectos.** Creación, renombrado, eliminación y asignación opcional de tareas. Las tareas se conservan sin proyecto cuando se elimina el proyecto asociado.
- **Calendario.** Vista mensual con días de vencimiento marcados, lista del día seleccionado y acceso al editor. Al crear desde el calendario, el formulario propone la fecha elegida.
- **Recordatorios.** Avisos a una hora local por tarea, con antelaciones de 7, 3, 1 y 0 días. Ajustes incluye un interruptor general y una notificación inmediata de prueba.

## Tecnologías y requisitos

| Componente | Configuración del proyecto |
| --- | --- |
| Android | Mínimo API 24 (Android 7.0), objetivo API 36 y SDK de compilación 37.1 |
| Compilación | Gradle Wrapper 9.4.1, Android Gradle Plugin 9.2.1, Kotlin DSL y JDK 21 para el daemon. Compatibilidad Java 11 para el código del módulo |
| Interfaz | Kotlin y Jetpack Compose, plugin de Compose declarado en 2.2.10, Compose BOM 2026.02.01 y Material 3 |
| Navegación y estado | Navigation Compose 2.9.8, Lifecycle 2.11.0, ViewModel, corrutinas, Flow y StateFlow |
| Persistencia | Room 2.8.4 con KSP 2.3.12 y DataStore Preferences 1.2.1 |
| Compatibilidad y pruebas | Desugaring 2.1.5 para APIs como `java.time`. JUnit 4.13.2 y AndroidX Test con `AndroidJUnitRunner` |

Las versiones se declaran en el [catálogo de Gradle](gradle/libs.versions.toml), el [módulo Android](app/build.gradle.kts) y la [configuración del daemon](gradle/gradle-daemon-jvm.properties). Durante la validación, AGP 9.2.1 avisó de que se había probado hasta SDK 37.0. La compilación de depuración registrada con 37.1 fue correcta.

## Configuración y ejecución

1. Clona el repositorio y abre su raíz en Android Studio.
2. Instala el SDK de Android 37 con el nivel menor 1 desde el SDK Manager y configura JDK 21 para Gradle. Sincroniza usando el wrapper incluido. La primera sincronización puede necesitar conexión para descargar Gradle y las dependencias.
3. Selecciona la configuración `app` y ejecuta **Run** en un emulador o dispositivo Android con API 24 o superior. En Android 13 o posterior, concede el permiso de notificaciones para probar los avisos.

Desde PowerShell, en la raíz del proyecto:

```powershell
.\gradlew.bat assembleDebug
.\gradlew.bat installDebug
```

El primer comando genera `app/build/outputs/apk/debug/app-debug.apk`. El segundo instala el APK en un dispositivo o emulador conectado. En macOS o Linux, usa `./gradlew` y los mismos nombres de tarea.

## Arquitectura

Un único módulo `:app` usa MVVM ligero e inyección manual. `TaskPlannerApplication` proporciona Room, DataStore y los servicios de notificaciones. Los DAO exponen consultas con `Flow`. Los repositorios encapsulan el acceso a datos y los ViewModels exponen el estado a Compose mediante `StateFlow`.

| Paquete bajo `com.example.taskplanner` | Responsabilidad |
| --- | --- |
| `data.local` | Entidades, DAO, conversores, base de datos y migración de Room |
| `data.repository` | Acceso a tareas, proyectos y preferencias de notificaciones |
| `ui` | Pantallas y ViewModels por función, componentes compartidos y tema Material 3 |
| `navigation` | Rutas y conexión de pantallas con Navigation Compose |
| `notifications` | Cálculo, programación y entrega de recordatorios locales |

## Modelo de datos

- `TaskEntity` guarda ID, título, descripción opcional, proyecto opcional, prioridad, fecha límite, estado de finalización y configuración de recordatorios. La prioridad predeterminada es `MEDIUM`.
- `ProjectEntity` guarda ID y nombre. La clave foránea de la tarea está indexada y usa `ON DELETE SET NULL`.
- Room guarda la fecha límite como día de calendario sin hora ni zona horaria. La configuración de avisos guarda la hora en minutos desde medianoche y las antelaciones en una máscara de bits. La migración de v1 a v2 conserva los registros y añade los valores iniciales de recordatorios. La configuración inicial por tarea es avisos desactivados, hora 09:00 y aviso el día del vencimiento. DataStore guarda el interruptor global, inicialmente desactivado. [Esquemas Room](app/schemas/)

## Pruebas y documentación

El registro del 12/12/2026 recoge una compilación correcta, **23 pruebas unitarias** y **13 instrumentadas** superadas, y un recorrido manual en un Pixel 6 emulado con Android 17.

- [Pruebas, resultados y pasos de validación](docs/TESTING.md)
- [Proceso de desarrollo y uso de Codex](docs/DEVELOPMENT.md)
- [Hoja de ruta y registro de validación](TASKS.md)

## Limitaciones conocidas

- El alcance actual se centra en tareas y proyectos locales. La autenticación, la sincronización en la nube y la gestión independiente de sesiones de trabajo quedan fuera de esta versión.
- Los recordatorios usan alarmas inexactas de Android. La entrega puede retrasarse por Doze, ahorro de batería o restricciones del fabricante. Requiere permiso cuando corresponda y que el canal **Recordatorios de tareas** esté habilitado. La app vuelve a instalar los avisos futuros al arrancar y tras el reinicio del dispositivo y su desbloqueo. Después de una detención forzada, vuelve a abrir la app. [Alarmas de Android](https://developer.android.com/develop/background-work/services/alarms) · [Permiso de notificaciones](https://developer.android.com/develop/ui/compose/notifications/notification-permission)

## Capturas de pantalla

Pendientes de incorporar por el desarrollador.
