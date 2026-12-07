package com.example.firstapp.ui.fragments

import android.content.Context
import android.os.Bundle
import androidx.annotation.DrawableRes
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.example.firstapp.R
import com.example.firstapp.data.model.TaskCategory
import com.example.firstapp.data.model.TaskEntity
import com.example.firstapp.data.model.TaskPriority
import com.google.android.material.dialog.MaterialAlertDialogBuilder

@DrawableRes
fun TaskCategory.iconRes(): Int = when (this) {
    TaskCategory.WORK -> R.drawable.ic_cat_work
    TaskCategory.PERSONAL -> R.drawable.ic_cat_personal
    TaskCategory.SHOPPING -> R.drawable.ic_cat_shopping
    TaskCategory.HEALTH -> R.drawable.ic_cat_health
    TaskCategory.STUDY -> R.drawable.ic_cat_study
    TaskCategory.FINANCE -> R.drawable.ic_cat_finance
    TaskCategory.OTHER -> R.drawable.ic_cat_other
}

fun TaskPriority.badgeColors(context: Context): Pair<Int, Int> {
    return when (this) {
        TaskPriority.HIGH -> {
            ContextCompat.getColor(context, R.color.tf_danger_soft) to
                ContextCompat.getColor(context, R.color.tf_danger)
        }
        TaskPriority.MEDIUM -> {
            ContextCompat.getColor(context, R.color.tf_warning_soft) to
                ContextCompat.getColor(context, R.color.tf_warning)
        }
        TaskPriority.LOW -> {
            ContextCompat.getColor(context, R.color.tf_success_soft) to
                ContextCompat.getColor(context, R.color.tf_success)
        }
    }
}

fun Fragment.navigateToTaskEditor(
    taskId: Long = -1L,
    initialDateEpochDay: Long = -1L
) {
    val args = Bundle().apply {
        putLong("taskId", taskId)
        putLong("initialDate", initialDateEpochDay)
    }
    findNavController().navigate(R.id.action_global_addEditTaskFragment, args)
}

fun showConfirmDeleteDialog(
    context: Context,
    taskTitle: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit = {}
) {
    MaterialAlertDialogBuilder(context)
        .setTitle("Delete task?")
        .setMessage("\"$taskTitle\" will be removed. You can still restore it immediately using Undo.")
        .setNegativeButton("Cancel") { _, _ -> onDismiss() }
        .setPositiveButton("Delete") { _, _ -> onConfirm() }
        .setOnCancelListener { onDismiss() }
        .show()
}

fun TaskEntity.scheduleSummary(): String {
    val date = dueLocalDate
    val time = dueLocalTime
    return buildString {
        if (date != null) {
            append(com.example.firstapp.domain.DateTimeUtils.formatDueDate(date))
        }
        if (date != null && time != null) {
            append(" • ")
        }
        if (time != null) {
            append(com.example.firstapp.domain.DateTimeUtils.formatTime(time))
        }
    }
}
