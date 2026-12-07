package com.example.firstapp.ui.fragments

import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.firstapp.BuildConfig
import com.example.firstapp.R
import com.example.firstapp.TaskFlowApp
import com.example.firstapp.data.model.StartOfWeek
import com.example.firstapp.databinding.FragmentCalendarBinding
import com.example.firstapp.domain.DateTimeUtils
import com.example.firstapp.ui.adapters.CalendarDayAdapter
import com.example.firstapp.ui.adapters.CalendarDayCell
import com.example.firstapp.ui.adapters.TaskListAdapter
import com.example.firstapp.ui.viewmodel.CalendarViewModel
import com.example.firstapp.ui.viewmodel.MainViewModel
import com.example.firstapp.ui.viewmodel.TaskFlowViewModelFactory
import kotlinx.coroutines.launch
import java.time.LocalDate

class CalendarFragment : Fragment() {

    private var _binding: FragmentCalendarBinding? = null
    private val binding get() = _binding!!

    private val viewModelFactory: TaskFlowViewModelFactory by lazy {
        val app = requireActivity().application as TaskFlowApp
        TaskFlowViewModelFactory(app.container, BuildConfig.VERSION_NAME)
    }

    private val mainViewModel: MainViewModel by activityViewModels { viewModelFactory }
    private val viewModel: CalendarViewModel by viewModels { viewModelFactory }

    private lateinit var dayAdapter: CalendarDayAdapter
    private lateinit var taskAdapter: TaskListAdapter
    private var lastStartOfWeek: StartOfWeek? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentCalendarBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        dayAdapter = CalendarDayAdapter { date ->
            viewModel.selectDate(date)
        }
        taskAdapter = TaskListAdapter(
            onToggleComplete = mainViewModel::toggleTaskCompletion,
            onTaskClick = { task -> navigateToTaskEditor(taskId = task.id) },
            onDeleteClick = mainViewModel::requestDeleteTask
        )

        binding.rvCalendarGrid.apply {
            layoutManager = GridLayoutManager(requireContext(), 7)
            adapter = dayAdapter
            itemAnimator = null
        }

        binding.rvSelectedDateTasks.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = taskAdapter
        }

        binding.btnPrevMonth.setOnClickListener { viewModel.previousMonth() }
        binding.btnNextMonth.setOnClickListener { viewModel.nextMonth() }
        binding.chipJumpToday.setOnClickListener { viewModel.jumpToToday() }
        binding.chipAddForDate.setOnClickListener {
            navigateToTaskEditor(initialDateEpochDay = viewModel.uiState.value.selectedDate.toEpochDay())
        }

        observeState()
    }

    private fun renderWeekdayHeaders(startOfWeek: StartOfWeek) {
        if (lastStartOfWeek == startOfWeek) return
        lastStartOfWeek = startOfWeek
        binding.rowWeekdayHeaders.removeAllViews()
        val mutedColor = ContextCompat.getColor(requireContext(), R.color.tf_muted_ink)
        DateTimeUtils.orderedDaysOfWeek(startOfWeek).forEach { dayOfWeek ->
            val tv = TextView(requireContext()).apply {
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
                gravity = Gravity.CENTER
                text = DateTimeUtils.shortDayLabel(dayOfWeek)
                textSize = 11f
                setTextColor(mutedColor)
                setTypeface(typeface, android.graphics.Typeface.BOLD)
            }
            binding.rowWeekdayHeaders.addView(tv)
        }
    }

    private fun observeState() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state ->
                    binding.progressLoading.visibility =
                        if (state.isLoading) View.VISIBLE else View.GONE
                    binding.scrollCalendar.visibility =
                        if (state.isLoading) View.GONE else View.VISIBLE

                    if (state.isLoading) return@collect

                    val today = LocalDate.now()
                    renderWeekdayHeaders(state.startOfWeek)
                    binding.tvMonthYear.text = DateTimeUtils.formatMonthYear(state.currentMonth)
                    binding.chipJumpToday.isChecked = state.selectedDate == today

                    val cells = state.calendarCells.map { date ->
                        if (date == null) {
                            CalendarDayCell(
                                date = null,
                                isSelected = false,
                                isToday = false,
                                hasTasks = false,
                                hasPending = false,
                                hasOverdue = false
                            )
                        } else {
                            val dayTasks = state.tasksByDate[date].orEmpty()
                            CalendarDayCell(
                                date = date,
                                isSelected = date == state.selectedDate,
                                isToday = date == today,
                                hasTasks = dayTasks.isNotEmpty(),
                                hasPending = dayTasks.any { !it.isCompleted },
                                hasOverdue = dayTasks.any { it.isOverdue() }
                            )
                        }
                    }
                    dayAdapter.submitList(cells)

                    binding.tvSelectedDate.text = DateTimeUtils.formatFullDueDate(state.selectedDate)
                    val count = state.selectedDateTasks.size
                    binding.tvSelectedDateCount.text = if (count == 0) {
                        "No tasks scheduled"
                    } else {
                        "$count scheduled ${if (count == 1) "task" else "tasks"}"
                    }

                    if (state.selectedDateTasks.isEmpty()) {
                        binding.cardEmptyDate.visibility = View.VISIBLE
                        binding.rvSelectedDateTasks.visibility = View.GONE
                        binding.tvEmptyDateTitle.text =
                            "Free day on ${DateTimeUtils.formatDueDate(state.selectedDate)}"
                    } else {
                        binding.cardEmptyDate.visibility = View.GONE
                        binding.rvSelectedDateTasks.visibility = View.VISIBLE
                        taskAdapter.submitList(state.selectedDateTasks)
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
