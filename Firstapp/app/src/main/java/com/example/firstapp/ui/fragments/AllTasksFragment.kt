package com.example.firstapp.ui.fragments

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.PopupMenu
import androidx.core.content.ContextCompat
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.firstapp.BuildConfig
import com.example.firstapp.R
import com.example.firstapp.TaskFlowApp
import com.example.firstapp.data.model.TaskCategory
import com.example.firstapp.data.model.TaskPriority
import com.example.firstapp.databinding.FragmentAllTasksBinding
import com.example.firstapp.domain.TaskFilterTab
import com.example.firstapp.domain.TaskSortOption
import com.example.firstapp.ui.adapters.TaskListAdapter
import com.example.firstapp.ui.viewmodel.AllTasksViewModel
import com.example.firstapp.ui.viewmodel.MainViewModel
import com.example.firstapp.ui.viewmodel.TaskFlowViewModelFactory
import com.google.android.material.chip.Chip
import kotlinx.coroutines.launch

class AllTasksFragment : Fragment() {

    private var _binding: FragmentAllTasksBinding? = null
    private val binding get() = _binding!!

    private val viewModelFactory: TaskFlowViewModelFactory by lazy {
        val app = requireActivity().application as TaskFlowApp
        TaskFlowViewModelFactory(app.container, BuildConfig.VERSION_NAME)
    }

    private val mainViewModel: MainViewModel by activityViewModels { viewModelFactory }
    private val viewModel: AllTasksViewModel by viewModels { viewModelFactory }

    private lateinit var taskAdapter: TaskListAdapter
    private val tabChips = mutableMapOf<TaskFilterTab, Chip>()
    private val priorityChips = mutableMapOf<TaskPriority, Chip>()
    private val categoryChips = mutableMapOf<TaskCategory, Chip>()
    private var resetChip: Chip? = null
    private var updatingChips = false

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAllTasksBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        taskAdapter = TaskListAdapter(
            onToggleComplete = mainViewModel::toggleTaskCompletion,
            onTaskClick = { task -> navigateToTaskEditor(taskId = task.id) },
            onDeleteClick = mainViewModel::requestDeleteTask
        )

