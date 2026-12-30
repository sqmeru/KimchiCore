package dev.kimchi64.kimchiCore.command.register

import com.mojang.brigadier.arguments.StringArgumentType
import com.mojang.brigadier.builder.LiteralArgumentBuilder
import com.mojang.brigadier.context.CommandContext
import dev.kimchi64.kimchiCore.command.KimchiCommand
import dev.kimchi64.kimchiCore.command.annotation.CommandPermission
import dev.kimchi64.kimchiCore.command.annotation.PlayerOnlyCommand
import dev.kimchi64.kimchiCore.component.message.errorMessage
import dev.kimchi64.kimchiCore.component.message.infoMessage
import io.papermc.paper.command.brigadier.CommandSourceStack
import io.papermc.paper.command.brigadier.Commands
import io.papermc.paper.plugin.lifecycle.event.LifecycleEventManager
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents
import org.bukkit.command.CommandSender
import org.bukkit.entity.Player
import org.bukkit.plugin.Plugin
import org.bukkit.plugin.java.JavaPlugin

private const val COMMAND_SUCCESS = 1
private const val COMMAND_FAILURE = 0

/**
 * コマンドの登録処理を司るクラス．
 *
 * このクラスは [KimchiCommand] の継承クラスを [mutableListOf] で受け取り，それを [LifecycleEvents] で登録する．
 */
