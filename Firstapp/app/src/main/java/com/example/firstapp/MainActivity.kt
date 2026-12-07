package com.example.firstapp

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.NavHostFragment
import androidx.navigation.ui.setupWithNavController
import com.example.firstapp.data.model.ThemeMode
import com.example.firstapp.databinding.ActivityMainBinding
import com.example.firstapp.notifications.NotificationHelper
import com.example.firstapp.ui.fragments.showConfirmDeleteDialog
import com.example.firstapp.ui.viewmodel.MainViewModel
import com.example.firstapp.ui.viewmodel.TaskFlowViewModelFactory
import com.example.firstapp.ui.viewmodel.UiFeedbackEvent
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    private val mainViewModel: MainViewModel by viewModels {
        val app = application as TaskFlowApp
        TaskFlowViewModelFactory(app.container, BuildConfig.VERSION_NAME)
    }

    private var pendingDeepLinkTaskId: Long? = null

    private val bottomBarDestinationIds = setOf(
        R.id.dashboardFragment,
        R.id.allTasksFragment,
        R.id.calendarFragment,
        R.id.statisticsFragment,
        R.id.settingsFragment
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(binding.main) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            val ime = insets.getInsets(WindowInsetsCompat.Type.ime())
            val bottomPadding = if (ime.bottom > 0) ime.bottom else systemBars.bottom
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, bottomPadding)
            insets
        }

        pendingDeepLinkTaskId = intent?.getLongExtra(NotificationHelper.EXTRA_TASK_ID, -1L)
            ?.takeIf { it > 0L }

        val navHostFragment = supportFragmentManager
            .findFragmentById(R.id.nav_host_fragment) as NavHostFragment
        val navController = navHostFragment.navController

        binding.bottomNav.setupWithNavController(navController)
        navController.addOnDestinationChangedListener { _, destination, _ ->
            binding.bottomNav.visibility =
                if (destination.id in bottomBarDestinationIds) View.VISIBLE else View.GONE
        }

        observeAppSettings()
        observeDeleteConfirmation()
        observeFeedbackEvents()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        val taskId = intent.getLongExtra(NotificationHelper.EXTRA_TASK_ID, -1L)
        if (taskId > 0L) {
            val navHostFragment = supportFragmentManager
                .findFragmentById(R.id.nav_host_fragment) as? NavHostFragment
            val navController = navHostFragment?.navController
            if (navController != null) {
                val args = Bundle().apply {
                    putLong("taskId", taskId)
                    putLong("initialDate", -1L)
                }
                navController.navigate(R.id.action_global_addEditTaskFragment, args)
            }
        }
    }

    fun consumeDeepLinkTaskId(): Long? {
        val id = pendingDeepLinkTaskId
        pendingDeepLinkTaskId = null
        return id
    }

    fun selectBottomTab(menuItemId: Int) {
        binding.bottomNav.selectedItemId = menuItemId
    }

    private fun observeAppSettings() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                mainViewModel.appSettings.collect { settings ->
                    val targetMode = when (settings.themeMode) {
                        ThemeMode.SYSTEM -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
                        ThemeMode.LIGHT -> AppCompatDelegate.MODE_NIGHT_NO
                        ThemeMode.DARK -> AppCompatDelegate.MODE_NIGHT_YES
                    }
                    if (AppCompatDelegate.getDefaultNightMode() != targetMode) {
                        AppCompatDelegate.setDefaultNightMode(targetMode)
                    }
                }
            }
        }
    }

    private fun observeDeleteConfirmation() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                mainViewModel.taskPendingDeletion.collect { task ->
                    if (task != null) {
                        showConfirmDeleteDialog(
                            context = this@MainActivity,
                            taskTitle = task.title,
                            onConfirm = { mainViewModel.confirmDeleteTask() },
                            onDismiss = { mainViewModel.dismissDeleteDialog() }
                        )
                    }
                }
            }
        }
    }

    private fun observeFeedbackEvents() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                mainViewModel.feedbackEvents.collect { event ->
                    val snackbar = when (event) {
                        is UiFeedbackEvent.TaskDeleted -> {
                            Snackbar.make(
                                binding.main,
                                "Deleted \"${event.task.title}\"",
                                Snackbar.LENGTH_SHORT
                            ).setAction("Undo") {
                                mainViewModel.undoDeleteTask(event.task)
                            }
                        }
                        is UiFeedbackEvent.Message -> {
                            Snackbar.make(
                                binding.main,
                                event.text,
                                Snackbar.LENGTH_SHORT
                            )
                        }
                    }
                    if (binding.bottomNav.visibility == View.VISIBLE) {
                        snackbar.anchorView = binding.bottomNav
                    }
                    snackbar.show()
                }
            }
        }
    }
}
