
# TaskManager

## Objetivo

Aplicación móvil para organizar tareas, proyectos
y sesiones de trabajo.

## Requisitos funcionales

- Crear, editar y eliminar tareas.
- Marcar tareas como completadas.
- Organizar tareas por proyectos.
- Asignar prioridades y fechas límite.
- Consultar tareas pendientes y completadas.
- Visualizar las tareas en un calendario.
- Almacenar los datos de forma persistente.

## Pantallas

- Inicio / Dashboard.
- Lista de tareas.
- Creación y edición de tareas.
- Proyectos.
- Calendario.
- Ajustes.

## Requisitos no funcionales

- Funcionamiento sin conexión a Internet.
- Interfaz sencilla e intuitiva.
- Persistencia local.
- Diseño consistente entre pantallas.

## Fuera del alcance inicial

- Autenticación.
- Sincronización en la nube.


## Arquitectura

- Aplicación Android nativa con Kotlin y Jetpack Compose.
- Arquitectura MVVM ligera.
- Persistencia local mediante Room.
- DAO con consultas reactivas utilizando Flow.
- Repositorios para abstraer el acceso a datos.
- ViewModels con StateFlow.
- Inyección manual de dependencias.
- Un único módulo Android.

## Modelo de datos

### Task
- id: identificador único.
- title: título obligatorio.
- description: descripción opcional.
- projectId: proyecto asociado (opcional).
- priority: LOW, MEDIUM, HIGH (MEDIUM por defecto).
- dueDate: fecha límite opcional, sin hora.
- isCompleted: estado de finalización.

### Project
- id: identificador único.
- name: nombre obligatorio.

### Relaciones y restricciones

- Una tarea puede pertenecer a un proyecto o no tener ninguno.
- Un proyecto puede contener múltiples tareas.
- Al eliminar un proyecto, sus tareas se conservan sin proyecto.
- La fecha límite representa un día de calendario,
  independientemente de la zona horaria.
- El estado pendiente se deriva de isCompleted.

## Persistencia

- Room como base de datos local.
- Clave foránea Task.projectId -> Project.id con ON DELETE SET NULL.
- Índice sobre Task.projectId.
- TaskPriority persistido mediante valores estables.
- Consultas observables con Flow.
- Consultas por proyecto, estado y rango de fechas.

## Recordatorios locales

Cada tarea con fecha límite puede tener avisos para 7, 3, 1 y 0 días antes del
vencimiento, todos a la misma hora local. Los valores iniciales son
recordatorios desactivados, hora 09:00 y aviso el día del vencimiento. Si quitas
la fecha límite se conserva la configuración y se cancelan los avisos. Ajustes
permite activar los recordatorios globalmente sin cambiar los datos de las tareas.
El botón de prueba puede usarse con el interruptor global apagado.

Room conserva los ajustes de cada tarea mediante la migración de la versión 1 a
la 2. DataStore conserva el interruptor global, inicialmente desactivado.
`ReminderScheduler` observa los cambios de tareas y de la preferencia global y
reconcilia las alarmas con un registro persistente identificado por tarea y
antelación. Antes de publicar el aviso, el receptor vuelve a comprobar la tarea,
la configuración y la hora prevista. El inicio de la app, el reinicio del
dispositivo, la actualización de la app y los cambios manuales de hora o zona
horaria permiten reinstalar las alarmas que siguen siendo futuras.

Se usa `AlarmManager.setAndAllowWhileIdle(RTC_WAKEUP)` porque el usuario elige un
momento del calendario y el aviso debe poder dispararse con la app cerrada.
Android puede agrupar o retrasar estas alarmas inexactas, especialmente con
Doze, ahorro de batería o restricciones del fabricante. En Android 12 o superior,
la entrega suele producirse dentro de la hora siguiente cuando el sistema no
aplica restricciones de batería. La app no solicita acceso especial a alarmas
exactas. Si Android fuerza la detención de la app, vuelve a abrirla para recuperar
los avisos futuros. Tras reiniciar, los avisos se recuperan después de desbloquear
el dispositivo. La entrega requiere que el sistema permita las notificaciones y
que el canal **Recordatorios de tareas** esté habilitado.
[Alarmas de Android](https://developer.android.com/develop/background-work/services/alarms) ·
[Permiso de notificaciones](https://developer.android.com/develop/ui/compose/notifications/notification-permission)

Las fechas límite siguen siendo días del calendario. La zona horaria del
dispositivo solo se aplica al obtener el instante del aviso. En un salto de
horario de verano, una hora inexistente se desplaza por la duración del salto.
Si la hora se repite, se usa su primera ocurrencia.

### Demostración

1. En **Inicio → Ajustes**, pulsa **Enviar notificación de prueba**. Concede el
   permiso si se solicita y abre el panel del sistema para ver el aviso de prueba.
2. Para demostrar la programación real, activa **Notificaciones de tareas**.
   Crea una tarea pendiente con fecha límite de hoy, habilita sus recordatorios,
   selecciona solo **El día del vencimiento** y elige una hora futura próxima
   según el reloj del dispositivo. Guarda y sal de la app con el botón Inicio.
3. Deja margen para el retraso de Android. Cuando aparezca el aviso con el título
   de la tarea, tócalo para abrir el editor. En un emulador, puedes comprobar
   antes de la entrega que el sistema registró una alarma con
   `adb shell dumpsys alarm`, buscando `com.example.taskplanner.DELIVER_REMINDER`.
4. Usa otra tarea para comprobar la cancelación. Antes de la hora programada,
   complétala o desactiva el interruptor global. Al reactivarlo se recuperan las
   tareas pendientes cuyos avisos siguen siendo futuros.
