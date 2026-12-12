# 引力坍缩阵列（Gravitic Collapser Array）终局机器设计规格书

> **适用项目**：Machines Are Too Easy（MITE 1.6.4 / FishModLoader / RustedIronCore 1.6.2）  
> **命名空间**：`machines_are_too_easy`（GUI 通道沿用 `mate:open_gui`）  
> **定位**：全模组压轴终局巨构体系，暂不与当前未补齐的前期中间产物强绑定，先确立结构、跨维机制、方块清单与分期验证接口，后续再双向补齐材料产线。

---

## 1. 系统定位与设计目标

### 1.1 叙事闭环：从自然重力到人工奇点

模组开局的标志性工艺是**坠砧压板**——借用自然重力让金属砧坠落砸击金属锭，忍受 50% 的碎裂损耗（见 [开发手册](mite-ric.md#L53)）。而全模组的终点则是**引力坍缩阵列**：玩家不再依赖粗糙的自然下落重力，而是建起广场级磁约束巨构，并将 MITE 三大地质分层（**主世界地壳 -> 地下世界地幔 -> 下界地狱地核**）的引力场跨维度引流汇入主世界奇点，完成“自然重力 -> 人工奇点”的科技终局闭环。

### 1.2 三界引力核心循环

```mermaid
flowchart LR
    OW1["主世界阵法一期：5x6x5 主井 + 8 座投射塔（Tier 1 青金）"] -->|"加工首批引力材料"| TRANS["合成跨维传送组件：发射器 + 空间频率卡"]
    TRANS -->|"深入地下世界紧贴地幔"| UW["地幔发射站 3x5x3（Tier 2 琥珀紫）"]
    UW -.->|"绑卡插入主世界投射塔"| OW2["主世界升级 Tier 2：解锁耐地核组件"]
    OW2 -->|"深入下界紧贴地狱地核"| NETHER["地核发射站 3x5x3（Tier 3 赤金）"]
    NETHER -.->|"绑卡插入主世界投射塔"| OW3["主世界升级 Tier 3 / 三界合流：终局毕业"]
```

---

## 2. 三界引力分级与阵列规则

| 引力等级 | 名称 | 来源要求 | 光束与核心视觉色调 | 核心解锁定位 |
| :---: | :--- | :--- | :--- | :--- |
| **Tier 1** | **主世界地壳引力** | 主世界已成型的本土 `引力投射塔`（无卡状态） | 青绿 / 青金（`#4ca89a`～`#8ed6c8`） | 无损高压致密加工、首批奇点前驱、跨维传送系统 |
| **Tier 2** | **地下世界 · 地幔引力** | 插入绑定在地下世界地幔（`BlockMantleOrCore.isMantle`）的活跃发射站频率卡 | 琥珀紫 / 深蓝紫（`#8b5cf6`～`#d8b4fe`） | 准终局超密合金、耐地核高温高压组件 |
| **Tier 3** | **下界 · 地狱地核引力** | 插入绑定在下界地狱地核（`BlockMantleOrCore.isCore`）的活跃发射站频率卡 | 暗红 / 熔金白炽（`#f97316`～`#fef08a`） | 终局简并物质、完整奇点核、MITE 毕业装备 |

- **8 塔闭合硬门槛**：主井必须同时探测到 8 座已成型且视线无遮挡的外围投射塔才可运行。
- **本土防越级规则**：未插入有效跨维频率卡的投射塔，在任何维度一律只提供 Tier 1 引力。
- **单站 4 塔上限与三界合流**：单座跨维发射站最多同时为 4 座主世界投射塔供能；至少 4 座 Tier 2/3 激活 Tier 2，至少 4 座 Tier 3 激活 Tier 3；若恰好 **4 座地幔紫光 + 4 座地核赤金光且对称锁相**，触发「三界合流」（蓄压速率 `+20%`、阻尼流体消耗 `-15%`）。
- **对称锁相**：8 塔相对奇点中心两两中心对称且同对同阶为 100% 稳定；不对称仍可开机但电耗与液耗各 `+20%`。

---

## 3. 新增方块与物品清单（9 方块 + 1 物品）

- `gravitic_collapser_controller`（TE: `gravitic_collapser`）— 引力坍缩仪控制器
- `gravitic_pylon_controller`（TE: `gravitic_pylon`）— 引力投射塔基座
- `gravitic_transmitter`（TE: `gravitic_transmitter`）— 跨维引力发射器
- `gravitic_casing`（`StructuralBlock`）— 重型引力外壳
- `gravitic_coil`（`StructuralBlock`）— 引力约束线圈
- `gravitic_focal_pole`（`StructuralBlock`）— 引力聚焦极
- `gravitic_energy_hatch`（TE: `gravitic_energy_hatch`）— 引力高压能源仓（`256 RE/t`）
- `gravitic_item_hatch`（TE: `gravitic_item_hatch`）— 引力物料仓（4 输入 + 2 输出）
- `gravitic_fluid_hatch`（TE: `gravitic_fluid_hatch`）— 引力阻尼液仓（`16,000 mB`）
- 物品：`gravitic_link_card`（`空间频率卡`，不可堆叠）

---

## 4. 三套多方块模板与关键参数

1. **主井（`5×6×5`，66 实体块 + 84 格空腔）**：锚点 `C` 在底层前中 `(0,0,0)` 朝北，奇点中心 `(0, +2.5, +2)`。`Y=0` 外圈 15 格 `R` 可换三仓（每种 `1~4` 个）。
2. **引力投射塔（`1×5×1`，5 实体块）**：`S -> H -> M -> M -> P`，扫描水平半径 `4.0 ~ 7.5`，高度差 `-1 ~ +2`，支持射线视线检测。
3. **跨维引力发射站（`3×5×3`，13 实体块）**：`Y=0` `.T. / HHH / .H.`、`Y=1..2` `.M.`、`Y=3` `.H. / HMH / .H.`、`Y=4` `.P.`，要求 `(0,-1,+1)` 为 `BlockMantleOrCore.isMantle`（地下世界）或 `isCore`（下界），且顶空 `(0,+5,+1)`、`(0,+6,+1)` 为空气。

---

## 5. 核心数值与 GUI / 渲染约定

- 主井势能池 `500,000 RE`；能源仓 `256 RE/t`/仓、投射塔 `128 RE/t`/塔；跨维维持功耗 Tier 2 `+32 RE/t`/塔、Tier 3 `+64 RE/t`/塔；连续连发保留 `25%` 谐振余温，断料衰减 `-250 RE/t`。
- 轻量稳健跨维登记表：`GraviticLinkRegistry extends WorldSavedData`（键 `mate_gravity_links`，挂载 `MinecraftServer.getServer().getOverworld()`），Tier 2 点火 `20,000 RE`、Tier 3 点火 `50,000 RE`。
- GUI ID 分配：`GUI_GRAVITIC_COLLAPSER = 9`、`GUI_GRAVITIC_PYLON = 10`、`GUI_GRAVITIC_TRANSMITTER = 11`；大跨度 TileEntity 覆写 `getMaxRenderDistanceSquared()` 返回 `16384.0D` 防止渲染提前裁剪。
