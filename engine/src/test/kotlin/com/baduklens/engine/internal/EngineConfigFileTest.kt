package com.baduklens.engine.internal

import com.baduklens.engine.EngineOptions
import java.nio.file.Files
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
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
        val text = EngineConfigFile.text(searchThreads = 3, homeDirectory = "/data/x/home", boardSize = 13)

        assertTrue(text, "reportAnalysisWinratesAs = BLACK\n" in text)
        assertTrue(text, "numSearchThreadsPerAnalysisThread = 3\n" in text)
        assertTrue(text, "homeDataDir = /data/x/home\n" in text)
        assertTrue(text, "maxBoardSizeForNNBuffer = 13\n" in text)
        assertTrue("no indentation left over", text.lines().none { it.startsWith(" ") })
    }

    @Test
    fun `the board size of a start is read back from its file`() {
        val directory = Files.createTempDirectory("engine-config").toFile()
        try {
            assertNull("no start yet", EngineConfigFile.lastBoardSize(directory))

            EngineConfigFile.write(directory, EngineOptions(), boardSize = 9)
            assertEquals(9, EngineConfigFile.lastBoardSize(directory))

            EngineConfigFile.write(directory, EngineOptions(), boardSize = 19)
            assertEquals(19, EngineConfigFile.lastBoardSize(directory))
        } finally {
            directory.deleteRecursively()
        }
    }

    @Test
    fun `a file without a readable board size gives none`() {
        assertNull(EngineConfigFile.boardSizeIn(""))
        assertNull(EngineConfigFile.boardSizeIn("nnRandomize = true\n"))
        assertNull(EngineConfigFile.boardSizeIn("maxBoardSizeForNNBuffer = big\n"))
        assertNull("a comment that names the key is not the setting", EngineConfigFile.boardSizeIn("# maxBoardSizeForNNBuffer = 9\n"))
    }
}
