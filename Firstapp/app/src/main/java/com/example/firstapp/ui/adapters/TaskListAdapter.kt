package com.example.firstapp.ui.adapters

import android.content.res.ColorStateList
import android.graphics.Paint
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.firstapp.R
import com.example.firstapp.data.model.TaskEntity
import com.example.firstapp.databinding.ItemTaskBinding
import com.example.firstapp.ui.fragments.badgeColors
import com.example.firstapp.ui.fragments.iconRes
import com.example.firstapp.ui.fragments.scheduleSummary

class TaskListAdapter(
    private val onToggleComplete: (TaskEntity) -> Unit,
    private val onTaskClick: (TaskEntity) -> Unit,
    private val onDeleteClick: (TaskEntity) -> Unit
) : ListAdapter<TaskEntity, TaskListAdapter.TaskViewHolder>(TaskDiffCallback) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TaskViewHolder {
        val binding = ItemTaskBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return TaskViewHolder(binding)
    }

    override fun onBindViewHolder(holder: TaskViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class TaskViewHolder(
        private val binding: ItemTaskBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(task: TaskEntity) {
            val ctx = binding.root.context
            val isOverdue = task.isOverdue()

            val cardBgRes = when {
                isOverdue -> R.drawable.bg_neo_card_overdue
                task.isCompleted -> R.drawable.bg_neo_card_subtle
                else -> R.drawable.bg_neo_card
            }
            binding.taskCardRoot.setBackgroundResource(cardBgRes)
            binding.contentGroup.alpha = if (task.isCompleted) 0.72f else 1f

            if (task.isCompleted) {
                binding.checkboxContainer.setBackgroundResource(R.drawable.bg_checkbox_checked)
                binding.ivCheck.visibility = View.VISIBLE
            } else {
                binding.checkboxContainer.setBackgroundResource(R.drawable.bg_checkbox_unchecked)
                binding.ivCheck.visibility = View.GONE
            }

            binding.tvTitle.text = task.title
            binding.tvTitle.paintFlags = if (task.isCompleted) {
                binding.tvTitle.paintFlags or Paint.STRIKE_THRU_TEXT_FLAG
            } else {
                binding.tvTitle.paintFlags and Paint.STRIKE_THRU_TEXT_FLAG.inv()
            }

            if (task.description.isNotBlank()) {
                binding.tvDescription.visibility = View.VISIBLE
                binding.tvDescription.text = task.description
            } else {
                binding.tvDescription.visibility = View.GONE
            }

            val (priorityBg, priorityFg) = task.priority.badgeColors(ctx)
            binding.tvPriorityBadge.text = task.priority.label
            binding.tvPriorityBadge.backgroundTintList = ColorStateList.valueOf(priorityBg)
            binding.tvPriorityBadge.setTextColor(priorityFg)

            binding.tvCategoryBadge.text = task.category.label
            binding.ivCategoryIcon.setImageResource(task.category.iconRes())

            if (isOverdue) {
                binding.tvOverdueBadge.visibility = View.VISIBLE
                binding.tvOverdueBadge.backgroundTintList = ColorStateList.valueOf(
                    ContextCompat.getColor(ctx, R.color.tf_danger_soft)
                )
            } else {
                binding.tvOverdueBadge.visibility = View.GONE
            }

            val scheduleText = task.scheduleSummary()
            val showBell = task.isReminderEnabled && !task.isCompleted
            if (scheduleText.isNotEmpty() || showBell) {
                binding.rowSchedule.visibility = View.VISIBLE
                binding.tvSchedule.text = scheduleText
                binding.tvSchedule.visibility = if (scheduleText.isNotEmpty()) View.VISIBLE else View.GONE
                binding.ivScheduleClock.visibility = if (scheduleText.isNotEmpty()) View.VISIBLE else View.GONE

                val scheduleTint = if (isOverdue) {
                    ContextCompat.getColor(ctx, R.color.tf_danger)
                } else {
                    ContextCompat.getColor(ctx, R.color.tf_muted_ink)
                }
                binding.tvSchedule.setTextColor(scheduleTint)
                binding.ivScheduleClock.imageTintList = ColorStateList.valueOf(scheduleTint)
                binding.ivReminderBell.visibility = if (showBell) View.VISIBLE else View.GONE
            } else {
                binding.rowSchedule.visibility = View.GONE
            }

            binding.checkboxContainer.setOnClickListener { onToggleComplete(task) }
            binding.taskCardRoot.setOnClickListener { onTaskClick(task) }
            binding.btnDelete.setOnClickListener { onDeleteClick(task) }
        }
    }

    private object TaskDiffCallback : DiffUtil.ItemCallback<TaskEntity>() {
        override fun areItemsTheSame(oldItem: TaskEntity, newItem: TaskEntity): Boolean {
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(oldItem: TaskEntity, newItem: TaskEntity): Boolean {
            return oldItem == newItem
        }
    }
}
