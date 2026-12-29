package com.phlox.tvwebbrowser.activity.main.view

import android.view.View
import android.view.View.MeasureSpec
import android.widget.FrameLayout
import android.widget.LinearLayout
import androidx.appcompat.app.AppCompatActivity
import androidx.room.Room
import com.phlox.tvwebbrowser.R
import com.phlox.tvwebbrowser.singleton.AppDatabase
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** A button of the TV bar: round, and with its name next to the icon while it has the focus */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w960dp-h540dp-xhdpi")
class LabeledImageButtonTest {
    private lateinit var db: AppDatabase
    private lateinit var activity: AppCompatActivity
    private lateinit var button: LabeledImageButton

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(RuntimeEnvironment.getApplication(), AppDatabase::class.java)
            .allowMainThreadQueries().build()
        AppDatabase.setInstanceForTests(db)
        activity = Robolectric.buildActivity(AppCompatActivity::class.java)
            .also { it.get().setTheme(R.style.AppTheme) }
            .setup().get()
        val root = FrameLayout(activity)
        button = LabeledImageButton(activity)
        button.isFocusableInTouchMode = true
        button.setImageResource(R.drawable.ic_close)
        button.contentDescription = "Videos"
        root.addView(button, FrameLayout.LayoutParams(FrameLayout.LayoutParams.WRAP_CONTENT, SIZE))
        activity.setContentView(root)
    }

    @After
    fun tearDown() {
        AppDatabase.setInstanceForTests(null)
        db.close()
    }

    private fun width(): Int {
        button.measure(MeasureSpec.makeMeasureSpec(2000, MeasureSpec.AT_MOST),
            MeasureSpec.makeMeasureSpec(SIZE, MeasureSpec.EXACTLY))
        return button.measuredWidth
    }

    @Test
    fun aButtonIsRoundWithoutFocus() = assertEquals(SIZE, width())

    @Test
    fun theFocusedButtonWidensForItsNameAndGoesBack() {
        button.requestFocus()
        assertTrue(width() > SIZE)
        val other = View(activity).apply { isFocusableInTouchMode = true }
        (button.parent as FrameLayout).addView(other)
        assertTrue(other.requestFocus())
        assertEquals(SIZE, width())
    }

    @Test
    fun theNameFollowsTheDescription() {
        button.requestFocus()
        val short = width()
        button.contentDescription = "3 videos on the page"
        assertTrue(width() > short)
    }

    @Test
    fun aVeryLongNameIsCapped() {
        button.requestFocus()
        button.contentDescription = "a".repeat(200)
        val max = activity.resources.getDimensionPixelSize(R.dimen.ds_bar_label_max)
        assertTrue(width() <= SIZE + max + activity.resources.getDimensionPixelSize(R.dimen.ds_bar_label_end))
    }

    @Test
    fun theFocusedIconIsDark() {
        val focused = (activity.layoutInflater
            .inflate(R.layout.view_bar_button, LinearLayout(activity), false) as FrameLayout)
            .findViewById<LabeledImageButton>(R.id.ibAction)
        val tint = focused.imageTintList!!
        assertEquals(0xFF1B1B1B.toInt(), tint.getColorForState(intArrayOf(android.R.attr.state_focused), 0))
    }

    private companion object {
        const val SIZE = 98
    }
}
