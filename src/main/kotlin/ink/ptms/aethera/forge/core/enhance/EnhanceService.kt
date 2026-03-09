package ink.ptms.aethera.forge.core.enhance

import ink.ptms.aethera.forge.AetheraForge
import ink.ptms.aethera.forge.api.ForgeAPI.EnhanceResult
import ink.ptms.aethera.forge.core.ForgeConfig
import org.bukkit.Material
import org.bukkit.entity.Player
import org.bukkit.inventory.ItemStack
import taboolib.common.platform.function.info
import think.rpgitems.api.ItemEditSession
import think.rpgitems.api.RPGItemsAPI
import think.rpgitems.api.domain.AttributesDomainEditor
import java.util.concurrent.ThreadLocalRandom

/**
 * 强化系统
 *
 * 流程：
 * 1. 读取当前强化等级（从 enhance_attr domain）
 * 2. 判断是否达到上限
 * 3. 消耗强化材料 + 金币
 * 4. 概率判定（成功/失败/降级/销毁）
 * 5. 成功：等级+1，写入新属性；失败：根据规则处理
 * 6. validate + commit
 *
 * 强化公式（从策划文档）：
 * - 成功率 = base_rate - (current_level × rate_decay)
 * - 属性加成 = 基础值 × (1 + 强化等级 × 系数)
 */
object EnhanceService {

    /** 强化等级在 domain 中的 entry key */
    private const val LEVEL_KEY = "enhance_level"
    private const val BONUS_KEY = "enhance_bonus"

    fun enhance(player: Player, stack: ItemStack, useProtectStone: Boolean): EnhanceResult {
        val session: ItemEditSession = RPGItemsAPI.edit(player, stack)
        if (!session.isValid) {
            return EnhanceResult(false, message = "§c该物品不是有效的 RPGItem")
        }

        // 1. 读取当前强化等级
        val currentLevel = readEnhanceLevel(session)

        // 2. 上限检查
        if (currentLevel >= ForgeConfig.enhanceMaxLevel) {
            return EnhanceResult(false, newLevel = currentLevel, message = "§c已达到最大强化等级 +${ForgeConfig.enhanceMaxLevel}")
        }

        // 3. 消耗材料
        val cost = calculateCost(currentLevel)
        val costMat = Material.EMERALD
        if (!consumeItem(player, costMat, cost)) {
            return EnhanceResult(false, newLevel = currentLevel, message = "§c材料不足: 需要 ${cost}x 绿宝石")
        }

        // 如果使用保护石，额外消耗
        if (useProtectStone) {
            val protectMat = Material.DIAMOND
            if (!consumeItem(player, protectMat, 1)) {
                giveItem(player, costMat, cost) // 回退
                return EnhanceResult(false, newLevel = currentLevel, message = "§c保护石不足: 需要 1x 钻石")
            }
        }

        try {
            // 4. 概率判定
            val successRate = calculateSuccessRate(currentLevel)
            val roll = ThreadLocalRandom.current().nextDouble(100.0)
            val success = roll < successRate

            if (success) {
                // 成功 → 等级+1
                val newLevel = currentLevel + 1
                writeEnhanceLevel(session, newLevel)

                val errors = session.validate()
                if (errors.isNotEmpty()) {
                    giveItem(player, costMat, cost)
                    return EnhanceResult(false, newLevel = currentLevel, message = "§c校验失败: ${errors.joinToString()}")
                }

                if (!session.commit()) {
                    giveItem(player, costMat, cost)
                    return EnhanceResult(false, newLevel = currentLevel, message = "§c提交失败")
                }

                return EnhanceResult(
                    success = true,
                    newLevel = newLevel,
                    message = "§a强化成功！+${currentLevel} → +${newLevel} §7(成功率: ${String.format("%.1f", successRate)}%)"
                )

            } else {
                // 失败处理
                if (useProtectStone) {
                    // 保护石：不降级不销毁
                    return EnhanceResult(
                        success = false,
                        newLevel = currentLevel,
                        message = "§e强化失败，保护石已消耗 §7(成功率: ${String.format("%.1f", successRate)}%)"
                    )
                }

                // 检查是否销毁
                if (ForgeConfig.enhanceFailDestroy && currentLevel >= ForgeConfig.enhanceDestroyThreshold) {
                    // 销毁物品
                    stack.amount = 0
                    return EnhanceResult(
                        success = false,
                        destroyed = true,
                        message = "§4强化失败！物品已损毁！ §7(+${currentLevel}, 成功率: ${String.format("%.1f", successRate)}%)"
                    )
                }

                // 检查是否降级
                if (ForgeConfig.enhanceFailDegrade && currentLevel > 0) {
                    val newLevel = maxOf(0, currentLevel - ForgeConfig.enhanceFailDegradeLevel)
                    writeEnhanceLevel(session, newLevel)

                    val errors = session.validate()
                    if (errors.isNotEmpty()) {
                        return EnhanceResult(false, newLevel = currentLevel, message = "§c降级校验失败")
                    }
                    session.commit()

                    return EnhanceResult(
                        success = false,
                        newLevel = newLevel,
                        degraded = true,
                        message = "§c强化失败！等级降低 +${currentLevel} → +${newLevel} §7(成功率: ${String.format("%.1f", successRate)}%)"
                    )
                }

                return EnhanceResult(
                    success = false,
                    newLevel = currentLevel,
                    message = "§c强化失败 §7(成功率: ${String.format("%.1f", successRate)}%)"
                )
            }
        } catch (e: Exception) {
            giveItem(player, costMat, cost)
            info("[AetheraForge] 强化异常: ${e.message}")
            return EnhanceResult(false, newLevel = currentLevel, message = "§c强化过程异常: ${e.message}")
        }
    }

