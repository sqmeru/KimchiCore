package dev.kimchi64.kimchiCore.command.register

import com.mojang.brigadier.CommandDispatcher
import dev.kimchi64.kimchiCore.command.KimchiCommand
import io.mockk.mockk
import io.papermc.paper.command.brigadier.CommandSourceStack
import kotlin.test.Test
import kotlin.test.assertEquals

class CommandRegistryTest {
    private val leaf = RecordingCommand("point", suggestions = listOf("10"))
    private val root = RecordingCommand("warp", listOf(RecordingCommand("add", listOf(leaf))))
    private val dispatcher =
        CommandDispatcher<CommandSourceStack>().apply {
            root.addChild(CommandRegistry(mockk()).buildLiteral(this@CommandRegistryTest.root).build())
        }
    private val source = mockk<CommandSourceStack>(relaxed = true)

    @Test
    fun `a nested subcommand receives only its own arguments`() {
        dispatcher.execute("warp add point Steve 5", source)

        assertEquals(listOf("Steve", "5"), leaf.received)
    }

    @Test
    fun `a subcommand without arguments receives none`() {
        dispatcher.execute("warp add point", source)

        assertEquals(emptyList(), leaf.received)
    }

    @Test
    fun `suggesting a later argument keeps the earlier ones`() {
        val input = "warp add point Steve 1"
        val suggestions = dispatcher.getCompletionSuggestions(dispatcher.parse(input, source)).join()

        assertEquals(listOf("Steve", "1"), leaf.suggestedFor)
        assertEquals(listOf("warp add point Steve 10"), suggestions.list.map { it.apply(input) })
    }

    private class RecordingCommand(
        override val name: String,
        override val subcommands: List<KimchiCommand> = emptyList(),
        private val suggestions: List<String> = emptyList(),
    ) : KimchiCommand {
        override val description = name
        var received: List<String>? = null
        var suggestedFor: List<String>? = null

        override fun execute(context: KimchiCommandContext): CommandResult {
            received = context.args.toList()
            return CommandResult.Silent
        }

        override fun suggest(context: SuggestionContext): List<String> {
            suggestedFor = context.args
            return suggestions
        }
    }
}
