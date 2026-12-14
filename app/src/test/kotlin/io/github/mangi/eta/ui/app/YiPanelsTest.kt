package io.github.mangi.eta.ui.app

import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Test

class YiPanelsTest {
    @Test fun settingsAndDevToolsKeepCoreActions() {
        val ui = File("src/main/kotlin/io/github/mangi/eta/ui/screens")
        val settings = ui.resolve("settings/SettingsScreen.kt").readText()
        val browser = ui.resolve("browser/BrowserTools.kt").readText()
        assertTrue(listOf("AppRoute.Workspace", "section_permissions", "showYiUpdates").all(settings::contains))
        assertTrue(listOf("session.runPageScript(url, source)", "session.inspectPage(null)", "清空输出").all(browser::contains))
    }
}
