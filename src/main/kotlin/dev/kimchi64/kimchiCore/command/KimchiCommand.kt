package dev.kimchi64.kimchiCore.command

import dev.kimchi64.kimchiCore.command.register.CommandResult
import dev.kimchi64.kimchiCore.command.register.KimchiCommandContext
import dev.kimchi64.kimchiCore.command.register.SuggestionContext

interface KimchiCommand {
    /**
     * コマンドに使用される名前．
     *
     * ここで指定された文字列が実際のコマンドになる．
     */
    val name: String

    /**
     * コマンドの説明．
     *
     * ここで指定された文字列は Paper 側のヘルプメッセージなどに使用される．
     */
    val description: String

    /**
     *　コマンドのエイリアス．
     */
    val aliases: List<String> get() = emptyList()

    /**
     * コマンドのサブコマンド．
     */
    val subcommands: List<KimchiCommand> get() = emptyList()

    /**
     * コマンドの実行内容を実装する関数
     *
     * @param context [KimchiCommandContext] - コマンドのコンテキスト情報
     * @return [CommandResult] - コマンドの実行結果
     */
    fun execute(context: KimchiCommandContext): CommandResult

    /**
     * コマンドのサジェスト内容を実装する関数
     *
     * @param context [SuggestionContext] - サジェストのコンテキスト情報
     * @return サジェスト候補のリスト
     */
    fun suggest(context: SuggestionContext): List<String> = emptyList()
}
