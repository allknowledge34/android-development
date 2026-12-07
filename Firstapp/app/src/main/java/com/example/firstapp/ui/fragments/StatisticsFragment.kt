package com.example.firstapp.ui.fragments

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.firstapp.BuildConfig
import com.example.firstapp.R
import com.example.firstapp.TaskFlowApp
import com.example.firstapp.databinding.FragmentStatisticsBinding
import com.example.firstapp.databinding.ItemCategoryStatBinding
import com.example.firstapp.ui.viewmodel.StatisticsViewModel
import com.example.firstapp.ui.viewmodel.TaskFlowViewModelFactory
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

class StatisticsFragment : Fragment() {

    private var _binding: FragmentStatisticsBinding? = null
    private val binding get() = _binding!!

    private val viewModel: StatisticsViewModel by viewModels {
        val app = requireActivity().application as TaskFlowApp
        TaskFlowViewModelFactory(app.container, BuildConfig.VERSION_NAME)
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentStatisticsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.btnStatsAddTask.setOnClickListener {
            navigateToTaskEditor()
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state ->
                    binding.progressLoading.visibility =
                        if (state.isLoading) View.VISIBLE else View.GONE
                    binding.scrollStats.visibility =
                        if (state.isLoading) View.GONE else View.VISIBLE

                    if (state.isLoading) return@collect

                    val stats = state.statistics
                    if (stats.totalTasks == 0) {
                        binding.cardEmptyStats.visibility = View.VISIBLE
                        binding.sectionStatsContent.visibility = View.GONE
                        return@collect
                    }

                    binding.cardEmptyStats.visibility = View.GONE
                    binding.sectionStatsContent.visibility = View.VISIBLE

                    binding.tvStatTotal.text = stats.totalTasks.toString()
                    binding.tvStatCompleted.text = stats.completedTasks.toString()
                    binding.tvStatPending.text = stats.pendingTasks.toString()
                    binding.tvStatRate.text = "${stats.completionPercentage}%"

                    binding.tvWeeklySubtitle.text =
                        "${stats.weeklyCompletedTotal} completed of ${stats.weeklyScheduledTotal} tasks this week"
                    binding.chartWeekly.setData(
                        bars = stats.weeklyProductivity,
                        barColorRes = R.color.tf_primary,
                        trackColorRes = R.color.tf_primary_soft
                    )

                    binding.tvMonthlySubtitle.text =
                        "${stats.monthlyCompletedTotal} completed of ${stats.monthlyScheduledTotal} tasks this month"
                    binding.chartMonthly.setData(
                        bars = stats.monthlyProductivity,
                        barColorRes = R.color.tf_success,
                        trackColorRes = R.color.tf_success_soft
                    )

                    if (stats.categoryBreakdown.isEmpty()) {
                        binding.cardCategoryBreakdown.visibility = View.GONE
                    } else {
                        binding.cardCategoryBreakdown.visibility = View.VISIBLE
                        binding.containerCategoryRows.removeAllViews()
                        val inflater = LayoutInflater.from(requireContext())
                        stats.categoryBreakdown.forEach { item ->
                            val row = ItemCategoryStatBinding.inflate(
                                inflater,
                                binding.containerCategoryRows,
                                false
                            )
                            row.ivCatIcon.setImageResource(item.category.iconRes())
                            row.tvCatName.text = item.category.label
                            row.tvCatCounts.text = "${item.completedCount}/${item.totalCount}"
                            row.progressCategory.progress = (item.completionRate * 100f).roundToInt()
                            binding.containerCategoryRows.addView(row.root)
                        }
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
