package club.asynclab.limboauthebypass;

import club.asynclab.limboauthbypass.BuildConstants
import com.google.common.collect.ConcurrentHashMultiset
import com.google.inject.Inject
import com.velocitypowered.api.event.Subscribe
import com.velocitypowered.api.event.connection.DisconnectEvent
import com.velocitypowered.api.event.connection.PreLoginEvent
import com.velocitypowered.api.event.proxy.ProxyInitializeEvent
import com.velocitypowered.api.event.proxy.ProxyReloadEvent
import com.velocitypowered.api.plugin.Plugin
import com.velocitypowered.api.plugin.PluginContainer
import com.velocitypowered.api.plugin.annotation.DataDirectory
import com.velocitypowered.api.proxy.ProxyServer
import net.elytrium.limboapi.api.LimboFactory
import net.elytrium.limboauth.LimboAuth
import net.elytrium.limboauth.event.PreAuthorizationEvent
import net.elytrium.limboauth.event.PreEvent
import net.elytrium.limboauth.event.PreRegisterEvent
import net.elytrium.limboauth.event.TaskEvent
import org.slf4j.Logger
import java.nio.file.Path

@Plugin(
    id = "limboauthebypass", name = "LimboAuthBypass", version = BuildConstants.VERSION
)
class LimboAuthBypass @Inject constructor(
    val logger: Logger,
    val server: ProxyServer,
    @param:DataDirectory val dataDirectory: Path,
) {
    val config = Config(this)

    lateinit var limboapi: LimboFactory
    lateinit var limboAuth: LimboAuth
    lateinit var settings: Settings

    lateinit var bypassSet: ConcurrentHashMultiset<String>

    private fun init() {
        this.config.loadConfiguration("config.yml")
        this.settings = Settings(this.config)
        this.bypassSet = ConcurrentHashMultiset.create()
        Commands(this).init()
    }

    @Subscribe
    fun onProxyInitialization(event: ProxyInitializeEvent) {
        this.limboAuth = this.server.pluginManager.getPlugin("limboauth")
            .flatMap(PluginContainer::getInstance)
            .orElseThrow() as LimboAuth
        this.limboapi = this.server.pluginManager.getPlugin("limboapi")
            .flatMap(PluginContainer::getInstance)
            .orElseThrow() as LimboFactory
        this.init()
        this.logger.info("Loaded!")
    }

    @Subscribe(priority = Short.MAX_VALUE)
    fun onPreLogin(event: PreLoginEvent) {
        event.connection.virtualHost.ifPresent {
            it.hostString.takeIf(this.settings.HOSTS::contains)?.let { host ->
                this.bypassSet.add(event.username)
            }
        }
    }

    @Subscribe
    fun onPreRegister(event: PreRegisterEvent) {
        event.player.username.takeIf(this.bypassSet::remove)?.let { this.bypass(event) }
    }

    @Subscribe
    fun onAuthorization(event: PreAuthorizationEvent) {
        event.player.username.takeIf(this.bypassSet::remove)?.let { this.bypass(event) }
    }

    @Subscribe
    fun onDisconnect(event: DisconnectEvent) {
        this.bypassSet.remove(event.player.username)
    }

    @Subscribe
    fun onProxyReload(event: ProxyReloadEvent) = this.reload()

    fun bypass(event: PreEvent) {
        event.result = TaskEvent.Result.WAIT
        this.limboapi.passLoginLimbo(event.player)

    }

    fun reload() {
        this.init()
        this.logger.info("Reloaded!")
    }
}
