package com.jeiel85.nightseedbastion

import com.jeiel85.nightseedbastion.game.Screen
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * The screens of the store page, in both languages, on a phone and on a tablet: the real screens over what tools/desk drew.
 * tools/desk/store.sh makes the pictures of the wall, runs this and sets the captions. Without the pictures there is nothing to do here.
 */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36])
class StoreShots(private val name: String, private val qualifiers: String, private val wall: String) : Screens() {
    @get:Rule(order = 0) val shape = object : ExternalResource() {
        override fun before() { assumeTrue(File("../build/desk/takes/night-$wall.png").exists()); RuntimeEnvironment.setQualifiers(qualifiers) }
    }
    private fun store(n: Int) = shoot("store_${name}_$n")

    @Test fun night() { onNight(5, "night"); played("night"); store(1) }
    @Test fun herald() { onNight(7, "herald"); played("herald"); store(2) }
    @Test fun build() { onDay(take = "build"); tap("RIGHT_OUTER"); store(3) }
    @Test fun blessing() { onNight(5, "bless"); played("bless"); store(4) }
    @Test fun dusk() { onDay(take = "dusk"); tap("dusk"); on(Screen.DUSK); store(5) }
    @Test fun title() { store(Takes.run(3)); open("title"); store(6) }

    companion object {
        private const val PHONE = "w411dp-h625dp-normal-long-notround-any-420dpi-keyshidden-nonav"; private const val TABLET = "w800dp-h1100dp-xlarge-notlong-notround-any-xhdpi-keyshidden-nonav"
        @JvmStatic @ParameterizedRobolectricTestRunner.Parameters(name = "{0}") fun shapes() = listOf(arrayOf("ko_phone", "ko-$PHONE", "1088x1648"), arrayOf("en_phone", "en-$PHONE", "1088x1648"), arrayOf("ko_tablet", "ko-$TABLET", "1600x2208"), arrayOf("en_tablet", "en-$TABLET", "1600x2208"))
    }
}
