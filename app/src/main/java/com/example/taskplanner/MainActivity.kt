package com.example.taskplanner

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.taskplanner.navigation.TaskPlannerNavHost
import com.example.taskplanner.ui.theme.TaskPlannerTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val dependencies = application as TaskPlannerApplication
        setContent {
            TaskPlannerTheme {
                TaskPlannerNavHost(dependencies.taskRepository, dependencies.projectRepository)
            }
        }
    }
}
