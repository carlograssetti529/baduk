package com.baduklens.engine.internal

import com.baduklens.engine.EngineOptions
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EngineConfigFileTest {

    @Test
    fun `the user's thread count wins`() {
        assertEquals(6, EngineConfigFile.searchThreads(EngineOptions(searchThreads = 6), cpuCores = 8))
    }

    @Test
    fun `the automatic thread count follows the CPU but stays small`() {
        assertEquals(2, EngineConfigFile.searchThreads(EngineOptions(), cpuCores = 2))
        assertEquals(4, EngineConfigFile.searchThreads(EngineOptions(), cpuCores = 8))
        assertEquals(1, EngineConfigFile.searchThreads(EngineOptions(), cpuCores = 0))
    }

    @Test
    fun `the config has what the app relies on`() {
        val text = EngineConfigFile.text(searchThreads = 3, homeDirectory = "/data/x/home")

        assertTrue(text, "reportAnalysisWinratesAs = BLACK\n" in text)
        assertTrue(text, "numSearchThreadsPerAnalysisThread = 3\n" in text)
        assertTrue(text, "homeDataDir = /data/x/home\n" in text)
        assertTrue("no indentation left over", text.lines().none { it.startsWith(" ") })
    }
}
