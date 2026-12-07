package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.ToDoTrakarDatabase
import com.example.data.ToDoTrakarRepository
import com.example.focus.HabitFocusTimerService
import com.example.notifications.AppLimitAlertNotifier
import com.example.notifications.FlashBankEventScheduler
import com.example.notifications.HabitReminderScheduler
import com.example.ui.ToDoTrakarApp
import com.example.ui.ToDoTrakarViewModel
import com.example.ui.theme.ToDoTrakarTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        HabitReminderScheduler.ensureNotificationChannel(applicationContext)
        HabitFocusTimerService.ensureNotificationChannels(applicationContext)
        FlashBankEventScheduler.ensureNotificationChannel(applicationContext)
        AppLimitAlertNotifier.ensureNotificationChannel(applicationContext)

        val database = ToDoTrakarDatabase.getInstance(applicationContext)
        val repository = ToDoTrakarRepository(
            database = database,
            habitDao = database.habitDao(),
            screenTimeDao = database.screenTimeDao(),
            healthProfileDao = database.healthProfileDao(),
            flashBankDao = database.flashBankDao()
        )

        setContent {
            ToDoTrakarTheme {
                val viewModel: ToDoTrakarViewModel = viewModel(
                    factory = ToDoTrakarViewModel.factory(repository, applicationContext)
                )
                ToDoTrakarApp(viewModel = viewModel)
            }
        }
    }
}
