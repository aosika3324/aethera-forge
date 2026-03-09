package ink.ptms.aethera.forge.module.command

import ink.ptms.aethera.forge.AetheraForge
import ink.ptms.aethera.forge.core.ForgeConfig
import ink.ptms.aethera.forge.core.enhance.EnhanceService
import ink.ptms.aethera.forge.core.forge.ForgeService
import ink.ptms.aethera.forge.core.identify.IdentifyService
import org.bukkit.entity.Player
import taboolib.common.platform.command.CommandBody
import taboolib.common.platform.command.CommandHeader
import taboolib.common.platform.command.mainCommand
import taboolib.common.platform.command.subCommand
import taboolib.expansion.createHelper

/**
 * /aforge 命令
 *
 * /aforge identify     — 鉴定手持物品
 * /aforge enhance      — 强化手持物品
 * /aforge enhance protect — 使用保护石强化
 * /aforge forge [lock1,lock2] — 锻造手持物品（可选锁定词条）
 * /aforge info         — 查看手持物品信息
 * /aforge reload       — 重载配置
 */
@CommandHeader(
    name = "aforge",
    aliases = ["aetherforge", "af"],
    permission = "aethera.forge.use"
)
object CommandForge {

    @CommandBody
    val main = mainCommand { createHelper() }

    @CommandBody
    val identify = subCommand {
        execute<Player> { player, _, _ ->
            val stack = player.inventory.itemInMainHand
            if (stack.type.isAir) {
                player.sendMessage("§c请手持一件 RPGItems 装备")
                return@execute
            }

            player.sendMessage("§e正在鉴定...")
            val result = IdentifyService.identify(player, stack)
            player.sendMessage(result.message)

            if (result.success) {
                // 播放音效
                player.playSound(player.location, "entity.player.levelup", 1f, 1.2f)
            } else {
                player.playSound(player.location, "entity.villager.no", 1f, 1f)
            }
        }
    }

    @CommandBody
    val enhance = subCommand {
        dynamic("protect", optional = true) {
            execute<Player> { player, _, arg ->
                val useProtect = arg.equals("protect", ignoreCase = true)
                doEnhance(player, useProtect)
            }
        }
        execute<Player> { player, _, _ ->
            doEnhance(player, false)
        }
    }

    @CommandBody
    val forge = subCommand {
        dynamic("locks", optional = true) {
            execute<Player> { player, _, arg ->
                val lockKeys = if (arg.isNotBlank()) arg.split(",").toSet() else emptySet()
                doForge(player, lockKeys)
            }
        }
        execute<Player> { player, _, _ ->
            doForge(player, emptySet())
        }
    }

    @CommandBody(permission = "aethera.forge.info")
    val info = subCommand {
        execute<Player> { player, _, _ ->
            val stack = player.inventory.itemInMainHand
            if (stack.type.isAir) {
                player.sendMessage("§c请手持一件 RPGItems 装备")
                return@execute
            }

            val identified = IdentifyService.isIdentified(player, stack)
            val level = EnhanceService.readEnhanceLevelFromStack(player, stack)

            player.sendMessage("§6=== 装备信息 ===")
            player.sendMessage("§7鉴定状态: ${if (identified) "§a已鉴定" else "§e待鉴定"}")
            player.sendMessage("§7强化等级: §b+$level")
            player.sendMessage("§6===============")
        }
    }

    @CommandBody(permission = "aethera.forge.admin")
    val reload = subCommand {
        execute<Player> { player, _, _ ->
            AetheraForge.conf.reload()
            AetheraForge.identifyConf.reload()
            AetheraForge.enhanceConf.reload()
            AetheraForge.forgeConf.reload()
            ForgeConfig.reload()
            player.sendMessage("§a[AetheraForge] 配置已重载")
        }
    }

    private fun doEnhance(player: Player, useProtect: Boolean) {
        val stack = player.inventory.itemInMainHand
        if (stack.type.isAir) {
            player.sendMessage("§c请手持一件 RPGItems 装备")
            return
        }

        player.sendMessage("§e正在强化${if (useProtect) " (使用保护石)" else ""}...")
        val result = EnhanceService.enhance(player, stack, useProtect)
        player.sendMessage(result.message)

        when {
            result.success -> player.playSound(player.location, "entity.player.levelup", 1f, 1.5f)
            result.destroyed -> player.playSound(player.location, "entity.item.break", 1f, 0.8f)
            result.degraded -> player.playSound(player.location, "entity.villager.hurt", 1f, 1f)
            else -> player.playSound(player.location, "entity.villager.no", 1f, 1f)
        }
    }

    private fun doForge(player: Player, lockKeys: Set<String>) {
        val stack = player.inventory.itemInMainHand
        if (stack.type.isAir) {
            player.sendMessage("§c请手持一件 RPGItems 装备")
            return
        }

        player.sendMessage("§e正在锻造${if (lockKeys.isNotEmpty()) " (锁定: ${lockKeys.joinToString()})" else ""}...")
        val result = ForgeService.forge(player, stack, lockKeys)
        player.sendMessage(result.message)

        if (result.success) {
            player.playSound(player.location, "block.anvil.use", 1f, 1f)
        } else {
            player.playSound(player.location, "entity.villager.no", 1f, 1f)
        }
    }
}
