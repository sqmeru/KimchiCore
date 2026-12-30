package dev.kimchi64.kimchiCore.domain.world

import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path
import java.time.LocalDateTime
import java.util.logging.Logger
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ResetStateStoreTest {
    @TempDir
    lateinit var directory: Path

    private val logger = Logger.getAnonymousLogger().apply { useParentHandlers = false }
    private val now = LocalDateTime.of(2027, 1, 4, 4, 0)

    @Test
    fun `the first run counts as a reset so the world is not wiped on install`() {
        val store = ResetStateStore(directory, logger)
        assertEquals(now, store.loadLastReset(now))
        assertEquals(now, store.loadLastReset(now.plusDays(3)))
    }

    @Test
    fun `requesting a reset leaves a flag for the pre-start script`() {
        val store = ResetStateStore(directory, logger)
        assertTrue(store.requestReset(now))
        assertTrue(Files.exists(directory.resolve("shigen-reset-pending")))
        assertEquals(now, store.loadLastReset(now.plusDays(1)))
    }

    @Test
    fun `a reset that could not be flagged is not recorded as done`() {
        val file = Files.createFile(directory.resolve("not-a-directory"))
        assertFalse(ResetStateStore(file, logger).requestReset(now))
    }
}
