package io.github.mangi.eta.ui.components.yi

import org.junit.Test
import org.junit.Assert.*

class YiTest {
    @Test fun actions() {
        assertEquals(84,poses.distinct().size)
        poses.forEachIndexed { n,s -> assertEquals("早安" to n,parseReply("【$s】\n早安")) }
    }
    @Test fun unknown() {
        assertEquals("【测试】保留" to 0,parseReply("【测试】保留"))
        assertEquals("保留【比心】" to 0,parseReply("保留【比心】"))
    }
    @Test fun history() {
        val turns=listOf(Turn("甲\n🫧","乙",19),Turn("C","D",0))
        assertEquals(turns,decodeTurns(encodeTurns(turns)))
        assertEquals(emptyList<Turn>(),decodeTurns("[]"))
    }
    @Test fun window() {
        val turns=List(40){ Turn(it.toString(),"Hi",0) }
        assertEquals(turns.takeLast(16),historyWindow(turns))
        assertEquals(turns.takeLast(1),historyWindow(listOf(Turn("x".repeat(12000),"",2),turns.last())))
    }
    @Test fun catalogue() {
        assertEquals(500,acts.size)
        assertEquals(500,acts.map{it.frames}.distinct().size)
        assertEquals(500,acts.map{it.name}.distinct().size)
        acts.forEach { a ->
            assertTrue(a.frames.all{it in poses.indices})
            assertEquals("好" to a.id,parseReply("【"+a.name.replace(" · ","+")+"】好"))
        }
    }
    @Test fun suggestions() {
        assertNull(extractNote("我的密码是abc"))
        assertNull(extractNote("我喜欢123"))
        assertEquals("我喜欢猫咪",extractNote("我喜欢猫咪"))
        assertEquals(70,moodNow(80,0,21600000))
        assertTrue(moodDelta("不开心")<0)
    }
    @Test fun legacy() {
        assertEquals(Turn("abc","xyz",12),decodeTurns("""[{"q":"abc","a":"xyz","p":12}]""").single())
    }
}

