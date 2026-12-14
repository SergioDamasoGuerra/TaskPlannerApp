# Pruebas y validación

## Cobertura automatizada

Las pruebas unitarias se ejecutan en la JVM con JUnit desde [app/src/test](../app/src/test). Cubren la validación y normalización del título, los filtros combinados, los límites del resumen de vencimientos, la agrupación del calendario y el cálculo de recordatorios. Los casos de fechas incluyen el séptimo día, años bisiestos y cambios de zona y horario de verano.

Las pruebas instrumentadas se ejecutan en Android con `AndroidJUnitRunner` desde [app/src/androidTest](../app/src/androidTest). Los casos principales son:

| Área | Escenarios cubiertos |
| --- | --- |
| Tareas y ViewModels | Creación sin duplicados al repetir el guardado, cambios reactivos, edición, finalización, eliminación y reapertura de Room |
| Proyectos y Room | Validación de nombre, renombrado, reasignación, filtros, eliminación con tareas conservadas y rechazo de una referencia inválida sin escritura parcial |
| Calendario | Alta con fecha bisiesta preseleccionada y actualización reactiva del mes |
| Recordatorios | Migración v1 a v2 con conservación de datos, edición y reapertura de configuración, preferencia global en DataStore e identidades independientes de las alarmas nativas |

Los totales registrados incluyen la prueba unitaria de ejemplo y la prueba instrumentada de contexto de la plantilla Android.

## Ejecutar las pruebas

Desde PowerShell, en la raíz del repositorio:

```powershell
.\gradlew.bat assembleDebug
.\gradlew.bat testDebugUnitTest --rerun
.\gradlew.bat connectedDebugAndroidTest
```

Para el último comando, arranca un emulador o conecta un dispositivo con depuración USB y comprueba su disponibilidad con `adb devices`. Sustituye `.\gradlew.bat` por `./gradlew` en macOS o Linux. Los informes HTML se generan en `app/build/reports/tests/testDebugUnitTest/` y `app/build/reports/androidTests/connected/debug/`. El directorio de compilación es local.

## Resultados registrados

Según [TASKS.md](../TASKS.md), el **12/12/2026** se obtuvieron estos resultados:

| Validación | Resultado |
| --- | --- |
| Compilación de depuración | Correcta |
| Suite unitaria | 23 de 23 superadas |
| Suite instrumentada | 13 de 13 superadas en el emulador Pixel 6 con Android 17 |
| Recorrido manual | Correcto para tareas y proyectos, Inicio y Calendario, búsqueda y filtros, notificaciones, persistencia, estados vacíos y navegación |

En la ejecución instrumentada inicial se detuvo el proceso de pruebas antes de completar la suite. La repetición completa pasó. Durante las mejoras de interfaz también quedó registrada una interrupción de la ejecución instrumentada, seguida de una repetición satisfactoria. El registro de validación manual declara que no se encontraron incidencias en el recorrido. Estos resultados corresponden a las ejecuciones registradas en el proyecto.

## Alcance y comprobaciones manuales

La suite cubre lógica y persistencia, además de casos de integración con Android. La legibilidad, TalkBack, escalas de texto, modos de teclado y comportamiento bajo restricciones del fabricante requieren comprobación en el dispositivo de interés. La revisión de interfaz documentó Gboard en modo flotante. El registro no desglosa pruebas con teclado acoplado, reinicios completos del dispositivo ni una matriz de versiones Android.

Para repetir la comprobación de recordatorios:

1. En **Inicio → Ajustes**, pulsa **Enviar notificación de prueba**. Concede el permiso si Android lo solicita y busca el aviso en el panel del sistema.
2. Activa las notificaciones globales. Crea una tarea pendiente con fecha de hoy, activa sus recordatorios, selecciona **El día del vencimiento** y elige una hora futura. Guarda y sal con el botón Inicio.
3. Puedes buscar `com.example.taskplanner.DELIVER_REMINDER` en `adb shell dumpsys alarm` para comprobar el registro de la alarma. Espera al aviso y tócalo para verificar que abre el editor de esa tarea. El sistema puede diferir la entrega.
4. Para comprobar la cancelación, completa otra tarea antes de la hora del aviso o desactiva el interruptor global. Si vuelves a activarlo, comprueba que vuelven a programarse los avisos futuros de las tareas pendientes.

El aviso de prueba comprueba el canal y el permiso. El segundo recorrido comprueba el flujo de programación real.
