package com.example.firstapp.ui.views

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.util.TypedValue
import android.view.View
import androidx.core.content.ContextCompat
import com.example.firstapp.R
import com.example.firstapp.domain.PeriodProductivityBar

class ProductivityBarChartView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private var bars: List<PeriodProductivityBar> = emptyList()
    private var barColor: Int = ContextCompat.getColor(context, R.color.tf_primary)
    private var trackColor: Int = ContextCompat.getColor(context, R.color.tf_primary_soft)

    private val density = resources.displayMetrics.density

    private fun spToPx(sp: Float): Float {
        return TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, sp, resources.displayMetrics)
    }

    private val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val emptyTickPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = ContextCompat.getColor(context, R.color.tf_surface_subtle)
    }
    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        textSize = spToPx(11f)
        isFakeBoldText = true
        color = ContextCompat.getColor(context, R.color.tf_ink)
    }
    private val countPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        textSize = spToPx(10f)
        color = ContextCompat.getColor(context, R.color.tf_muted_ink)
    }
    private val legendTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = spToPx(11f)
        color = ContextCompat.getColor(context, R.color.tf_muted_ink)
    }
    private val legendBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1f * density
        color = ContextCompat.getColor(context, R.color.tf_border)
    }

    private val rectF = RectF()

    fun setData(
        bars: List<PeriodProductivityBar>,
        barColorRes: Int,
        trackColorRes: Int
    ) {
        this.bars = bars
        this.barColor = ContextCompat.getColor(context, barColorRes)
        this.trackColor = ContextCompat.getColor(context, trackColorRes)
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (bars.isEmpty() || width == 0 || height == 0) return

        val legendHeight = 26f * density
        val bottomLabelsHeight = 36f * density
        val chartTop = legendHeight
        val chartBottom = (height - bottomLabelsHeight).coerceAtLeast(chartTop + 20f * density)
        val chartHeight = chartBottom - chartTop

        // Legend row
        val swatchSize = 11f * density
        val swatchCorner = 3f * density
        barPaint.color = barColor
        trackPaint.color = trackColor

        rectF.set(0f, 2f * density, swatchSize, 2f * density + swatchSize)
        canvas.drawRoundRect(rectF, swatchCorner, swatchCorner, barPaint)
        val completedTextX = swatchSize + 6f * density
        canvas.drawText("Completed", completedTextX, 11f * density, legendTextPaint)

        val scheduledStartX = completedTextX + legendTextPaint.measureText("Completed") + 16f * density
        rectF.set(scheduledStartX, 2f * density, scheduledStartX + swatchSize, 2f * density + swatchSize)
        canvas.drawRoundRect(rectF, swatchCorner, swatchCorner, trackPaint)
        canvas.drawRoundRect(rectF, swatchCorner, swatchCorner, legendBorderPaint)
        canvas.drawText(
            "Scheduled",
            scheduledStartX + swatchSize + 6f * density,
            11f * density,
            legendTextPaint
        )

        val maxScale = (bars.maxOfOrNull { it.totalCount } ?: 1).coerceAtLeast(1)
        val count = bars.size
        val slotWidth = width.toFloat() / count
        val barWidth = (slotWidth * 0.46f).coerceAtMost(36f * density)
        val corner = 6f * density
        val minBarHeight = 6f * density

        bars.forEachIndexed { index, bar ->
            val centerX = index * slotWidth + slotWidth / 2f
            val left = centerX - barWidth / 2f
            val right = centerX + barWidth / 2f

            if (bar.totalCount > 0) {
                val totalH = ((bar.totalCount.toFloat() / maxScale) * chartHeight).coerceAtLeast(minBarHeight)
                rectF.set(left, chartBottom - totalH, right, chartBottom)
                canvas.drawRoundRect(rectF, corner, corner, trackPaint)
            } else {
                val stubH = 4f * density
                rectF.set(left, chartBottom - stubH, right, chartBottom)
                canvas.drawRoundRect(rectF, corner, corner, emptyTickPaint)
            }

            if (bar.completedCount > 0) {
                val compH = ((bar.completedCount.toFloat() / maxScale) * chartHeight).coerceAtLeast(minBarHeight)
                rectF.set(left, chartBottom - compH, right, chartBottom)
                canvas.drawRoundRect(rectF, corner, corner, barPaint)
            }

            val labelY = chartBottom + 16f * density
            val countY = chartBottom + 31f * density
            canvas.drawText(bar.label, centerX, labelY, labelPaint)
            canvas.drawText("${bar.completedCount}/${bar.totalCount}", centerX, countY, countPaint)
        }
    }
}
