package club.asynclab.limboauthebypass

import com.mojang.brigadier.Command
import com.mojang.brigadier.context.CommandContext
import com.velocitypowered.api.command.BrigadierCommand
import com.velocitypowered.api.command.CommandManager
import com.velocitypowered.api.command.CommandSource
import com.velocitypowered.api.proxy.Player
import net.kyori.adventure.text.Component


class Commands(private val plugin: LimboAuthBypass) {

    fun init() {
        val commandManager: CommandManager = this.plugin.server.commandManager
        val mainNode = BrigadierCommand.literalArgumentBuilder("limboauthbypass")
            .then(
                BrigadierCommand.literalArgumentBuilder("reload")
                    .executes(::execute)
                    .requires { source -> source.hasPermission("limboauthbypass.reload") }
            )
            .build()

        commandManager.register(
            commandManager.metaBuilder("limboauthbypass")
                .plugin(this.plugin)
                .build(), BrigadierCommand(mainNode)
        )
    }

    private fun execute(ctx: CommandContext<CommandSource>): Int {
        val source = ctx.source

        this.plugin.reload()

        if (source is Player) {
            source.sendMessage(Component.text("Reloaded LimboAuthBypass"))
        }

        return Command.SINGLE_SUCCESS
    }
}