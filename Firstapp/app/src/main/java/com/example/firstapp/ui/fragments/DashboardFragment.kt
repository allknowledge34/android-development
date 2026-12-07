package com.example.firstapp.ui.fragments

import android.animation.ObjectAnimator
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.animation.DecelerateInterpolator
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.firstapp.BuildConfig
import com.example.firstapp.MainActivity
import com.example.firstapp.R
import com.example.firstapp.TaskFlowApp
import com.example.firstapp.databinding.FragmentDashboardBinding
import com.example.firstapp.ui.adapters.TaskListAdapter
import com.example.firstapp.ui.viewmodel.DashboardViewModel
import com.example.firstapp.ui.viewmodel.MainViewModel
import com.example.firstapp.ui.viewmodel.TaskFlowViewModelFactory
import kotlinx.coroutines.launch

class DashboardFragment : Fragment() {

    private var _binding: FragmentDashboardBinding? = null
    private val binding get() = _binding!!

    private val viewModelFactory: TaskFlowViewModelFactory by lazy {
        val app = requireActivity().application as TaskFlowApp
        TaskFlowViewModelFactory(app.container, BuildConfig.VERSION_NAME)
    }

    private val mainViewModel: MainViewModel by activityViewModels { viewModelFactory }
    private val viewModel: DashboardViewModel by viewModels { viewModelFactory }

    private lateinit var overdueAdapter: TaskListAdapter
    private lateinit var priorityAdapter: TaskListAdapter
    private lateinit var upcomingAdapter: TaskListAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentDashboardBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        overdueAdapter = createTaskAdapter()
        priorityAdapter = createTaskAdapter()
        upcomingAdapter = createTaskAdapter()

        binding.rvOverdueTasks.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = overdueAdapter
        }
        binding.rvPriorityTasks.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = priorityAdapter
        }
        binding.rvUpcomingTasks.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = upcomingAdapter
        }

        binding.btnQuickAdd.setOnClickListener { navigateToTaskEditor() }
        binding.btnCreateFirst.setOnClickListener { navigateToTaskEditor() }
        binding.tvSeeAllPriority.setOnClickListener {
            (activity as? MainActivity)?.selectBottomTab(R.id.allTasksFragment)
                ?: findNavController().navigate(R.id.allTasksFragment)
        }
        binding.tvViewSchedule.setOnClickListener {
            (activity as? MainActivity)?.selectBottomTab(R.id.allTasksFragment)
                ?: findNavController().navigate(R.id.allTasksFragment)
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state ->
                    binding.progressLoading.visibility = if (state.isLoading) View.VISIBLE else View.GONE
                    binding.scrollDashboard.visibility = if (state.isLoading) View.GONE else View.VISIBLE

                    if (state.isLoading) return@collect

                    val summary = state.summary
                    binding.tvGreeting.text = state.greeting
                    binding.tvDate.text = state.formattedDate
                    binding.tvProgressPercent.text = "${summary.dailyProgressPercent}%"
                    binding.tvProgressSubtitle.text = if (summary.todayTotal == 0) {
                        "No tasks scheduled for today"
                    } else {
                        "${summary.todayCompleted} of ${summary.todayTotal} tasks completed"
                    }

                    animateProgress(summary.dailyProgressPercent)

                    binding.tvTodayCount.text = summary.todayTotal.toString()
                    binding.tvCompletedCount.text = summary.todayCompleted.toString()
                    binding.tvPendingCount.text = summary.todayPending.toString()

                    if (summary.overdueTasks.isNotEmpty()) {
                        binding.sectionOverdue.visibility = View.VISIBLE
                        val count = summary.overdueTasks.size
                        binding.tvOverdueBanner.text =
                            "$count overdue ${if (count == 1) "task needs" else "tasks need"} attention"
                        overdueAdapter.submitList(summary.overdueTasks.take(3))
                    } else {
                        binding.sectionOverdue.visibility = View.GONE
                    }

                    if (state.totalStoredTasks == 0) {
                        binding.cardEmptyAll.visibility = View.VISIBLE
                        binding.sectionActiveLists.visibility = View.GONE
                    } else {
                        binding.cardEmptyAll.visibility = View.GONE
                        binding.sectionActiveLists.visibility = View.VISIBLE

                        val priorityList = summary.priorityTasks.take(4)
                        binding.cardEmptyPriority.visibility =
                            if (priorityList.isEmpty()) View.VISIBLE else View.GONE
                        binding.rvPriorityTasks.visibility =
                            if (priorityList.isEmpty()) View.GONE else View.VISIBLE
                        priorityAdapter.submitList(priorityList)

                        val upcomingList = summary.upcomingTasks.take(5)
                        binding.cardEmptyUpcoming.visibility =
                            if (upcomingList.isEmpty()) View.VISIBLE else View.GONE
                        binding.rvUpcomingTasks.visibility =
                            if (upcomingList.isEmpty()) View.GONE else View.VISIBLE
                        upcomingAdapter.submitList(upcomingList)
                    }
                }
            }
        }
    }

    private fun animateProgress(target: Int) {
        val current = binding.progressDaily.progress
        if (current == target) return
        ObjectAnimator.ofInt(binding.progressDaily, "progress", current, target).apply {
            duration = 420L
            interpolator = DecelerateInterpolator()
            start()
        }
    }

    private fun createTaskAdapter(): TaskListAdapter {
        return TaskListAdapter(
            onToggleComplete = mainViewModel::toggleTaskCompletion,
            onTaskClick = { task -> navigateToTaskEditor(taskId = task.id) },
            onDeleteClick = mainViewModel::requestDeleteTask
        )
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