    /**
     * 读取强化等级
     */
    fun readEnhanceLevel(session: ItemEditSession): Int {
        return try {
            val raw = session.data().domains().raw("enhance_attr")
            raw?.get("props.entries")?.toString()?.let { text ->
                // 从 entries 中解析 enhance_level 的 value
                val match = Regex("""enhance_level.*?value[=:].*?(\d+)""").find(text)
                match?.groupValues?.get(1)?.toIntOrNull() ?: 0
            } ?: 0
        } catch (_: Exception) { 0 }
    }

    fun readEnhanceLevelFromStack(player: Player, stack: ItemStack): Int {
        val session = RPGItemsAPI.edit(player, stack)
        if (!session.isValid) return 0
        return readEnhanceLevel(session)
    }

    /**
     * 写入强化等级到 enhance_attr domain
     */
    private fun writeEnhanceLevel(session: ItemEditSession, level: Int) {
        val editor: AttributesDomainEditor = session.data()
            .domains()
            .use("enhance_attr", AttributesDomainEditor::class.java)

        val bonus = calculateBonus(level)

        editor.putEntry(LEVEL_KEY, "§b强化等级", "+$level")
        editor.putEntry(BONUS_KEY, "§b强化加成", "+${String.format("%.0f", bonus)}")
    }

    /**
     * 计算强化消耗
     * 公式: base × (1 + level × 0.5)
     */
    private fun calculateCost(currentLevel: Int): Int {
        return (ForgeConfig.enhanceBaseCost * (1.0 + currentLevel * 0.5)).toInt()
    }

    /**
     * 计算成功率
     * 公式: base_rate - level × decay (最低5%)
     */
    private fun calculateSuccessRate(currentLevel: Int): Double {
        return maxOf(5.0, ForgeConfig.enhanceBaseRate - currentLevel * ForgeConfig.enhanceRateDecay)
    }

    /**
     * 计算强化属性加成
     * 公式: level × 3.5 (每级+3.5点附加攻击)
     */
    private fun calculateBonus(level: Int): Double {
        return level * 3.5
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
