package ink.ptms.aethera.forge.core

import ink.ptms.aethera.forge.AetheraForge
import taboolib.common.platform.function.info
import taboolib.common.platform.function.warning

/**
 * 全局配置管理
 *
 * 从 config.yml / identify.yml / enhance.yml / forge.yml 加载参数
 */
object ForgeConfig {

    // ========================
    // 鉴定配置
    // ========================

    /** 鉴定消耗 (物品 Material) */
    var identifyCostItem = "EMERALD"

    /** 鉴定消耗数量 */
    var identifyCostAmount = 1

    /** 鉴定词条池大小 */
    var identifyAffixCount = 2

    // ========================
    // 强化配置
    // ========================

    /** 强化最大等级 */
    var enhanceMaxLevel = 15

    /** 强化消耗基数 */
    var enhanceBaseCost = 100

    /** 强化成功率基数 (%) */
    var enhanceBaseRate = 95.0

    /** 每级递减率 (%) */
    var enhanceRateDecay = 5.0

    /** 强化失败是否降级 */
    var enhanceFailDegrade = true

    /** 强化失败降级数 */
    var enhanceFailDegradeLevel = 1

    /** 强化失败是否销毁 (高等级) */
    var enhanceFailDestroy = false

    /** 销毁阈值等级 */
    var enhanceDestroyThreshold = 12

    // ========================
    // 锻造配置
    // ========================

    /** 锻造消耗基数 */
    var forgeBaseCost = 200

    /** 锁定词条消耗倍率 */
    var forgeLockMultiplier = 3.0

    /** 最大锁定词条数 */
    var forgeMaxLocks = 2

    fun reload() {
        val conf = AetheraForge.conf
        val iConf = AetheraForge.identifyConf
        val eConf = AetheraForge.enhanceConf
        val fConf = AetheraForge.forgeConf

        // 鉴定
        identifyCostItem = iConf.getString("cost.item", "EMERALD")!!
        identifyCostAmount = iConf.getInt("cost.amount", 1)
        identifyAffixCount = iConf.getInt("affix-count", 2)

        // 强化
        enhanceMaxLevel = eConf.getInt("max-level", 15)
        enhanceBaseCost = eConf.getInt("base-cost", 100)
        enhanceBaseRate = eConf.getDouble("base-rate", 95.0)
        enhanceRateDecay = eConf.getDouble("rate-decay", 5.0)
        enhanceFailDegrade = eConf.getBoolean("fail.degrade", true)
        enhanceFailDegradeLevel = eConf.getInt("fail.degrade-level", 1)
        enhanceFailDestroy = eConf.getBoolean("fail.destroy", false)
        enhanceDestroyThreshold = eConf.getInt("fail.destroy-threshold", 12)

        // 锻造
        forgeBaseCost = fConf.getInt("base-cost", 200)
        forgeLockMultiplier = fConf.getDouble("lock-multiplier", 3.0)
        forgeMaxLocks = fConf.getInt("max-locks", 2)

        info("[AetheraForge] 配置已加载")
    }
}
