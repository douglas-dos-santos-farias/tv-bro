package com.phlox.tvwebbrowser.activity.main.view

import android.view.ContextThemeWrapper
import android.view.LayoutInflater
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.room.Room
import com.phlox.tvwebbrowser.R
import com.phlox.tvwebbrowser.activity.main.view.tabs.TabsView
import com.phlox.tvwebbrowser.singleton.AppDatabase
import com.phlox.tvwebbrowser.utils.themeColor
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

/** The TV bar and its tabs always take the dark tokens (ThemeOverlay.TVBro.Video) */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w960dp-h540dp-xhdpi")
class DarkBarThemeTest {
    private lateinit var db: AppDatabase
    private lateinit var activity: AppCompatActivity

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(RuntimeEnvironment.getApplication(), AppDatabase::class.java)
            .allowMainThreadQueries().build()
        AppDatabase.setInstanceForTests(db)
        activity = Robolectric.buildActivity(AppCompatActivity::class.java)
            .also { it.get().setTheme(R.style.AppTheme) }
            .setup().get()
    }

    @After
    fun tearDown() {
        AppDatabase.setInstanceForTests(null)
        db.close()
    }

    @Test
    fun barAndTabsInflateOverAThemedContext() {
        val dark = ContextThemeWrapper(activity, R.style.ThemeOverlay_TVBro_Video)
        ActionBar(dark)
        TabsView(dark)
    }

    /** The warning sign of an insecure site sits on the white of the focus, also in the night theme */
    @Test
    @Config(qualifiers = "+night")
    fun theFocusedWarningSignStaysDarkAtNight() =
        assertEquals(0xFFC5221F.toInt(), activity.themeColor(R.attr.tbColorDsBarDanger))

    /** A card scrolled partly out must not be drawn under and past the new tab button */
    @Test
    fun theTabsAreCutAtTheSidesOnlyByTheRoomOfTheFocus() {
        val screen = LayoutInflater.from(activity).inflate(R.layout.activity_main, null)
        val strip = screen.findViewById<View>(R.id.rvTabs)
        strip.layout(0, 0, 800, 216)
        val grow = activity.resources.getDimensionPixelSize(R.dimen.ds_tab_card_grow)
        val clip = strip.clipBounds!!
        assertEquals(-grow, clip.left)
        assertEquals(800 + grow, clip.right)
        assertTrue(clip.top < 0 && clip.bottom > 216)
    }

    @Test
    fun theBarIsDarkInTheLightTheme() {
        val screen = LayoutInflater.from(activity).inflate(R.layout.activity_main, null)
        for (id in listOf(R.id.vActionBar, R.id.vTabs, R.id.llTabOptionsHint)) {
            val context = screen.findViewById<View>(id).context
            assertEquals(0xFF272727.toInt(), context.themeColor(R.attr.tbColorDsBgChrome))
        }
    }
}
