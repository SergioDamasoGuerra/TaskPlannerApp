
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

