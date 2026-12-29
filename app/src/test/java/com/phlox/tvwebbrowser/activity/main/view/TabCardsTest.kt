package com.phlox.tvwebbrowser.activity.main.view

import android.graphics.Bitmap
import android.os.Looper
import android.view.View
import android.widget.LinearLayout
import androidx.appcompat.app.AppCompatActivity
import androidx.room.Room
import com.phlox.tvwebbrowser.Config as AppConfig
import com.phlox.tvwebbrowser.R
import com.phlox.tvwebbrowser.activity.main.view.tabs.TabsAdapter
import com.phlox.tvwebbrowser.activity.main.view.tabs.TabsView
import com.phlox.tvwebbrowser.browser.BrowserController
import com.phlox.tvwebbrowser.model.BrowserTab
import com.phlox.tvwebbrowser.singleton.AppDatabase
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The tabs of the TV bar are cards: the picture of the page (else the icon of the site) over the title */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w960dp-h540dp-xhdpi")
class TabCardsTest {
    private lateinit var db: AppDatabase
    private lateinit var activity: AppCompatActivity
    private lateinit var adapter: TabsAdapter

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(RuntimeEnvironment.getApplication(), AppDatabase::class.java)
            .allowMainThreadQueries().build()
        AppDatabase.setInstanceForTests(db)
        activity = Robolectric.buildActivity(AppCompatActivity::class.java)
            .also { it.get().setTheme(R.style.AppTheme) }
            .setup().get()
        adapter = TabsAdapter(TabsView(activity))
        adapter.controller = BrowserController()
    }

    @After
    fun tearDown() {
        AppDatabase.setInstanceForTests(null)
        db.close()
    }

    private fun tab(picture: Boolean) = BrowserTab(url = AppConfig.HOME_PAGE_URL, title = "Plyr").also {
        if (picture) it.thumbnail = Bitmap.createBitmap(960, 540, Bitmap.Config.RGB_565)
    }

    private fun holder() = adapter.onCreateViewHolder(LinearLayout(activity), 0)

    private fun TabsAdapter.TabViewHolder.show(tab: BrowserTab) = apply {
        bind(tab)
        shadowOf(Looper.getMainLooper()).idle()
    }

    @Test
    fun aTabWithAThumbnailShowsIt() {
        val card = holder().show(tab(picture = true))
        assertNotNull(card.vb.ivThumbnail.drawable)
        assertEquals(View.GONE, card.vb.ivFavicon.visibility)
    }

    @Test
    fun aTabWithoutOneShowsTheSiteIcon() {
        val card = holder().show(tab(picture = false))
        assertNull(card.vb.ivThumbnail.drawable)
        assertEquals(View.VISIBLE, card.vb.ivFavicon.visibility)
    }

    @Test
    fun aRecycledCardDropsTheOldThumbnail() {
        val card = holder().show(tab(picture = true)).show(tab(picture = false))
        assertNull(card.vb.ivThumbnail.drawable)
        assertEquals(View.VISIBLE, card.vb.ivFavicon.visibility)
    }

    @Test
    fun theTitleIsShown() = assertEquals("Plyr", holder().show(tab(picture = false)).vb.tvTitle.text.toString())

    @Test
    fun thePictureIsClippedToTheRoundedCard() = assertTrue(holder().vb.flCard.clipToOutline)
}
