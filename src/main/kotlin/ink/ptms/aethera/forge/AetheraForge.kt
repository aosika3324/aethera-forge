package ink.ptms.aethera.forge

import ink.ptms.aethera.forge.core.ForgeConfig
import taboolib.common.platform.Plugin
import taboolib.common.platform.function.console
import taboolib.common.platform.function.pluginVersion
import taboolib.common.util.unsafeLazy
import taboolib.module.configuration.Config
import taboolib.module.configuration.Configuration
import taboolib.platform.BukkitPlugin

/**
 * 艾瑟拉锻造系统 — RPGItems 附属插件
 *
 * 功能：鉴定 / 强化 / 锻造
 * 框架：TabooLib 6.2
 * 依赖：RPGItems (硬), AttributePlus (软)
 *
 * 设计原则：
 * - 所有数据操作走 ItemEditSession，不直改 PDC/lore
 * - 属性数据写入 domains，由 layout 渲染
 * - 强化/鉴定/锻造拆成独立 domain（base_attr / identify_attr / enhance_attr / forge_attr）
 */
object AetheraForge : Plugin() {

    @Config("config.yml", autoReload = true)
    lateinit var conf: Configuration
        private set

    @Config("identify.yml", autoReload = true)
    lateinit var identifyConf: Configuration
        private set

    @Config("enhance.yml", autoReload = true)
    lateinit var enhanceConf: Configuration
        private set

    @Config("forge.yml", autoReload = true)
    lateinit var forgeConf: Configuration
        private set

    val plugin by unsafeLazy {
        BukkitPlugin.getInstance()
    }

    /** RPGItems 是否可用 */
    var rpgItemsAvailable = false
        private set

    /** AttributePlus 是否可用 */
    var attributePlusAvailable = false
        private set

    override fun onEnable() {
        // 检测依赖
        rpgItemsAvailable = try {
            Class.forName("think.rpgitems.api.RPGItemsAPI")
            true
        } catch (_: ClassNotFoundException) { false }

        attributePlusAvailable = try {
            Class.forName("org.serverct.ersha.api.AttributeAPI")
            true
        } catch (_: ClassNotFoundException) { false }

        ForgeConfig.reload()
        console().sendMessage("§a[AetheraForge] v$pluginVersion 已启用 | RPGItems=${rpgItemsAvailable} | AP=${attributePlusAvailable}")
    }

    override fun onDisable() {
        console().sendMessage("§c[AetheraForge] 已卸载")
    }
}
