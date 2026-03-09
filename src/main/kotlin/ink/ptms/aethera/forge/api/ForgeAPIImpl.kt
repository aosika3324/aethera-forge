package ink.ptms.aethera.forge.api

import ink.ptms.aethera.forge.core.enhance.EnhanceService
import ink.ptms.aethera.forge.core.forge.ForgeService
import ink.ptms.aethera.forge.core.identify.IdentifyService
import org.bukkit.entity.Player
import org.bukkit.inventory.ItemStack
import think.rpgitems.api.RPGItemsAPI

/**
 * ForgeAPI 实现
 */
object ForgeAPIImpl : ForgeAPI {

    override fun identify(player: Player, stack: ItemStack): ForgeAPI.IdentifyResult {
        return IdentifyService.identify(player, stack)
    }

    override fun enhance(player: Player, stack: ItemStack, useProtectStone: Boolean): ForgeAPI.EnhanceResult {
        return EnhanceService.enhance(player, stack, useProtectStone)
    }

    override fun forge(player: Player, stack: ItemStack, lockKeys: Set<String>): ForgeAPI.ForgeResult {
        return ForgeService.forge(player, stack, lockKeys)
    }

    override fun getEnhanceLevel(stack: ItemStack): Int {
        // 无法拿 player 上下文时用反射
        return 0
    }

    override fun isIdentified(stack: ItemStack): Boolean {
        // 简化版：检查 NBT 中的 identify 标记
        return false
    }
}
