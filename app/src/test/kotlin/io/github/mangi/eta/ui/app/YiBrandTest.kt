package io.github.mangi.eta.ui.app

import java.io.File
import org.junit.Assert.*
import org.junit.Test

class YiBrandTest {
    @Test fun animatedGroupsExist() {
        val res = File("src/main/res")
        val vector = res.resolve("drawable/ic_splash_mascot.xml").readText()
        val animation = res.resolve("drawable/avd_splash_mascot.xml").readText()
        for (name in listOf("left_eye_blink", "right_eye_blink", "hover", "spark")) {
            assertTrue(vector.contains(name))
            assertTrue(animation.contains(name))
        }
        assertTrue(res.resolve("drawable/yi_avatar.xml").isFile)
    }
}
