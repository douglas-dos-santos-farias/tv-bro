package com.phlox.tvwebbrowser.activity.main.view

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import android.text.TextPaint
import android.text.TextUtils
import android.util.AttributeSet
import androidx.appcompat.widget.AppCompatImageButton
import com.phlox.tvwebbrowser.R
import com.phlox.tvwebbrowser.utils.themeColor

/**
 * A button of the TV bar: a circle with its icon, which widens into a pill with its name (the content description)
 * while it has the focus or the cursor is over it
 */
class LabeledImageButton @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null
) : AppCompatImageButton(context, attrs) {
    //null while the constructor of View runs, which already sets the description
    private var textPaint: TextPaint? = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = resources.getDimension(R.dimen.ds_text_menu_item)
        typeface = Typeface.DEFAULT_BOLD
        color = context.themeColor(R.attr.tbColorDsOnBarFocus)
    }
    private var label: CharSequence = ""
    /** The room added at the end for the name */
    private var extra = 0

    init {
        refresh()
    }

    override fun setContentDescription(contentDescription: CharSequence?) {
        super.setContentDescription(contentDescription)
        refresh()
    }

    override fun onFocusChanged(gainFocus: Boolean, direction: Int, previouslyFocusedRect: Rect?) {
        super.onFocusChanged(gainFocus, direction, previouslyFocusedRect)
        refresh()
    }

    override fun onHoverChanged(hovered: Boolean) {
        super.onHoverChanged(hovered)
        refresh()
    }

    private fun refresh() {
        val paint = textPaint ?: return
        val name = contentDescription
        label = if (name.isNullOrEmpty() || !(isFocused || isHovered)) "" else TextUtils.ellipsize(
            name, paint, resources.getDimension(R.dimen.ds_bar_label_max), TextUtils.TruncateAt.END)
        val room = if (label.isEmpty()) 0 else
            paint.measureText(label, 0, label.length).toInt() + resources.getDimensionPixelSize(R.dimen.ds_bar_label_end)
        if (room != extra) {
            //the padding keeps the icon in the circle at the start
            setPaddingRelative(paddingStart, paddingTop, paddingEnd - extra + room, paddingBottom)
            extra = room
            requestLayout()
        }
        invalidate()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        super.onMeasure(widthMeasureSpec, heightMeasureSpec)
        setMeasuredDimension(measuredHeight + extra, measuredHeight)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val paint = textPaint ?: return
        if (label.isEmpty()) return
        val x = if (layoutDirection == LAYOUT_DIRECTION_RTL) (width - height - paint.measureText(label, 0, label.length))
            else height - paddingStart / 2f
        canvas.drawText(label, 0, label.length, x, (height - paint.ascent() - paint.descent()) / 2f, paint)
    }
}