class CommandRegistry(
    // NOTE: `plugin` は必要なので触らない. IDE が never used と推論してしまっているがこれは誤り
    private val plugin: JavaPlugin,
) {
    private val kimchiCommands = mutableListOf<KimchiCommand>()

    /**
     * コマンド [KimchiCommand] を [CommandRegistry] の [kimchiCommands] に登録する．
     *
     * @return [CommandRegistry]
     */
    fun register(kimchiCommand: KimchiCommand): CommandRegistry {
        kimchiCommands.add(kimchiCommand)
        return this
    }

    /**
     * [LifecycleEventManager] を Paper サーバーに登録する，
     *
     * @param lifecycleManager [Plugin] をもつ [LifecycleEventManager]
     */
    fun registerAll(lifecycleManager: LifecycleEventManager<Plugin>) {
        lifecycleManager.registerEventHandler(LifecycleEvents.COMMANDS) { event ->
            val registrar = event.registrar()
            kimchiCommands.forEach { command ->
                val literal = buildLiteral(command)
                registrar.register(literal.build(), command.description, command.aliases)
            }
        }
    }

    /**
     * 実際のコマンドのコンテキストを Paper 側の情報を照らし合わせて [LiteralArgumentBuilder] を生成する．
     *
     * [CommandPermission] の権限チェックもここで行われる．
     *
     * @param kimchiCommand コマンドを実装した [KimchiCommand] の継承クラス
     */
    private fun buildLiteral(kimchiCommand: KimchiCommand): LiteralArgumentBuilder<CommandSourceStack> {
        var literal = Commands.literal(kimchiCommand.name)

        kimchiCommand::class
            .annotations
            .filterIsInstance<CommandPermission>()
            .firstOrNull()
            ?.let { annotation ->
                val permission = checkNotNull(annotation.value.objectInstance) { "${annotation.value} must be an object" }
                literal =
                    literal.requires { source ->
                        source.sender.hasPermission(permission.node)
                    }
            }

        kimchiCommand.subcommands.forEach { subcommand ->
            literal = literal.then(buildLiteral(subcommand))
        }

        literal =
            literal.executes { ctx ->
                executeCommand(kimchiCommand, ctx)
            }

        literal =
            literal.then(
                Commands
                    .argument("args", StringArgumentType.greedyString())
                    .suggests { ctx, builder ->
                        val input = ctx.input
                        val parts = input.removePrefix("/").split(" ")
                        val commandDepth = countCommandDepth(kimchiCommand, parts)
                        val args = parts.drop(commandDepth)
                        val currentArg = args.lastOrNull() ?: ""

                        val suggestionContext =
                            SuggestionContext(
                                source = ctx.source,
                                input = input,
                                args = args,
                                currentArg = currentArg,
                            )

                        val suggestions = kimchiCommand.suggest(suggestionContext)
                        suggestions.forEach { suggestion ->
                            builder.suggest(suggestion)
                        }

                        builder.buildFuture()
                    }.executes { ctx ->
                        executeCommand(kimchiCommand, ctx)
                    },
            )

        return literal
    }

    /**
     * 実際のコマンドを Paper で実行する処理．
     *
     * @param kimchiCommand コマンドを実装した [KimchiCommand] の継承クラス
     * @param ctx コマンドのコンテキスト情報を持つ [CommandContext]
     * @return コマンドの結果．成功 - [COMMAND_SUCCESS], 失敗 - [COMMAND_FAILURE]
     */
    private fun executeCommand(
        kimchiCommand: KimchiCommand,
        ctx: CommandContext<CommandSourceStack>,
    ): Int {
        val source = ctx.source
        val sender = source.sender

        val isPlayerOnly =
            kimchiCommand::class
                .annotations
                .filterIsInstance<PlayerOnlyCommand>()
                .isNotEmpty()

        if (isPlayerOnly && sender !is Player) {
            sender.sendMessage(
                "このコマンドはプレイヤーのみ実行できます".errorMessage(),
            )
            return COMMAND_FAILURE
        }

        val input = ctx.input
        val parts = input.removePrefix("/").split(" ")

        val commandDepth = countCommandDepth(kimchiCommand, parts)
        val args = parts.drop(commandDepth).toTypedArray()

        val context =
            KimchiCommandContext(
                source = source,
                args = args,
            )

        val result = kimchiCommand.execute(context)
        handleResult(result, sender)

        return COMMAND_SUCCESS
    }

    /**
     * コマンドの深さを計算する．
     *
     * 例えば，/money add -> depth = 2, /money -> depth = 1 となる．
     *
     * @param kimchiCommand コマンドを実装した [KimchiCommand] の継承クラス
     * @param parts コマンドの各パーツを持つ配列
     * @return コマンドの深さに対応した数値
     */
    private fun countCommandDepth(
        kimchiCommand: KimchiCommand,
        parts: List<String>,
    ): Int {
        var depth = 1
        var currentSubcommands = kimchiCommand.subcommands
        for (i in 1 until parts.size) {
            val matchingSubcommand = currentSubcommands.find { it.name == parts[i] }
            if (matchingSubcommand != null) {
                depth++
                currentSubcommands = matchingSubcommand.subcommands
            } else {
                break
            }
        }

        return depth
    }

    /**
     * Paper 側に実際に実装する [CommandResult] に合わせたコマンドの各種結果
     *
     * @param result コマンドの各種結果
     * @param sender コマンドの実行者
     */
    private fun handleResult(
        result: CommandResult,
        sender: CommandSender,
    ) {
        when (result) {
            is CommandResult.Success -> {
                result.message?.let { message ->
                    sender.sendMessage(message.infoMessage())
                }
            }
            is CommandResult.Failure.InvalidArgument -> {
                sender.sendMessage("引数が不正です: ${result.usage}".errorMessage())
            }
            is CommandResult.Failure.NoPermission -> {
                sender.sendMessage("権限が不足しています: ${result.permission}".errorMessage())
            }
            is CommandResult.Failure.PlayerOnly -> {
                sender.sendMessage(result.reason.errorMessage())
            }
            is CommandResult.Failure.TargetNotFound -> {
                sender.sendMessage("対象が見つかりません: ${result.target.name}".errorMessage())
            }
            is CommandResult.Failure.ExecutionFailed -> {
                sender.sendMessage("実行に失敗しました: ${result.reason}".errorMessage())
            }
            is CommandResult.Failure.Custom -> {
                sender.sendMessage(result.message.errorMessage())
            }
            else -> {}
        }
    }
}
