package ink.ptms.aethera.forge.api

import org.bukkit.entity.Player
import org.bukkit.inventory.ItemStack

/**
 * 锻造系统 API 接口
 * 
 * 所有操作均通过 RPGItems 的 ItemEditSession 完成
 * 不直接操作 PDC / lore
 */
interface ForgeAPI {

    /**
     * 鉴定结果
     */
    data class IdentifyResult(
        val success: Boolean,
        val affixes: List<String> = emptyList(),
        val message: String = ""
    )

    /**
     * 强化结果
     */
    data class EnhanceResult(
        val success: Boolean,
        val newLevel: Int = 0,
        val degraded: Boolean = false,
        val destroyed: Boolean = false,
        val message: String = ""
    )

    /**
     * 锻造结果
     */
    data class ForgeResult(
        val success: Boolean,
        val rerolledKeys: Set<String> = emptySet(),
        val lockedKeys: Set<String> = emptySet(),
        val message: String = ""
    )

    /**
     * 鉴定物品
     * 将 identify_attr 从 [待鉴定] 改为真实词条
     *
     * @param player 执行者
     * @param stack 目标物品
     * @return 鉴定结果
     */
    fun identify(player: Player, stack: ItemStack): IdentifyResult

    /**
     * 强化物品
     * 修改 enhance_attr 的强化等级和附加属性
     *
     * @param player 执行者
     * @param stack 目标物品
     * @param useProtectStone 是否使用保护石
     * @return 强化结果
     */
    fun enhance(player: Player, stack: ItemStack, useProtectStone: Boolean = false): EnhanceResult

    /**
     * 锻造物品（重洗词条）
     * 对 forge_attr 的非锁定词条进行重掷
     *
     * @param player 执行者
     * @param stack 目标物品
     * @param lockKeys 要锁定的词条 key
     * @return 锻造结果
     */
    fun forge(player: Player, stack: ItemStack, lockKeys: Set<String> = emptySet()): ForgeResult

    /**
     * 查询物品的强化等级
     */
    fun getEnhanceLevel(stack: ItemStack): Int

    /**
     * 查询物品是否已鉴定
     */
    fun isIdentified(stack: ItemStack): Boolean
}
