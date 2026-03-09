# AetheraForge — 艾瑟拉锻造系统

RPGItems-Shenyuan 附属插件，提供装备的 **鉴定** / **强化** / **锻造** 三大系统。

## 特性

- 🔮 **鉴定系统** — 将 `[待鉴定]` 词条转化为随机属性词条
- ⬆️ **强化系统** — 概率提升装备等级，失败可降级/销毁
- 🔨 **锻造系统** — 词条重洗，支持锁定指定词条

## 技术栈

- **框架**: TabooLib 6.2
- **语言**: Kotlin 1.8
- **依赖**: RPGItems (硬依赖), AttributePlus (软依赖)
- **MC版本**: 1.20.1

## 设计原则

1. 所有数据操作走 `ItemEditSession`，不直改 PDC / lore
2. 属性写入 `domains`，由 `layout.yml` 渲染展示
3. 四层 Domain 分离: `base_attr` / `identify_attr` / `enhance_attr` / `forge_attr`
4. 强化/鉴定/锻造分别操作自己的 domain，互不干扰

## 命令

| 命令 | 权限 | 说明 |
|------|------|------|
| `/aforge identify` | `aethera.forge.use` | 鉴定手持装备 |
| `/aforge enhance` | `aethera.forge.use` | 强化手持装备 |
| `/aforge enhance protect` | `aethera.forge.use` | 使用保护石强化 |
| `/aforge forge [lock1,lock2]` | `aethera.forge.use` | 锻造（可锁词条） |
| `/aforge info` | `aethera.forge.info` | 查看装备信息 |
| `/aforge reload` | `aethera.forge.admin` | 重载配置 |

## Kether 扩展

在 Chemdah 对话/任务中使用：

```yaml
# 鉴定
aforge identify
# 强化
aforge enhance
aforge enhance protect
# 查询强化等级
aforge level
# 查询是否已鉴定
aforge identified
```

## 构建

```bash
./gradlew build
```

输出: `build/libs/aethera-forge-*.jar`