        binding.rvAllTasks.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = taskAdapter
        }

        setupTabChips()
        setupFilterChips()

        binding.etSearch.doAfterTextChanged { text ->
            viewModel.updateSearchQuery(text?.toString().orEmpty())
        }
        binding.btnSort.setOnClickListener { showSortMenu(it) }
        binding.fabAddTask.setOnClickListener { navigateToTaskEditor() }

        observeState()
    }

    private fun createStyledChip(label: String, iconRes: Int? = null): Chip {
        return Chip(
            requireContext(),
            null,
            com.google.android.material.R.attr.chipStyle
        ).apply {
            id = View.generateViewId()
            text = label
            isCheckable = true
            isCheckedIconVisible = false
            shapeAppearanceModel = shapeAppearanceModel.withCornerSize(10f * resources.displayMetrics.density)
            chipStrokeWidth = 1.2f * resources.displayMetrics.density
            chipStrokeColor = ContextCompat.getColorStateList(context, R.color.selector_chip_stroke)
            chipBackgroundColor = ContextCompat.getColorStateList(context, R.color.selector_chip_bg)
            setTextColor(ContextCompat.getColorStateList(context, R.color.selector_chip_text))
            if (iconRes != null) {
                setChipIconResource(iconRes)
                isChipIconVisible = true
                chipIconTint = ContextCompat.getColorStateList(context, R.color.selector_chip_text)
            }
        }
    }

    private fun setupTabChips() {
        binding.chipGroupTabs.removeAllViews()
        tabChips.clear()
        TaskFilterTab.entries.forEach { tab ->
            val chip = createStyledChip(tab.label)
            chip.setOnClickListener {
                if (!updatingChips) {
                    viewModel.selectTab(tab)
                }
            }
            tabChips[tab] = chip
            binding.chipGroupTabs.addView(chip)
        }
    }

    private fun setupFilterChips() {
        binding.chipGroupFilters.removeAllViews()
        priorityChips.clear()
        categoryChips.clear()

        TaskPriority.entries.forEach { priority ->
            val chip = createStyledChip(priority.label)
            chip.setOnClickListener {
                if (!updatingChips) {
                    viewModel.togglePriority(priority)
                }
            }
            priorityChips[priority] = chip
            binding.chipGroupFilters.addView(chip)
        }

        TaskCategory.entries.forEach { category ->
            val chip = createStyledChip(category.label, category.iconRes())
            chip.setOnClickListener {
                if (!updatingChips) {
                    viewModel.toggleCategory(category)
                }
            }
            categoryChips[category] = chip
            binding.chipGroupFilters.addView(chip)
        }

        val reset = createStyledChip("Reset").apply {
            isCheckable = false
            visibility = View.GONE
            setOnClickListener {
                binding.etSearch.setText("")
                viewModel.clearFilters()
            }
        }
        resetChip = reset
        binding.chipGroupFilters.addView(reset)
    }

    private fun showSortMenu(anchor: View) {
        val currentSort = viewModel.uiState.value.criteria.sortOption
        val popup = PopupMenu(requireContext(), anchor)
        TaskSortOption.entries.forEachIndexed { index, option ->
            val label = if (option == currentSort) "✓ ${option.label}" else option.label
            popup.menu.add(0, index, index, label)
        }
        popup.setOnMenuItemClickListener { item ->
            val selected = TaskSortOption.entries.getOrNull(item.itemId)
            if (selected != null) {
                viewModel.selectSortOption(selected)
            }
            true
        }
        popup.show()
    }

    private fun observeState() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state ->
                    binding.progressLoading.visibility =
                        if (state.isLoading) View.VISIBLE else View.GONE
                    if (state.isLoading) return@collect

                    val criteria = state.criteria
                    binding.tvTaskCounts.text =
                        "${state.tasks.size} shown • ${state.totalStoredTasks} total"

                    updatingChips = true
                    try {
                        tabChips.forEach { (tab, chip) ->
                            chip.isChecked = criteria.tab == tab
                        }
                        priorityChips.forEach { (priority, chip) ->
                            chip.isChecked = criteria.priority == priority
                        }
                        categoryChips.forEach { (category, chip) ->
                            chip.isChecked = criteria.category == category
                        }
                    } finally {
                        updatingChips = false
                    }

                    val hasActiveFilters = criteria.searchQuery.isNotBlank() ||
                        criteria.category != null ||
                        criteria.priority != null
                    resetChip?.visibility = if (hasActiveFilters) View.VISIBLE else View.GONE

                    taskAdapter.submitList(state.tasks)

                    if (state.tasks.isEmpty()) {
                        binding.rvAllTasks.visibility = View.GONE
                        binding.cardEmptyTasks.visibility = View.VISIBLE
                        binding.tvEmptyTitle.text = if (hasActiveFilters) {
                            "No matching tasks"
                        } else {
                            "Nothing in ${criteria.tab.label}"
                        }
                        binding.tvEmptySubtitle.text = if (hasActiveFilters) {
                            "Try clearing your search or filter chips to see more tasks."
                        } else {
                            "Add a new task to organize your schedule."
                        }
                        binding.tvEmptyAction.text = if (hasActiveFilters) "Reset Filters" else "Add Task"
                        binding.btnEmptyAction.setOnClickListener {
                            if (hasActiveFilters) {
                                binding.etSearch.setText("")
                                viewModel.clearFilters()
                            } else {
                                navigateToTaskEditor()
                            }
                        }
                    } else {
                        binding.rvAllTasks.visibility = View.VISIBLE
                        binding.cardEmptyTasks.visibility = View.GONE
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
