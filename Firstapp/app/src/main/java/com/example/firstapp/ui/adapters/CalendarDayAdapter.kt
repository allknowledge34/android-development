package com.example.firstapp.ui.adapters

import android.graphics.drawable.GradientDrawable
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.firstapp.R
import com.example.firstapp.databinding.ItemCalendarDayBinding
import java.time.LocalDate

data class CalendarDayCell(
    val date: LocalDate?,
    val isSelected: Boolean,
    val isToday: Boolean,
    val hasTasks: Boolean,
    val hasPending: Boolean,
    val hasOverdue: Boolean
)

class CalendarDayAdapter(
    private val onDateSelected: (LocalDate) -> Unit
) : ListAdapter<CalendarDayCell, CalendarDayAdapter.DayViewHolder>(DiffCallback) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): DayViewHolder {
        val binding = ItemCalendarDayBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return DayViewHolder(binding)
    }

    override fun onBindViewHolder(holder: DayViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class DayViewHolder(
        private val binding: ItemCalendarDayBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(cell: CalendarDayCell) {
            val ctx = binding.root.context
            val date = cell.date
            if (date == null) {
                binding.dayContainer.visibility = View.INVISIBLE
                binding.dayContainer.setOnClickListener(null)
                return
            }

            binding.dayContainer.visibility = View.VISIBLE
            binding.tvDayNumber.text = date.dayOfMonth.toString()

            val density = ctx.resources.displayMetrics.density
            val bgColor = when {
                cell.isSelected -> ContextCompat.getColor(ctx, R.color.tf_primary)
                cell.isToday -> ContextCompat.getColor(ctx, R.color.tf_primary_soft)
                else -> ContextCompat.getColor(ctx, R.color.tf_surface)
            }
            val borderColor = when {
                cell.isSelected -> ContextCompat.getColor(ctx, R.color.tf_border)
                cell.isToday -> ContextCompat.getColor(ctx, R.color.tf_primary)
                cell.hasTasks -> ContextCompat.getColor(ctx, R.color.tf_subtle_border)
                else -> bgColor
            }
            val strokePx = if (cell.isSelected || cell.isToday) {
                (1.5f * density).toInt()
            } else {
                (1f * density).toInt()
            }

            binding.dayContainer.background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = 10f * density
                setColor(bgColor)
                setStroke(strokePx, borderColor)
            }

            val textColor = when {
                cell.isSelected -> ContextCompat.getColor(ctx, R.color.tf_on_primary)
                cell.isToday -> ContextCompat.getColor(ctx, R.color.tf_primary)
                else -> ContextCompat.getColor(ctx, R.color.tf_ink)
            }
            binding.tvDayNumber.setTextColor(textColor)

            if (cell.hasTasks) {
                binding.viewTaskDot.visibility = View.VISIBLE
                val dotColor = when {
                    cell.isSelected -> ContextCompat.getColor(ctx, R.color.tf_on_primary)
                    cell.hasOverdue -> ContextCompat.getColor(ctx, R.color.tf_danger)
                    cell.hasPending -> ContextCompat.getColor(ctx, R.color.tf_primary)
                    else -> ContextCompat.getColor(ctx, R.color.tf_success)
                }
                binding.viewTaskDot.background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(dotColor)
                }
            } else {
                binding.viewTaskDot.visibility = View.INVISIBLE
            }

            binding.dayContainer.setOnClickListener { onDateSelected(date) }
        }
    }

    private object DiffCallback : DiffUtil.ItemCallback<CalendarDayCell>() {
        override fun areItemsTheSame(oldItem: CalendarDayCell, newItem: CalendarDayCell): Boolean {
            return oldItem.date == newItem.date
        }

        override fun areContentsTheSame(oldItem: CalendarDayCell, newItem: CalendarDayCell): Boolean {
            return oldItem == newItem
        }
    }
}
