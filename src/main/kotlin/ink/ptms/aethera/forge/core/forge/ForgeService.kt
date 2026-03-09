package ink.ptms.aethera.forge.core.forge

import ink.ptms.aethera.forge.AetheraForge
import ink.ptms.aethera.forge.api.ForgeAPI.ForgeResult
import ink.ptms.aethera.forge.core.ForgeConfig
import org.bukkit.Material
import org.bukkit.entity.Player
import org.bukkit.inventory.ItemStack
import taboolib.common.platform.function.info
import think.rpgitems.api.ItemEditSession
import think.rpgitems.api.RPGItemsAPI
import think.rpgitems.api.domain.AttributesDomainEditor

/**
 * 锻造系统（词条重洗）
 *
 * 流程：
 * 1. 检查物品是否有 forge_attr domain
 * 2. 消耗锻造材料（锁定词条额外消耗）
 * 3. 对非锁定词条执行 reroll
 * 4. 写入新的 forge_attr entries
 * 5. validate + commit
 *
 * 参考 RPGItems 二开文档的锻造示例
 */
object ForgeService {

    fun forge(player: Player, stack: ItemStack, lockKeys: Set<String>): ForgeResult {
        val session: ItemEditSession = RPGItemsAPI.edit(player, stack)
        if (!session.isValid) {
            return ForgeResult(false, message = "§c该物品不是有效的 RPGItem")
        }

        // 检查锁定数量
        if (lockKeys.size > ForgeConfig.forgeMaxLocks) {
            return ForgeResult(false, message = "§c最多锁定 ${ForgeConfig.forgeMaxLocks} 条词条")
        }

        // 计算消耗
        val baseCost = ForgeConfig.forgeBaseCost
        val lockCost = (lockKeys.size * baseCost * ForgeConfig.forgeLockMultiplier).toInt()
        val totalCost = baseCost + lockCost
        val costMat = Material.EMERALD

        if (!consumeItem(player, costMat, totalCost)) {
            return ForgeResult(false, message = "§c材料不足: 需要 ${totalCost}x 绿宝石 (基础${baseCost} + 锁定${lockCost})")
        }

        try {
            val editor: AttributesDomainEditor = session.data()
                .domains()
                .use("forge_attr", AttributesDomainEditor::class.java)

            // 获取可锻造词条列表（从 forge.yml 配置）
            val forgeNodes = getForgeNodeIds()
            val rerolled = mutableSetOf<String>()

            for (nodeId in forgeNodes) {
                if (lockKeys.contains(nodeId)) {
                    continue // 锁定的跳过
                }
                // 重掷随机节点
                session.data().random().reroll(nodeId)
                // 写入新值
                val label = getNodeLabel(nodeId)
                editor.putEntry(nodeId, label, mapRef(nodeId))
                rerolled.add(nodeId)
            }

            // 校验 + 提交
            val errors = session.validate()
            if (errors.isNotEmpty()) {
                giveItem(player, costMat, totalCost)
                return ForgeResult(false, message = "§c校验失败: ${errors.joinToString()}")
            }

            if (!session.commit()) {
                giveItem(player, costMat, totalCost)
                return ForgeResult(false, message = "§c提交失败")
            }

            return ForgeResult(
                success = true,
                rerolledKeys = rerolled,
                lockedKeys = lockKeys,
                message = "§a锻造成功！重洗 ${rerolled.size} 条词条，锁定 ${lockKeys.size} 条"
            )

        } catch (e: Exception) {
            giveItem(player, costMat, totalCost)
            info("[AetheraForge] 锻造异常: ${e.message}")
            return ForgeResult(false, message = "§c锻造过程异常: ${e.message}")
        }
    }

    /**
     * 获取锻造词条 node ID 列表
     */
    private fun getForgeNodeIds(): List<String> {
        val conf = AetheraForge.forgeConf
        return conf.getStringList("forge-nodes").ifEmpty {
            listOf("forge_atk_bonus", "forge_crit_bonus", "forge_lifesteal_bonus")
        }
    }

    /**
     * 获取词条显示标签
     */
    private fun getNodeLabel(nodeId: String): String {
        val conf = AetheraForge.forgeConf
        return conf.getString("node-labels.$nodeId", "§d锻造词条") ?: "§d锻造词条"
    }

    private fun mapRef(nodeId: String): Map<String, Any> {
        return linkedMapOf("ref" to nodeId)
    }

    private fun consumeItem(player: Player, material: Material, amount: Int): Boolean {
        val inv = player.inventory
        var remaining = amount
        for (i in 0 until inv.size) {
            val slot = inv.getItem(i) ?: continue
            if (slot.type == material) {
                if (slot.amount >= remaining) {
                    slot.amount -= remaining
                    return true
                } else {
                    remaining -= slot.amount
                    slot.amount = 0
                }
            }
        }
        return false
    }

    private fun giveItem(player: Player, material: Material, amount: Int) {
        val stack = ItemStack(material, amount)
        val leftover = player.inventory.addItem(stack)
        leftover.values.forEach { player.world.dropItem(player.location, it) }
    }
}
