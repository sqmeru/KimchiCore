package dev.kimchi64.kimchiCore.domain.world

import org.junit.jupiter.api.io.TempDir
import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import java.io.IOException
import java.nio.file.Files
import java.nio.file.Path
import java.util.logging.Logger
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream
import kotlin.io.path.createDirectories
import kotlin.io.path.exists
import kotlin.io.path.readBytes
import kotlin.io.path.writeBytes
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse

private const val SETTINGS = "data/minecraft/world_gen_settings.dat"
private const val OVERRIDES = "data/paper/level_overrides.dat"

class ResourceSeedStoreTest {
    @TempDir
    lateinit var directory: Path

    private val world by lazy { directory.resolve("world") }
    private val prepared by lazy { directory.resolve("plugin/shigen-seeds/shigen") }
    private val store by lazy {
        ResourceSeedStore(directory.resolve("plugin"), Logger.getAnonymousLogger().apply { useParentHandlers = false })
    }

    @BeforeTest
    fun createWorld() {
        world.resolve("data/minecraft").createDirectories()
        world.resolve("data/paper").createDirectories()
        world.resolve(SETTINGS).writeBytes(zip(settings(1L)))
        world.resolve(OVERRIDES).writeBytes(zip(overrides(initialized = true)))
    }

    @Test
    fun `the prepared world has the new seed and no spawn yet`() {
        store.prepare(mapOf("shigen" to world), -42L)

        assertContentEquals(settings(-42L), unzip(prepared.resolve(SETTINGS).readBytes()))
        assertContentEquals(overrides(initialized = false), unzip(prepared.resolve(OVERRIDES).readBytes()))
    }

    @Test
    fun `the running world is left alone`() {
        store.prepare(mapOf("shigen" to world), 7L)

        assertContentEquals(settings(1L), unzip(world.resolve(SETTINGS).readBytes()))
        assertContentEquals(overrides(initialized = true), unzip(world.resolve(OVERRIDES).readBytes()))
    }

    @Test
    fun `settings without a single seed are refused`() {
        assertFailsWith<IOException> { zip(ByteArray(64)).withSeed(1L) }
        assertFailsWith<IOException> { zip(settings(1L) + settings(2L)).withSeed(1L) }
    }

    @Test
    fun `an earlier seed is not reused when preparing fails`() {
        store.prepare(mapOf("shigen" to world), 7L)
        Files.delete(world.resolve(OVERRIDES))

        store.prepare(mapOf("shigen" to world), 8L)

        assertFalse(prepared.resolve(SETTINGS).exists())
    }

    private fun settings(seed: Long) =
        nbt {
            writeByte(1)
            writeUTF("generate_structures")
            writeByte(1)
            writeByte(4)
            writeUTF("seed")
            writeLong(seed)
        }

    private fun overrides(initialized: Boolean) =
        nbt {
            writeByte(1)
            writeUTF("initialized")
            writeBoolean(initialized)
            writeByte(1)
            writeUTF("hardcore")
            writeByte(1)
        }

    private fun nbt(content: DataOutputStream.() -> Unit): ByteArray =
        ByteArrayOutputStream()
            .also { bytes ->
                DataOutputStream(bytes).run {
                    writeByte(10)
                    writeUTF("")
                    content()
                    writeByte(0)
                }
            }.toByteArray()

    private fun zip(bytes: ByteArray) = ByteArrayOutputStream().also { out -> GZIPOutputStream(out).use { it.write(bytes) } }.toByteArray()

    private fun unzip(bytes: ByteArray) = GZIPInputStream(bytes.inputStream()).use { it.readBytes() }
}
