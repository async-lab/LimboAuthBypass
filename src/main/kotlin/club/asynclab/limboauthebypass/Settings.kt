package club.asynclab.limboauthebypass

class Settings(private val config: Config) {
    private val rootConfig = this.config.getRootNode("config.yml")!!

    val HOSTS = this.rootConfig.node("hosts").getList(String::class.java) ?: listOf()
}