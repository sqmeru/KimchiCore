package dev.kimchi64.kimchiCore.domain.world

import java.io.ByteArrayOutputStream
import java.io.IOException
import java.nio.ByteBuffer
import java.nio.file.Files
import java.nio.file.Path
import java.util.logging.Logger
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream

private const val GENERATION_SETTINGS = "data/minecraft/world_gen_settings.dat"
private const val LEVEL_OVERRIDES = "data/paper/level_overrides.dat"

private const val NBT_BYTE = 1
private const val NBT_LONG = 4

/**
 * 次のリセットで使う，シードを差し替えたワールドの設定を用意するクラス
 *
 * 用意したファイルは，起動前に実行される `server-setup/shigen-reset.sh` が各ワールドに配置する．
 */
class ResourceSeedStore(
    pluginDirectory: Path,
    private val logger: Logger,
) {
    private val directory = pluginDirectory.resolve("shigen-seeds")

    /**
     * 各ワールドの設定を，[seed] で新しく生成される状態にして書き出す
     *
     * 用意できなかったワールドは，生活ワールドと同じシードで再生成される．
     *
     * @param worlds ディメンションの名前とワールドのディレクトリ
     */
    fun prepare(
        worlds: Map<String, Path>,
        seed: Long,
    ) {
        worlds.forEach { (name, world) ->
            try {
                val prepared = directory.resolve(name)
                Files.deleteIfExists(prepared.resolve(GENERATION_SETTINGS))
                rewrite(world, prepared, LEVEL_OVERRIDES) { it.withSpawnReselected() }
                // Written last because the script takes its presence as "everything is ready".
                rewrite(world, prepared, GENERATION_SETTINGS) { it.withSeed(seed) }
            } catch (e: IOException) {
                logger.warning("Could not prepare a new seed for $name, so its terrain will not change: $e")
            }
        }
    }

    private fun rewrite(
        source: Path,
        target: Path,
        file: String,
        transform: (ByteArray) -> ByteArray,
    ) {
        val content = transform(Files.readAllBytes(source.resolve(file)))
        Files.createDirectories(target.resolve(file).parent)
        Files.write(target.resolve(file), content)
    }
}

/**
 * ワールド生成設定のシードを差し替える
 */
internal fun ByteArray.withSeed(seed: Long): ByteArray =
    replaceNbtValue(NBT_LONG, "seed", ByteBuffer.allocate(Long.SIZE_BYTES).putLong(seed).array())

/**
 * スポーン地点を未決定に戻し，次の起動時に新しい地形から選び直させる
 */
internal fun ByteArray.withSpawnReselected(): ByteArray = replaceNbtValue(NBT_BYTE, "initialized", byteArrayOf(0))

/**
 * gzip 圧縮された NBT の，固定長の値を差し替える
 *
 * @throws IOException 該当するタグが 1 つに定まらない場合
 */
private fun ByteArray.replaceNbtValue(
    type: Int,
    name: String,
    value: ByteArray,
): ByteArray {
    val nbt = GZIPInputStream(inputStream()).use { it.readBytes() }
    val header = byteArrayOf(type.toByte(), 0, name.length.toByte()) + name.toByteArray()
    val matches = (0..nbt.size - header.size - value.size).filter { at -> header.indices.all { nbt[at + it] == header[it] } }
    val match = matches.singleOrNull() ?: throw IOException("expected exactly one '$name' tag, found ${matches.size}")

    value.copyInto(nbt, match + header.size)
    return ByteArrayOutputStream().also { out -> GZIPOutputStream(out).use { it.write(nbt) } }.toByteArray()
}
