package com.example.taskplanner.navigation

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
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
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.taskplanner.R
import com.example.taskplanner.data.repository.TaskRepository
import com.example.taskplanner.ui.components.ScreenLink
import com.example.taskplanner.ui.components.ScreenMessage
import com.example.taskplanner.ui.tasks.CreateTaskScreen
import com.example.taskplanner.ui.tasks.CreateTaskViewModel
import com.example.taskplanner.ui.tasks.TaskListScreen
import com.example.taskplanner.ui.tasks.TaskListViewModel

private enum class Destination(val route: String, @param:StringRes val title: Int) {
    Dashboard("dashboard", R.string.screen_dashboard),
    Tasks("tasks", R.string.screen_tasks),
    TaskEditor("task-editor", R.string.screen_task_editor),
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
fun TaskPlannerNavHost(taskRepository: TaskRepository) {
    val navController = rememberNavController()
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
        Surface(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            NavHost(
                navController = navController,
                startDestination = Destination.Dashboard.route,
                modifier = Modifier.fillMaxSize()
            ) {
                composable(Destination.Dashboard.route) {
                    Column(modifier = Modifier.padding(vertical = 8.dp)) {
                        dashboardLinks.forEach { destination ->
                            ScreenLink(destination.title) {
                                navController.navigate(destination.route) { launchSingleTop = true }
                            }
                        }
                    }
                }
                composable(Destination.Tasks.route) {
                    val taskListViewModel = viewModel { TaskListViewModel(taskRepository) }
                    val tasks by taskListViewModel.tasks.collectAsStateWithLifecycle()
                    TaskListScreen(tasks = tasks, onCreateTask = {
                        navController.navigate(Destination.TaskEditor.route) { launchSingleTop = true }
                    })
                }
                composable(Destination.TaskEditor.route) { entry ->
                    val createTaskViewModel = viewModel { CreateTaskViewModel(taskRepository) }
                    val state by createTaskViewModel.state.collectAsStateWithLifecycle()
                    LaunchedEffect(state.isSaved) {
                        if (state.isSaved && navController.currentBackStackEntry == entry) {
                            navController.popBackStack()
                        }
                    }
                    CreateTaskScreen(
                        state = state,
                        onDraftChange = createTaskViewModel::updateDraft,
                        onSave = createTaskViewModel::save
                    )
                }
                composable(Destination.Projects.route) { ScreenMessage(R.string.projects_placeholder) }
                composable(Destination.Calendar.route) { ScreenMessage(R.string.calendar_placeholder) }
                composable(Destination.Settings.route) { ScreenMessage(R.string.settings_placeholder) }
            }
        }
    }
}
