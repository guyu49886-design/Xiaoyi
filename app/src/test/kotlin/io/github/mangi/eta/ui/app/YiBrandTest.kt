package io.github.mangi.eta.ui.app

import java.io.File
import javax.imageio.ImageIO
import org.junit.Assert.*
import org.junit.Test

class YiBrandTest {
    @Test fun portraitIsOriginalArtwork() {
        val main = File("src/main")
        val peek = ImageIO.read(main.resolve("res/drawable-nodpi/yi_peek.png"))
        assertEquals(peek.width, peek.height)
        assertTrue(peek.width >= 480)
        val atlas = ImageIO.read(main.resolve("assets/yi_base.png"))
        val portrait = ImageIO.read(main.resolve("res/drawable-nodpi/yi_avatar.png"))
        assertEquals(480, portrait.width)
        assertEquals(480, portrait.height)
        assertArrayEquals(atlas.getRGB(80, 0, 480, 480, null, 0, 480),
            portrait.getRGB(0, 0, 480, 480, null, 0, 480))
        assertTrue(main.resolve("res/drawable/ic_launcher_foreground.xml").readText().contains("@drawable/yi_peek"))
        for (eye in listOf("near", "far")) {
            val xml = main.resolve("res/animator/yi_$eye.xml").readText()
            val durations = Regex("duration=\"([0-9]+)\"").findAll(xml)
            assertEquals(600, durations.sumOf { it.groupValues[1].toInt() })
        }
        for (folder in listOf("values", "values-night")) {
            assertTrue(main.resolve("res/$folder/styles.xml").readText().contains("@drawable/yi_splash"))
        }
    }
}
