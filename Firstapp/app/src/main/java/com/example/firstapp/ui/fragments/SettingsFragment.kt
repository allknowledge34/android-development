package com.example.firstapp.ui.fragments

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.firstapp.BuildConfig
import com.example.firstapp.R
import com.example.firstapp.TaskFlowApp
import com.example.firstapp.data.model.StartOfWeek
import com.example.firstapp.data.model.ThemeMode
import com.example.firstapp.databinding.FragmentSettingsBinding
import com.example.firstapp.notifications.NotificationHelper
import com.example.firstapp.ui.viewmodel.SettingsViewModel
import com.example.firstapp.ui.viewmodel.TaskFlowViewModelFactory
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.launch

class SettingsFragment : Fragment() {

    private var _binding: FragmentSettingsBinding? = null
    private val binding get() = _binding!!

    private val viewModel: SettingsViewModel by viewModels {
        val app = requireActivity().application as TaskFlowApp
        TaskFlowViewModelFactory(app.container, BuildConfig.VERSION_NAME)
    }

    private var updatingUi = false

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        updatePermissionBanner(granted)
        if (granted) {
            viewModel.setNotificationsEnabled(true)
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentSettingsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.chipGroupTheme.setOnCheckedStateChangeListener { _, checkedIds ->
            if (updatingUi) return@setOnCheckedStateChangeListener
            when (checkedIds.firstOrNull()) {
                R.id.chip_theme_system -> viewModel.setThemeMode(ThemeMode.SYSTEM)
                R.id.chip_theme_light -> viewModel.setThemeMode(ThemeMode.LIGHT)
                R.id.chip_theme_dark -> viewModel.setThemeMode(ThemeMode.DARK)
            }
        }

        binding.switchNotifications.setOnCheckedChangeListener { _, isChecked ->
            if (updatingUi) return@setOnCheckedChangeListener
            if (isChecked && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                !NotificationHelper.hasNotificationPermission(requireContext())
            ) {
                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                viewModel.setNotificationsEnabled(isChecked)
            }
        }

        binding.btnAllowNotifications.setOnClickListener {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", requireContext().packageName, null)
            }
            startActivity(intent)
        }

        binding.chipGroupStartWeek.setOnCheckedStateChangeListener { _, checkedIds ->
            if (updatingUi) return@setOnCheckedStateChangeListener
            when (checkedIds.firstOrNull()) {
                R.id.chip_week_monday -> viewModel.setStartOfWeek(StartOfWeek.MONDAY)
                R.id.chip_week_sunday -> viewModel.setStartOfWeek(StartOfWeek.SUNDAY)
            }
        }

        binding.rowAbout.setOnClickListener {
            val version = viewModel.uiState.value.appVersion
            MaterialAlertDialogBuilder(requireContext())
                .setTitle("TaskFlow v$version")
                .setMessage(
                    "Plan Smart. Stay Productive.\n\nTaskFlow is a focused productivity and task management app featuring daily progress tracking, calendar scheduling, productivity charts, smart filters, and reliable local reminders."
                )
                .setPositiveButton("Close", null)
                .show()
        }

        binding.rowPrivacy.setOnClickListener {
            MaterialAlertDialogBuilder(requireContext())
                .setTitle("Privacy Policy")
                .setMessage(
                    "Your privacy comes first.\n\n• All tasks, schedules, and preferences are stored locally on your device using Android Room and DataStore.\n• TaskFlow does not collect, sell, or transmit your personal data to external servers.\n• Notification permissions are used solely to deliver task reminders you explicitly enable."
                )
                .setPositiveButton("Understood", null)
                .show()
        }

        observeState()
    }

    override fun onResume() {
        super.onResume()
        updatePermissionBanner(NotificationHelper.hasNotificationPermission(requireContext()))
    }

    private fun updatePermissionBanner(hasPermission: Boolean) {
        val showBanner = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasPermission
        binding.bannerPermissionOff.visibility = if (showBanner) View.VISIBLE else View.GONE
    }

    private fun observeState() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state ->
                    updatingUi = true
                    try {
                        val themeChipId = when (state.settings.themeMode) {
                            ThemeMode.SYSTEM -> R.id.chip_theme_system
                            ThemeMode.LIGHT -> R.id.chip_theme_light
                            ThemeMode.DARK -> R.id.chip_theme_dark
                        }
                        if (binding.chipGroupTheme.checkedChipId != themeChipId) {
                            binding.chipGroupTheme.check(themeChipId)
                        }

                        if (binding.switchNotifications.isChecked != state.settings.notificationsEnabled) {
                            binding.switchNotifications.isChecked = state.settings.notificationsEnabled
                        }

                        val weekChipId = when (state.settings.startOfWeek) {
                            StartOfWeek.MONDAY -> R.id.chip_week_monday
                            StartOfWeek.SUNDAY -> R.id.chip_week_sunday
                        }
                        if (binding.chipGroupStartWeek.checkedChipId != weekChipId) {
                            binding.chipGroupStartWeek.check(weekChipId)
                        }

                        binding.tvAppVersion.text = "v${state.appVersion}"
                    } finally {
                        updatingUi = false
                    }
                }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
