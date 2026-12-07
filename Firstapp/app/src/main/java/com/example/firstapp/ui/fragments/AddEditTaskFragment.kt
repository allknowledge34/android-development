package com.example.firstapp.ui.fragments

import android.Manifest
import android.os.Build
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import com.example.firstapp.BuildConfig
import com.example.firstapp.R
import com.example.firstapp.TaskFlowApp
import com.example.firstapp.data.model.TaskCategory
import com.example.firstapp.data.model.TaskPriority
import com.example.firstapp.databinding.FragmentAddEditTaskBinding
import com.example.firstapp.domain.DateTimeUtils
import com.example.firstapp.notifications.NotificationHelper
import com.example.firstapp.ui.viewmodel.AddEditEvent
import com.example.firstapp.ui.viewmodel.AddEditTaskViewModel
import com.example.firstapp.ui.viewmodel.MainViewModel
import com.example.firstapp.ui.viewmodel.TaskFlowViewModelFactory
import com.google.android.material.chip.Chip
import com.google.android.material.datepicker.MaterialDatePicker
import com.google.android.material.timepicker.MaterialTimePicker
import com.google.android.material.timepicker.TimeFormat
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset

class AddEditTaskFragment : Fragment() {

    private var _binding: FragmentAddEditTaskBinding? = null
    private val binding get() = _binding!!

    private val viewModelFactory: TaskFlowViewModelFactory by lazy {
        val app = requireActivity().application as TaskFlowApp
        TaskFlowViewModelFactory(app.container, BuildConfig.VERSION_NAME)
    }

    private val mainViewModel: MainViewModel by activityViewModels { viewModelFactory }
    private val viewModel: AddEditTaskViewModel by viewModels { viewModelFactory }

