package dev.kimchi64.kimchiCore.domain.world

import java.io.IOException
import java.nio.file.Files
import java.nio.file.Path
import java.time.LocalDateTime
import java.time.format.DateTimeParseException
import java.util.logging.Logger

/**
 * 資源ワールドのリセット状態をファイルで管理するクラス
 *
 * 予約ファイルは，起動前に実行される `server-setup/shigen-reset.sh` が読み取る．
 */
class ResetStateStore(
    private val directory: Path,
    private val logger: Logger,
) {
    private val lastResetFile = directory.resolve("shigen-last-reset.txt")
    private val pendingFile = directory.resolve("shigen-reset-pending")

    /**
     * 最後にリセットした日時を読み込む
     *
     * 記録がない場合は [now] を記録して返すため，導入直後にリセットは行われない．
     */
    fun loadLastReset(now: LocalDateTime): LocalDateTime {
        try {
            if (Files.exists(lastResetFile)) return LocalDateTime.parse(Files.readString(lastResetFile).trim())
        } catch (e: IOException) {
            logger.warning("Could not read the last reset time: ${e.message}")
        } catch (e: DateTimeParseException) {
            logger.warning("The last reset time is malformed: ${e.message}")
        }

        write(lastResetFile, now)
        return now
    }

    /**
     * 予約したリセットがまだ実行されていないか
     */
    fun isResetPending(): Boolean = Files.exists(pendingFile)

    /**
     * 次回起動時のリセットを予約する
     *
     * @return 予約できた場合は true
     */
    fun requestReset(now: LocalDateTime): Boolean = write(pendingFile, now) && recordReset(now)

    /**
     * リセットした日時を記録する
     */
    fun recordReset(now: LocalDateTime): Boolean = write(lastResetFile, now)

    private fun write(
        file: Path,
        time: LocalDateTime,
    ): Boolean =
        try {
            Files.createDirectories(directory)
            Files.writeString(file, time.toString())
            true
        } catch (e: IOException) {
            logger.severe("Could not write ${file.fileName}: ${e.message}")
            false
        }
}
