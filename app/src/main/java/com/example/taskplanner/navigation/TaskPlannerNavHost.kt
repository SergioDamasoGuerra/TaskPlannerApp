package com.example.taskplanner.navigation

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.taskplanner.R
import com.example.taskplanner.data.repository.NotificationPreferences
import com.example.taskplanner.data.repository.ProjectRepository
import com.example.taskplanner.data.repository.TaskRepository
import com.example.taskplanner.notifications.TaskNotifications
import com.example.taskplanner.ui.calendar.CalendarScreen
import com.example.taskplanner.ui.calendar.CalendarViewModel
import com.example.taskplanner.ui.components.ScreenLink
import com.example.taskplanner.ui.components.ScreenMessage
import com.example.taskplanner.ui.dashboard.DashboardScreen
import com.example.taskplanner.ui.dashboard.DashboardViewModel
import com.example.taskplanner.ui.projects.ProjectListScreen
import com.example.taskplanner.ui.projects.ProjectListViewModel
import com.example.taskplanner.ui.settings.NotificationSettingsScreen
import com.example.taskplanner.ui.settings.NotificationSettingsViewModel
import com.example.taskplanner.ui.tasks.TaskEditorScreen
import com.example.taskplanner.ui.tasks.TaskEditorViewModel
import com.example.taskplanner.ui.tasks.TaskListScreen
import com.example.taskplanner.ui.tasks.TaskListViewModel
import java.time.LocalDate
import kotlinx.coroutines.flow.first

private const val taskEditorRoute = "task-editor"
private const val dueDateArgument = "dueDate"

private enum class Destination(val route: String, @param:StringRes val title: Int) {
    Dashboard("dashboard", R.string.screen_dashboard),
    Tasks("tasks", R.string.screen_tasks),
    TaskEditor("$taskEditorRoute?$dueDateArgument={$dueDateArgument}", R.string.screen_task_editor),
    EditTask("task-editor/{taskId}", R.string.screen_edit_task),
    Projects("projects", R.string.screen_projects),
    Calendar("calendar", R.string.screen_calendar),
    Settings("settings", R.string.screen_settings)
}

private val dashboardLinks = listOf(
    Destination.Tasks,
    Destination.Projects,
    Destination.Calendar,
    Destination.Settings
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskPlannerNavHost(
    taskRepository: TaskRepository,
    projectRepository: ProjectRepository,
    notificationPreferences: NotificationPreferences,
    taskNotifications: TaskNotifications,
    requestedTaskId: Long?,
    onTaskRequestHandled: (Long) -> Unit
) {
    val navController = rememberNavController()
    val openTask: (Long) -> Unit = { id ->
        val entry = navController.currentBackStackEntry
        if (entry?.destination?.route != Destination.EditTask.route || entry.arguments?.getLong("taskId") != id) {
            navController.navigate(Destination.EditTask.route.replace("{taskId}", id.toString()))
        }
    }
    LaunchedEffect(requestedTaskId) {
        if (requestedTaskId != null) {
            navController.currentBackStackEntryFlow.first()
            openTask(requestedTaskId)
            onTaskRequestHandled(requestedTaskId)
        }
    }
    val currentRoute = navController.currentBackStackEntryAsState().value?.destination?.route
    val currentDestination = Destination.entries.firstOrNull { it.route == currentRoute }
        ?: Destination.Dashboard

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(currentDestination.title)) },
                navigationIcon = {
                    if (currentDestination != Destination.Dashboard) {
                        TextButton(onClick = { navController.navigateUp() }) {
                            Text(stringResource(R.string.navigate_up))
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        Surface(modifier = Modifier.fillMaxSize().padding(innerPadding).consumeWindowInsets(innerPadding)) {
            NavHost(
                navController = navController,
                startDestination = Destination.Dashboard.route,
                modifier = Modifier.fillMaxSize()
            ) {
                composable(Destination.Dashboard.route) {
                    val dashboard = viewModel { DashboardViewModel(taskRepository) }
                    val state by dashboard.state.collectAsStateWithLifecycle()
                    DashboardScreen(state = state, onOpenTask = openTask) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            maxItemsInEachRow = 2
                        ) {
                            dashboardLinks.forEach { destination ->
                                ScreenLink(destination.title, modifier = Modifier.weight(1f)) {
                                    navController.navigate(destination.route) { launchSingleTop = true }
                                }
                            }
                        }
                    }
                }
                composable(Destination.Tasks.route) {
                    val taskListViewModel = viewModel { TaskListViewModel(taskRepository, projectRepository) }
                    val content by taskListViewModel.content.collectAsStateWithLifecycle()
                    val actions by taskListViewModel.actions.collectAsStateWithLifecycle()
                    TaskListScreen(
                        content = content,
                        onChangeFilters = taskListViewModel::updateFilters,
                        actions = actions,
                        onCreateTask = {
                            navController.navigate(taskEditorRoute) { launchSingleTop = true }
                        },
                        onEditTask = openTask,
                        onDeleteTask = taskListViewModel::delete,
                        onSetCompleted = taskListViewModel::setCompleted,
                        onDismissError = taskListViewModel::dismissError
                    )
                }
                composable(
                    route = Destination.TaskEditor.route,
                    arguments = listOf(navArgument(dueDateArgument) {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    })
                ) { entry ->
                    val dueDate = entry.arguments?.getString(dueDateArgument)?.let(LocalDate::parse)
                    TaskEditorRoute(taskRepository, projectRepository, initialDueDate = dueDate) {
                        if (navController.currentBackStackEntry == entry) navController.popBackStack()
                    }
                }
                composable(
                    route = Destination.EditTask.route,
                    arguments = listOf(navArgument("taskId") { type = NavType.LongType })
                ) { entry ->
                    val taskId = entry.arguments?.getLong("taskId")
                    if (taskId == null) {
                        ScreenMessage(R.string.task_missing)
                    } else {
                        TaskEditorRoute(taskRepository, projectRepository, taskId) {
                            if (navController.currentBackStackEntry == entry) navController.popBackStack()
                        }
                    }
                }
                composable(Destination.Projects.route) {
                    val projects = viewModel { ProjectListViewModel(projectRepository) }
                    val state by projects.state.collectAsStateWithLifecycle()
                    ProjectListScreen(state, projects)
                }
                composable(Destination.Calendar.route) {
                    val calendar = viewModel { CalendarViewModel(taskRepository) }
                    val state by calendar.state.collectAsStateWithLifecycle()
                    CalendarScreen(
                        state = state,
                        onMoveMonth = calendar::moveMonth,
                        onSelectDate = calendar::selectDate,
                        onOpenTask = openTask,
                        onCreateTask = { date ->
                            navController.navigate("$taskEditorRoute?$dueDateArgument=$date") {
                                launchSingleTop = true
                            }
                        }
                    )
                }
                composable(Destination.Settings.route) {
                    val settings = viewModel { NotificationSettingsViewModel(notificationPreferences) }
                    val state by settings.state.collectAsStateWithLifecycle()
                    NotificationSettingsScreen(state, taskNotifications, settings::setEnabled)
                }
            }
        }
    }
}

@Composable
private fun TaskEditorRoute(
    repository: TaskRepository,
    projectRepository: ProjectRepository,
    taskId: Long? = null,
    initialDueDate: LocalDate? = null,
    onSaved: () -> Unit
) {
    val editor = viewModel { TaskEditorViewModel(repository, projectRepository, taskId, initialDueDate) }
    val state by editor.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.isSaved) {
        if (state.isSaved) onSaved()
    }
    TaskEditorScreen(state, editor::updateDraft, editor::save)
}
