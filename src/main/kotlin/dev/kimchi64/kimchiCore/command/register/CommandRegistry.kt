package dev.kimchi64.kimchiCore.command.register

import com.mojang.brigadier.arguments.StringArgumentType
import com.mojang.brigadier.builder.LiteralArgumentBuilder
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
private const val ARGUMENTS = "args"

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
    internal fun buildLiteral(kimchiCommand: KimchiCommand): LiteralArgumentBuilder<CommandSourceStack> {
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
                executeCommand(kimchiCommand, ctx.source, emptyList())
            }

        literal =
            literal.then(
                Commands
                    .argument(ARGUMENTS, StringArgumentType.greedyString())
                    .suggests { ctx, builder ->
                        val args = builder.remaining.split(" ")
                        val currentArg = args.lastOrNull() ?: ""

                        val suggestionContext =
                            SuggestionContext(
                                source = ctx.source,
                                input = ctx.input,
                                args = args,
                                currentArg = currentArg,
                            )

                        // The greedy argument spans every word, so without the offset a suggestion would replace all of them.
                        val lastWord = builder.createOffset(builder.input.length - currentArg.length)
                        kimchiCommand.suggest(suggestionContext).forEach { lastWord.suggest(it) }
                        lastWord.buildFuture()
                    }.executes { ctx ->
                        executeCommand(kimchiCommand, ctx.source, StringArgumentType.getString(ctx, ARGUMENTS).split(" "))
                    },
            )

        return literal
    }

    /**
     * 実際のコマンドを Paper で実行する処理．
     *
     * @param kimchiCommand コマンドを実装した [KimchiCommand] の継承クラス
     * @param source コマンドの実行元
     * @param args サブコマンド名を除いた引数
     * @return コマンドの結果．成功 - [COMMAND_SUCCESS], 失敗 - [COMMAND_FAILURE]
     */
    private fun executeCommand(
        kimchiCommand: KimchiCommand,
        source: CommandSourceStack,
        args: List<String>,
    ): Int {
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

        val context =
            KimchiCommandContext(
                source = source,
                args = args.toTypedArray(),
            )

        val result = kimchiCommand.execute(context)
        handleResult(result, sender)

        return COMMAND_SUCCESS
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
