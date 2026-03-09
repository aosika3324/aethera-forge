package ink.ptms.aethera.forge.core.identify

import ink.ptms.aethera.forge.AetheraForge
import ink.ptms.aethera.forge.api.ForgeAPI.IdentifyResult
import ink.ptms.aethera.forge.core.ForgeConfig
import org.bukkit.Material
import org.bukkit.entity.Player
import org.bukkit.inventory.ItemStack
import taboolib.common.platform.function.info
import think.rpgitems.api.ItemEditSession
import think.rpgitems.api.RPGItemsAPI
import think.rpgitems.api.domain.AttributesDomainEditor

/**
 * 鉴定系统
 *
 * 流程：
 * 1. 检查物品是否为 RPGItem
 * 2. 检查 identify_attr 是否为 [待鉴定]
 * 3. 消耗鉴定材料
 * 4. 重掷 identify 相关随机节点
 * 5. 清空占位 lines，写入鉴定词条 entries
 * 6. validate + commit
 */
object IdentifyService {

    fun identify(player: Player, stack: ItemStack): IdentifyResult {
        // 1. 创建编辑会话
        val session: ItemEditSession = RPGItemsAPI.edit(player, stack)
        if (!session.isValid) {
            return IdentifyResult(false, message = "§c该物品不是有效的 RPGItem")
        }

        // 2. 检查是否已鉴定（如果 identify_attr 有 entries 且非占位行则已鉴定）
        val domainRaw = session.data().domains().raw("identify_attr")
        if (domainRaw != null) {
            val entries = domainRaw.get("props.entries")
            if (entries != null && entries.toString() != "[]") {
                return IdentifyResult(false, message = "§c该物品已经鉴定过了")
            }
        }

        // 3. 消耗材料
        val costMat = Material.matchMaterial(ForgeConfig.identifyCostItem)
            ?: return IdentifyResult(false, message = "§c配置错误: 无效的鉴定消耗材料")
        val costAmount = ForgeConfig.identifyCostAmount
        if (!consumeItem(player, costMat, costAmount)) {
            return IdentifyResult(false, message = "§c材料不足: 需要 ${costAmount}x ${costMat.name}")
        }

        try {
            // 4. 重掷鉴定相关随机节点
            session.data().random().reroll("identify_affix")

            // 5. 写入鉴定结果到 domain
            val editor: AttributesDomainEditor = session.data()
                .domains()
                .use("identify_attr", AttributesDomainEditor::class.java)

            // 清掉占位 [待鉴定]
            editor.clearLines()

            // 从 random 节点读取鉴定词条并写入
            val affixNodeIds = getAffixNodeIds()
            val affixes = mutableListOf<String>()
            for (nodeId in affixNodeIds) {
                session.data().random().reroll(nodeId)
                editor.putEntry(nodeId, "§e鉴定词条", mapRef(nodeId))
                affixes.add(nodeId)
            }

            // 6. 校验 + 提交
            val errors = session.validate()
            if (errors.isNotEmpty()) {
                // 回退材料
                giveItem(player, costMat, costAmount)
                return IdentifyResult(false, message = "§c校验失败: ${errors.joinToString()}")
            }

            val committed = session.commit()
            if (!committed) {
                giveItem(player, costMat, costAmount)
                return IdentifyResult(false, message = "§c提交失败")
            }

            return IdentifyResult(true, affixes, "§a鉴定成功！获得 ${affixes.size} 条词条")

        } catch (e: Exception) {
            // 异常回退
            giveItem(player, costMat, costAmount)
            info("[AetheraForge] 鉴定异常: ${e.message}")
            return IdentifyResult(false, message = "§c鉴定过程异常: ${e.message}")
        }
    }

    /**
     * 检查物品是否已鉴定
     */
    fun isIdentified(player: Player, stack: ItemStack): Boolean {
        val session = RPGItemsAPI.edit(player, stack)
        if (!session.isValid) return false
        val domainRaw = session.data().domains().raw("identify_attr") ?: return false
        val entries = domainRaw.get("props.entries")
        return entries != null && entries.toString() != "[]"
    }

    /**
     * 获取鉴定词条的 random node ID 列表
     * 从 identify.yml 配置读取
     */
    private fun getAffixNodeIds(): List<String> {
        val conf = AetheraForge.identifyConf
        return conf.getStringList("affix-nodes").ifEmpty {
            listOf("identify_affix")  // 默认回退
        }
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