    private var updatingUi = false
    private val categoryChipIds = mutableMapOf<TaskCategory, Int>()

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            binding.tvPermissionNote.visibility = View.GONE
            viewModel.toggleReminder(true)
        } else {
            binding.tvPermissionNote.visibility = View.VISIBLE
            viewModel.toggleReminder(false)
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAddEditTaskBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val taskId = arguments?.getLong("taskId", -1L) ?: -1L
        val initialDate = arguments?.getLong("initialDate", -1L) ?: -1L
        viewModel.initialize(taskId, initialDate)

        setupToolbar()
        setupCategoryChips()
        setupInputs()
        observeState()
        observeEvents()
    }

    private fun setupToolbar() {
        binding.toolbar.setNavigationOnClickListener {
            findNavController().popBackStack()
        }
        binding.toolbar.inflateMenu(R.menu.menu_add_edit_task)
        binding.toolbar.setOnMenuItemClickListener { item ->
            if (item.itemId == R.id.action_delete_task) {
                val title = viewModel.uiState.value.title.ifBlank { "this task" }
                showConfirmDeleteDialog(
                    context = requireContext(),
                    taskTitle = title,
                    onConfirm = { viewModel.deleteCurrentTask() }
                )
                true
            } else {
                false
            }
        }
    }

    private fun setupCategoryChips() {
        binding.chipGroupCategory.removeAllViews()
        categoryChipIds.clear()
        TaskCategory.entries.forEach { category ->
            val chip = Chip(
                requireContext(),
                null,
                com.google.android.material.R.attr.chipStyle
            ).apply {
                id = View.generateViewId()
                text = category.label
                isCheckable = true
                isCheckedIconVisible = false
                shapeAppearanceModel = shapeAppearanceModel.withCornerSize(10f * resources.displayMetrics.density)
                chipStrokeWidth = 1.2f * resources.displayMetrics.density
                chipStrokeColor = ContextCompat.getColorStateList(context, R.color.selector_chip_stroke)
                chipBackgroundColor = ContextCompat.getColorStateList(context, R.color.selector_chip_bg)
                setTextColor(ContextCompat.getColorStateList(context, R.color.selector_chip_text))
                setChipIconResource(category.iconRes())
                isChipIconVisible = true
                chipIconTint = ContextCompat.getColorStateList(context, R.color.selector_chip_text)
            }
            categoryChipIds[category] = chip.id
            binding.chipGroupCategory.addView(chip)
        }

        binding.chipGroupCategory.setOnCheckedStateChangeListener { _, checkedIds ->
            if (updatingUi) return@setOnCheckedStateChangeListener
            val checkedId = checkedIds.firstOrNull() ?: return@setOnCheckedStateChangeListener
            val selected = categoryChipIds.entries.firstOrNull { it.value == checkedId }?.key
            if (selected != null) {
                viewModel.selectCategory(selected)
            }
        }
    }

    private fun setupInputs() {
        binding.etTitle.doAfterTextChanged { text ->
            if (!updatingUi) {
                viewModel.updateTitle(text?.toString().orEmpty())
            }
        }
        binding.etDescription.doAfterTextChanged { text ->
            if (!updatingUi) {
                viewModel.updateDescription(text?.toString().orEmpty())
            }
        }

        binding.chipGroupPriority.setOnCheckedStateChangeListener { _, checkedIds ->
            if (updatingUi) return@setOnCheckedStateChangeListener
            when (checkedIds.firstOrNull()) {
                R.id.chip_priority_low -> viewModel.selectPriority(TaskPriority.LOW)
                R.id.chip_priority_medium -> viewModel.selectPriority(TaskPriority.MEDIUM)
                R.id.chip_priority_high -> viewModel.selectPriority(TaskPriority.HIGH)
            }
        }

        binding.btnPickDate.setOnClickListener { showDatePicker() }
        binding.btnClearDate.setOnClickListener { viewModel.updateDueDate(null) }
        binding.chipToday.setOnClickListener { viewModel.updateDueDate(LocalDate.now()) }
        binding.chipTomorrow.setOnClickListener { viewModel.updateDueDate(LocalDate.now().plusDays(1)) }

        binding.btnPickTime.setOnClickListener { showTimePicker() }
        binding.btnClearTime.setOnClickListener { viewModel.updateDueTime(null) }

        binding.switchReminder.setOnCheckedChangeListener { _, isChecked ->
            if (updatingUi) return@setOnCheckedChangeListener
            if (isChecked && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                !NotificationHelper.hasNotificationPermission(requireContext())
            ) {
                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                binding.tvPermissionNote.visibility = View.GONE
                viewModel.toggleReminder(isChecked)
            }
        }

        binding.switchCompleted.setOnCheckedChangeListener { _, isChecked ->
            if (!updatingUi) {
                viewModel.toggleCompleted(isChecked)
            }
        }

        binding.btnSaveTask.setOnClickListener {
            viewModel.saveTask()
        }
    }

    private fun observeState() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state ->
                    updatingUi = true
                    try {
                        binding.progressLoading.visibility =
                            if (state.isLoading) View.VISIBLE else View.GONE
                        binding.scrollForm.visibility =
                            if (state.isLoading) View.GONE else View.VISIBLE

                        binding.toolbar.title = if (state.isEditing) "Edit Task" else "Create Task"
                        binding.toolbar.menu.findItem(R.id.action_delete_task)?.isVisible = state.isEditing

                        if (state.formError != null) {
                            binding.tvFormError.visibility = View.VISIBLE
                            binding.tvFormError.text = state.formError
                        } else {
                            binding.tvFormError.visibility = View.GONE
                        }

                        if (binding.etTitle.text?.toString() != state.title) {
                            binding.etTitle.setText(state.title)
                            binding.etTitle.setSelection(state.title.length)
                        }
                        binding.tilTitle.error = state.titleError

                        if (binding.etDescription.text?.toString() != state.description) {
                            binding.etDescription.setText(state.description)
                            binding.etDescription.setSelection(state.description.length)
                        }

                        val priorityChipId = when (state.priority) {
                            TaskPriority.LOW -> R.id.chip_priority_low
                            TaskPriority.MEDIUM -> R.id.chip_priority_medium
                            TaskPriority.HIGH -> R.id.chip_priority_high
                        }
                        if (binding.chipGroupPriority.checkedChipId != priorityChipId) {
                            binding.chipGroupPriority.check(priorityChipId)
                        }

                        val catChipId = categoryChipIds[state.category]
                        if (catChipId != null && binding.chipGroupCategory.checkedChipId != catChipId) {
                            binding.chipGroupCategory.check(catChipId)
                        }

                        val today = LocalDate.now()
                        binding.btnPickDate.text = state.dueDate?.let {
                            DateTimeUtils.formatFullDueDate(it)
                        } ?: "Pick Date"
                        binding.btnClearDate.visibility =
                            if (state.dueDate != null) View.VISIBLE else View.GONE
                        binding.chipToday.isChecked = state.dueDate == today
                        binding.chipTomorrow.isChecked = state.dueDate == today.plusDays(1)

                        binding.btnPickTime.text = state.dueTime?.let {
                            DateTimeUtils.formatTime(it)
                        } ?: "Pick Time"
                        binding.btnClearTime.visibility =
                            if (state.dueTime != null) View.VISIBLE else View.GONE

                        if (binding.switchReminder.isChecked != state.isReminderEnabled) {
                            binding.switchReminder.isChecked = state.isReminderEnabled
                        }
                        if (state.reminderError != null) {
                            binding.tvReminderError.visibility = View.VISIBLE
                            binding.tvReminderError.text = state.reminderError
                        } else {
                            binding.tvReminderError.visibility = View.GONE
                        }

                        if (binding.switchCompleted.isChecked != state.isCompleted) {
                            binding.switchCompleted.isChecked = state.isCompleted
                        }
                        binding.tvCompletionSubtitle.text =
                            if (state.isCompleted) "Marked as completed" else "Currently pending"

                        binding.btnSaveTask.isEnabled = !state.isSaving
                        binding.tvSaveLabel.text = when {
                            state.isSaving -> "Saving..."
                            state.isEditing -> "Update Task"
                            else -> "Save Task"
                        }
                    } finally {
                        updatingUi = false
                    }
                }
            }
        }
    }

    private fun observeEvents() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.events.collect { event ->
                    when (event) {
                        is AddEditEvent.Saved -> {
                            mainViewModel.emitMessage(
                                if (event.isNew) "Created \"${event.title}\"" else "Updated \"${event.title}\""
                            )
                            findNavController().popBackStack()
                        }
                        is AddEditEvent.Deleted -> {
                            mainViewModel.notifyExternalDelete(event.task)
                            findNavController().popBackStack()
                        }
                    }
                }
            }
        }
    }

    private fun showDatePicker() {
        val current = viewModel.uiState.value.dueDate ?: LocalDate.now()
        val initialMillis = current.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        val picker = MaterialDatePicker.Builder.datePicker()
            .setTitleText("Select Due Date")
            .setSelection(initialMillis)
            .build()

        picker.addOnPositiveButtonClickListener { millis ->
            val picked = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
            viewModel.updateDueDate(picked)
        }
        picker.show(parentFragmentManager, "task_date_picker")
    }

    private fun showTimePicker() {
        val initial = viewModel.uiState.value.dueTime ?: LocalTime.of(9, 0)
        val picker = MaterialTimePicker.Builder()
            .setTimeFormat(TimeFormat.CLOCK_12H)
            .setHour(initial.hour)
            .setMinute(initial.minute)
            .setTitleText("Select Due Time")
            .build()

        picker.addOnPositiveButtonClickListener {
            viewModel.updateDueTime(LocalTime.of(picker.hour, picker.minute))
        }
        picker.show(parentFragmentManager, "task_time_picker")
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
