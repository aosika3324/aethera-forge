package ink.ptms.aethera.forge.module.kether

import ink.ptms.aethera.forge.core.enhance.EnhanceService
import ink.ptms.aethera.forge.core.identify.IdentifyService
import org.bukkit.entity.Player
import taboolib.module.kether.*
import java.util.concurrent.CompletableFuture

/**
 * Kether 扩展动作 — 在 Chemdah 任务/对话中使用
 *
 * 示例：
 *   aforge identify          — 鉴定手持物品
 *   aforge enhance           — 强化手持物品
 *   aforge enhance protect   — 使用保护石强化
 *   aforge level             — 获取手持物品强化等级
 *   aforge identified        — 检查手持物品是否已鉴定
 */
@KetherParser(["aforge"], namespace = "aethera-forge", shared = true)
private fun actionForge() = scriptParser {
    val action = it.nextToken()
    when (action.lowercase()) {
        "identify" -> actionNow {
            val player = script().sender?.castSafely<Player>()
                ?: return@actionNow "§c无法获取玩家"
            val stack = player.inventory.itemInMainHand
            if (stack.type.isAir) return@actionNow "§c未持有物品"
            val result = IdentifyService.identify(player, stack)
            result.message
        }

        "enhance" -> {
            val protect = try { it.mark(); it.expects("protect"); true } catch (_: Exception) { it.reset(); false }
            actionNow {
                val player = script().sender?.castSafely<Player>()
                    ?: return@actionNow "§c无法获取玩家"
                val stack = player.inventory.itemInMainHand
                if (stack.type.isAir) return@actionNow "§c未持有物品"
                val result = EnhanceService.enhance(player, stack, protect)
                result.message
            }
        }

        "level" -> actionNow {
            val player = script().sender?.castSafely<Player>()
                ?: return@actionNow 0
            val stack = player.inventory.itemInMainHand
            if (stack.type.isAir) return@actionNow 0
            EnhanceService.readEnhanceLevelFromStack(player, stack)
        }

        "identified" -> actionNow {
            val player = script().sender?.castSafely<Player>()
                ?: return@actionNow false
            val stack = player.inventory.itemInMainHand
            if (stack.type.isAir) return@actionNow false
            IdentifyService.isIdentified(player, stack)
        }

        else -> error("Unknown aforge action: $action")
    }
}
