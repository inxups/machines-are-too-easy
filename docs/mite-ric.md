# MITE、FishModLoader 和 RustedIronCore 开发手册

本手册适用于 Machines Are Too Easy。MITE 提供游戏类和逻辑，FishModLoader（FML）负责加载、资源及基础事件，RustedIronCore（RIC）在 MITE 上提供扩展点，并内置 Glacier。项目代码通过 [加载器描述文件](../src/main/resources/fml.mod.json) 接入这三层。

## 按功能找入口

| 要实现的功能 | 优先查看的入口 |
| --- | --- |
| 方块、物品、机器 TileEntity、创造栏 | [内容注册](#内容注册) |
| 合成、熔炼、燃料、物品或材料属性 | [事件和配方](#事件和配方) |
| 机器 tick、存档、模型状态更新、容器同步 | [机器状态与同步](#机器状态与同步) |
| 发电机、电池、用电机器、接收和输出面、能源条 | [RustedEnergy 和能力查询](#rustedenergy-和能力查询) |
| 注册世界流体与金属桶 | [石油与流体桶](#石油与流体桶) |
| 物品、流体和电力管网、配置工具 | [陶瓷管道](#陶瓷管道) |
| 控制器、结构匹配、旋转镜像、跨区块结构 | [多方块](#多方块) |
| JSON 模型、纹理、声音、GUI、按键、HUD | [客户端资源和界面](#客户端资源和界面) |
| 机器 `.bbmodel` 模型、UV 与像素风贴图 | [机器模型与像素风贴图规范](machine-model-art-guide.md) |
| 世界生成、作物、交易、实体、进度、命令和自定义包 | [其他扩展点](#其他扩展点) |
| API 找不到、运行日志版本不一致、CI 缺依赖 | [依赖和源码定位](#依赖和源码定位) |

## 内容注册

- FML 加载器 ID 为 `machinesate`，由 [gradle.properties](../gradle.properties) 写入 `fml.mod.json`。贴图、模型、翻译、EMI 和内容注册使用 [MachinesAreTooEasy.NAMESPACE](../src/main/java/com/pixulse/machines/MachinesAreTooEasy.java) 中的 `machines_are_too_easy`，已有 TileEntity 存档也使用该命名空间。更改加载器 ID 时应保留这些资源路径和存档 ID。
- 新建 `Block`、`Item` 需要 MITE 数字 ID。常规分配入口是 FML 的 `net.xiaoyu233.fml.reload.utils.IdUtil.getNextBlockID()` 和 `getNextItemID()`。方块物品通常由方块注册方法生成，避免重复创建对应的 `ItemBlock`。 [MATERegistryInit.java](../src/main/java/com/pixulse/machines/register/MATERegistryInit.java)
- `huix.glacier.api.registry.MinecraftRegistry.registerBlock(block, resourceLocation[, name])` 设置名称、纹理和命名空间，并创建普通 `ItemBlock`。`registerItem(resource[, name], item)` 设置已有物品的纹理、名称及命名空间。`initAutoItemRegister()` 打开的标志由 `GlacierItem` 构造器读取以设置命名空间。普通 `Item` 仍需走本项目选定的物品注册路径。
- `moddedmite.rustedironcore.api.RicRegistry.getInstance()` 提供接受 `ResourceLocation` 的 `registerBlock(block, id, texture)` 和 `registerItem(item, id, texture)`，其中方块方法也生成 `ItemBlock`。如需自定义 `ItemBlock`，先检查 MITE 的构造和注册路径，再选择能显式控制其创建的入口。同一对象的名称和方块物品由一条路径负责。
- `RicRegistry.registerTileEntity(clazz, id)` 注册 TileEntity 类型的存档名称。机器方块通常继承 MITE 的 `BlockContainer`，实现 `createNewTileEntity(World)`。以后修改已进入存档的方块数字 ID、TileEntity 名称或 NBT 键时，先核对已有存档的读取路径。
- Glacier `huix.glacier.api.registry.sync.RegistryHelper` 用 `Identifier` 绑定名字并提供 `getBlock()`、`getItem()` 查询。`registerBlock()` 单独负责方块映射。当前 `glacier.mixins.json` 未配置负责保存 ID 表的 `SaveHandlerMixin` 和登录发送 ID 表的 `entity.ServerConfigurationManagerMixin`。新内容涉及存档或联机兼容时，按实际启用的映射路径验证。
- 常见形状和材料可复用 RIC 的 `SlabBlock`、`StairsBlock`、`PaneBlock`、`WallBlock`、`DoorBlock`、`BedBlock`、`WorkbenchBlock`、`IngotItem`、`NuggetItem` 等。创造栏看 `GlacierCreativeTabs`，方块掉落与中键拾取看 `BlockDrops.dropStack(BlockBreakInfo, ItemStack)` 和 `PickBlock`。源码入口是 RIC 的 `api/block`、`api/item` 和 Glacier 的 `api/extension`。

- `MATERegistryInit.onGameRegistry()` 先加载 `MATECreativeTabs` 中的创造栏，再依次注册 `MATEItems`、`MATEBlocks`、石油桶、钢粉、粉碎机、精炼厂、熔铸厂、石油废渣、转子、风车转体、羊毛风帆、水车部件和 `MATERecipes`。物品和方块共用同一个 Glacier 注册器，贴图名显式带命名空间。`GlacierItem` 构造器已设置物品命名空间，随后直接设置物品名称。可获取的内容统一放进项目的 `GlacierCreativeTabs` 创造栏。合成监听在材料注册完成后接入 RIC，依靠启动期配方收集和重放兼容两种预加载路径。
- [MATEBlocks](../src/main/java/com/pixulse/machines/register/MATEBlocks.java) 在方块分配完成后注册发电机和工业灯的 TileEntity，并接入发电机结构和输出口的 RE 查找。新方块追加在已有方块后面。原铜线和绝缘铜缆的两个数字 ID 留空，以保持后续方块和方块物品的 ID 稳定。旧存档中的这两种方块和对应物品会在读取时被移除。工业灯的亮态有独立方块 ID，掉落和中键拾取都给玩家灭态方块。

## 事件和配方

| 需求 | 订阅方式与触发点 |
| --- | --- |
| FML 方块、物品、声音等注册 | 把带 Guava `@Subscribe` 的对象交给 `MITEEvents.MITE_EVENT_BUS.register(...)`。已有接线在 [MATEEvents.java](../src/main/java/com/pixulse/machines/event/MATEEvents.java)。RIC 启动时会为明确跟踪的注册事件补发给错过首轮分发的监听器。名单见 RIC 的 `BootstrapEvents` 与 `BootstrapClientEvents`。 |
| 有序、无序合成及配方修改 | `Handlers.Crafting.register(event -> ...)`。用 `CraftingRecipeRegisterEvent.registerShapedRecipe()` / `registerShapelessRecipe()`。布尔参数控制是否参与最低制作难度计算。返回的 `RecipeArgs` 可设难度、技能、品质继承、NBT 继承以及条件消耗规则。 |
| 熔炼、燃料和材料属性 | `Handlers.Smelting.register(event -> ...)` 支持普通熔炼和按输入栈与热量匹配的特殊配方。`Handlers.PropertiesRegistry.register(() -> ...)` 可设置 `ItemProperties` / `MaterialProperties`，热量、燃烧时长、合成消耗行为按实际属性类查询。`Handlers.FurnaceUpdate` 用于扩展 MITE 原有熔炉过程。 |
| 客户端或服务端启动、tick、区块、玩家事件 | `Handlers.Initialization`、`Tick`、`ChunkLoad`、`PlayerEvent` 注册相应监听器。客户端启动由 `Minecraft.startGame()` 返回处发出。服务端启动有独立服务器和集成服务器入口，`Tick.onServerTick` 在服务器 tick 返回处发出。`WorldLoad` 是客户端单人世界切换钩子，服务端区块使用 `ChunkLoad`。 |

RIC 的 `EventHandler<T>` 按 `registerPre`、`register`、`registerPost` 分发 `Consumer<T>`。`Initialization`、`Tick`、`Tooltip` 等 handler 使用各自的监听接口。两种订阅方式的入口见 `moddedmite.rustedironcore.api.event.Handlers`。

- **基础机械结构。** 沿用原铁框架的方块 ID 和注册名称 `iron_frame`，使用钢材质。工作台配方用四块黄铜板放四角、四块钢板放四边，中心留空，产出两个。

- **转子。** 工作台同一行依次放黄铜板、钢棒和黄铜板，产出一个转子。固体燃料发电机控制器的配方中央使用转子。

- **风车。** 用转子、基础机械结构和黄铜线无序合成风车转体。用两块羊毛在工作台竖排，在左上放一根木棍，合成一个羊毛风帆，每组最多堆叠 4 个。手持风帆右键转体正面的轴承可逐个安装，空手潜行右键取回一个，拆掉转体会掉落其中的风帆。空手普通右键正面打开风车状态界面，显示已安装的风帆数量和发电功率，装拆不再发送聊天提示。已安装的风帆在旋转平面内放大至原来的 2 倍。旋转模型使用转体正前方的天空光和方块光。

- **基础合金炉热源与存档。** [BasicAlloyFurnaceTile](../src/main/java/com/pixulse/machines/machine/BasicAlloyFurnaceTile.java) 不再消耗燃料槽物品，直接检测下方一格的方块决定热量等级：熔岩（`Block.lavaStill` / `Block.lavaMoving`）为 `1`、地幔（`BlockMantleOrCore.isMantle`）为 `2`、地狱地核（`BlockMantleOrCore.isCore`）为 `3`，其余为 `0`。现有黄铜锭、黄铜粒与钢锭配方均要求最低热量等级 `2`（地幔）。容器通过 `SlotLayout=2` 迁移为 3 槽布局（两个输入槽与一个输出槽），读取旧存档时将原槽位 `3` 迁至输出槽、原槽位 `2` 的残留燃料在实体 tick 中掉落。

- **坠砧压板。** RIC 和 FML 没有下落方块砸中掉落物的扩展点。项目在 `EntityFallingSand.fall(float)` 中接入原版砧伤害判定，在服务端对命中的金属锭按配方概率逐个结算：金属板配方默认仅有 50% 成功率，未命中的锭直接消失；当整堆均未命中时，直接标记掉落物实体死亡并调用 `tryRemoveFromWorldUniques()`（全部失败即变为空气）。将金属锭丢在地上，从至少两格高的位置放落任意金属砧。坠砧配方与加工站共用同一组锭和板的注册数据，EMI 通过输出栈 `EmiStack#setChance`（槽位概率标记、悬停提示与配方树换算）及配方卡片文本行展示成功率。验证时检查单个与整堆压制、全部失败消失、旁边的金属锭、普通沙砾坠落、原版砧改名以及 EMI 概率展示。

- **EMI 配方。** [MATEEmiPlugin](../src/main/java/com/pixulse/machines/client/emi/MATEEmiPlugin.java) 由 EMI 客户端通过 FML 的 `emi` 入口加载。每次 EMI 重载都读取实际配方注册表，注册基础合金炉、金属加工站、坠砧压板、装配机和流体容器（`fluid_container`）分类及对应工作站，并向 EMI 侧边栏注册 `MATEFluid`（水/岩浆/牛奶/石油/液态橡胶/精炼石油）。通过 [FluidEmiStack](../src/main/java/com/pixulse/machines/client/emi/FluidEmiStack.java)（使用 MITE 原生动态方块纹理平铺渲染并注册 `mate_fluid` 序列化器）、[FluidTankSlotWidget](../src/main/java/com/pixulse/machines/client/emi/FluidTankSlotWidget.java) 及 [AssemblerGui](../src/main/java/com/pixulse/machines/client/gui/AssemblerGui.java) 的 `EmiStackProvider` 实现流体的可搜索、可点击 `R`/`U` 查询用途与来源以及收藏功能。验证时从黄铜锭查看合金配方、从铜锭查看加工用途、从电动马达/粗塑料/硅查看装配配方、从水/岩浆/牛奶/石油或各金属流体桶查看流体容器与用途，核对物品数量、流体量、耗时、RE 消耗及合金炉热量要求。

默认开启 `PreLoadGameObjects`，此时 RIC 在 FML `main` 前调用 `registry`。关闭后，`registry` 在 `CraftingManager` 构造末尾调用，随后发布属性、熔炼、TileEntity 数据类型等事件。RIC 合成事件在构造中的配方排序前发布，启动收集期间还会重放给后注册的监听器。监听器可在 [主入口](../src/main/java/com/pixulse/machines/MachinesAreTooEasy.java) 统一接入。配方回调若依赖 `registry` 创建的对象，应核对两个预加载路径下的首次发布与重放顺序。源码入口是 `internal/event/Hooks.java`、`BootstrapRecipes.java` 和 `mixin/util/CraftingManagerMixin.java`。

## 机器状态与同步

- **运行。** 每台机器把库存、进度和能源放在自己的 TileEntity。用 `updateEntity()` 驱动自身工作，写入世界或库存前确认 `worldObj` 可用且 `!worldObj.isRemote`。`Handlers.Tick` 可用于跨机器的服务端工作。方块方向和对外可见的少量状态可放 metadata，按映射后的 MITE 签名使用 `World.getBlockMetadata()`、`setBlockMetadataWithNotify()` 和 `EnumFace`。
- **存档。** 在 TileEntity 的 `readFromNBT()` 和 `writeToNBT()` 调用父类，再处理自己的状态。状态改变后可通过 MITE 的 `TileEntity.onInventoryChanged()` 标记区块已修改。该方法还会走方块的比较器更新路径。为缺失的自定义 NBT 键保留明确的默认值。
- **世界观察者。** 用 `getDescriptionPacket()` 时，另通过 `RicRegistry.registerTileEntityData(clazz)` 或 `Handlers.TileEntityData` 注册自定义 `Packet132TileEntityData.actionType`。在包内写入客户端显示所需状态，并沿 MITE 的方块更新路径触发同步。RIC 的客户端处理器会对匹配的类型调用 TileEntity 的 `readFromNBT()`，因此发送的字段要与读入实现配套。
- **流体储罐。** 动力秘银流体储罐进入玩家视野时同步流体种类和数量，桶或管道改变内容时沿方块更新路径发送新的状态。罐身使用镂空玻璃贴图，客户端方块实体渲染器用容量比例绘制液面，水和岩浆复用原版动态纹理，石油复用自身静止纹理，牛奶使用乳白色。验证时从两侧观察空罐、半满和满罐，检查四种流体、排空、区块重载和联机观察。
- **容器观察者。** 机器 GUI 的服务端容器负责校验交互与推进状态，客户端从容器同步读数。能源用 [RustedEnergy 容器同步](#rustedenergy-和能力查询)。额外包查看 RIC 的 `Network`、`PacketReader` 和 `PacketByteBuf`。需要分配容器窗口 ID 时有 `Network.nextWindowId(ServerPlayer)`。

## RustedEnergy 和能力查询

这组接口位于 RIC 的 `api/energy` 和 `api/lookup`。当前本地构件的版本依据见 [依赖和源码定位](#依赖和源码定位)。

- **机器和物品。** 机器用 `SimpleRustedEnergyStorage` 管理容量和输入输出速率，经 `RustedEnergyProvider.getEnergyStorage(EnumFace)` 暴露对应的面。可用 `asInsertOnly()`、`asExtractOnly()`、`asReadOnly()` 返回共享同一存储的视图。序列化方法默认存整数键 `ric_re`，读取时按当前容量夹取，缺失时为零。物品经 `RustedEnergyItem.getEnergyStorage(ItemStack)` 暴露 `ItemStackRustedEnergyStorage`，其默认实现仅允许单件栈充放电。
- **查找顺序。** `RustedEnergy.find(world, x, y, z, side)` 查询 `SIDED`，`find(stack)` 查询 `ITEM`。方块 Lookup 先查按 Block 注册的 provider，再查按 TileEntity **精确运行时类**注册的 provider，最后依次试 fallback，取第一个非空结果。物品 Lookup 先查对应 Item，再尝试 fallback。给已有对象接能力时用 `registerForBlocks()`、`registerForBlockEntity()` 或 `registerForItems()`。
- **传输。** `pushToSide()` 和 `pushToNeighbors()` 面向服务端相邻方块，检查可用位置并用相反的 `EnumFace` 查询接收端。`move()` 先模拟供能和受能，再执行扣除和接收。它没有回滚路径，provider 必须保证模拟无副作用，并在本次传输中如实报告可提交数量。调用方按返回的实际转移量更新机器逻辑。
- **MATE 电力。** 发电机可以从输出口朝外的一面直接给相邻设备供电。连接陶瓷电力管道时，由管网按扳手配置从输出口抽取 RE。工业灯每 tick 接受 4 RE，两种亮度用原生方块 ID 切换，使默认配置下的世界光照也能正常传播。当前 RIC 的 `DynamicLightBlock` 世界传播钩子受默认关闭的 `UseCustomDimension` 控制。
- **水车。** 放下水车轮毂，在与正面平行的竖直平面内沿上、下、左、右和四条对角线各放 0、1 或 2 根水车支撑杆，每条末端放一块木制桨叶。八向等长，斜向每步横纵各移一格。空手右键轮毂将材料收进轮毂并打开状态界面，形成直径 3、5 或 7 格的水车。潜行空手右键拆卸，破坏轮毂掉落材料。轮面需要留空或容纳水，入水前拆除搭建脚手架。每 5 tick 检查轮缘水流，按有符号力矩合计，反向抵消，全浸减半。水平底流目标为 32/64/128 RE/t，侧边落水上限 64/128/256 RE/t。轮毂朝向一致，沿轴线紧贴排列，从最后一个背面输出，最多汇集 4 轮。界面显示单轮功率。材料已收入轮毂，成型后没有永久成员方块，由轮毂保存半径、检查旋转净空并同步状态。验证四朝向、三尺寸、缺件、逆流、静水、堵转、串联抽取、区块重载和拆卸返还。
- **风车输出。** [WindmillRotorTile](../src/main/java/com/pixulse/machines/machine/WindmillRotorTile.java) 在转体 Y ≤ 128 时每面风帆提供 8 RE/tick，超过 128 后每升高一格每面增加 1 RE/tick（Y = 129 时四帆合计 36 RE/tick），直连设备和管道抽取共用当 tick 的额度。输出位于转体背面，连接电力管道时用扳手将管道朝向转体的一端设为抽取。转体的朝向存于 metadata，风帆数量通过 NBT 持久化并用 RIC 的方块实体描述包同步客户端。验证时检查四个朝向、满载后交互、取回及掉落、区块重载、已安装风帆的旋转，以及直连和管道输出上限。
- **容器同步。** 服务端容器持有 `RustedEnergySyncTracker`，用 `addStorage()` 或 `addValues()` 配置逻辑槽，在 `detectAndSendChanges()` 里传入当前容器和 `crafters`。客户端容器实现 `RustedEnergyContainerSync.ric$onRustedEnergySync(slotId, energy, capacity)` 更新显示值。RIC 仅在当前窗口 ID 匹配时交付包，容量与余量均为 32 位值。逻辑槽由调用方分配，两端一致即可。

## 多方块

- **定义和查询。** `MultiblockPattern.builder()` 提供 `layer()`、`repeatableLayer()`、`where()`、`anchor()`。用 `BlockMatcher` 匹配方块、metadata 或方块实体，可选 `matchHorizontal()`、`matchHorizontalMirrored()` 或指定朝向的 `match()`。按 ID 管理的结构用 `Multiblocks.registerPattern()`。结果含命中坐标、变换和匹配上下文，失败对象可区分区块未加载。
- **EMI 搭建图。** 在控制器或结构材料上悬停按 `U`，进入「多方块结构」分类。水车轮毂和木制桨叶可查三种尺寸，支撑杆可查 5×5 和 7×7。水车图默认正视，不显示框架选项。风车转体和羊毛风帆可查安装、拆卸、背面接电和高度加成。原有六台机器的搭建图读取各自的成型模板，通过 RIC 渲染未成型的方块模型。默认显示完整结构，按住左键拖动可旋转，点击 `−` / `+` 从顶部隐藏或恢复楼层。发电机留空位显示为缺口，精炼厂悬停格子可区分进油和出液罐。切换框架会同时更新模型与整机材料栏。游戏内验证时从控制器和两种框架打开搭建图，检查旋转、层数边界、控制器朝向、发电机留空位及精炼厂储罐合计。
- **追踪和重检。** 在服务端匹配后，用命中坐标和 `MultiblockListener` 注册 `MultiblockTracker`。获取的 `MultiblockHandle` 支持更新坐标和取消注册。RIC 监听方块 ID 和 metadata 的变化，对受影响的结构立即发出 `onBlockChanged`，然后在服务端 tick 末尾合并通知 `onDirty`。在 `onDirty` 重检结构，避免在每次方块更新或每个机器 tick 扫描完整结构。
- **生命周期。** 监听 `onChunkLoaded`、`onChunkUnloaded`，区分暂时缺块的结构和已被拆除的结构。由机器管理形成状态、持久化和控制器失效时的 `handle.unregister()`。区块加载和存档重开后按实际状态重建追踪。`Multiblocks` 有坐标、变换和匹配摘要的 NBT 助手。调试可用 `/ricmultiblock patterns`、`check`、`at`、`stats`。

- **框架选型。** 六种多方块机器的模板均用 `F` 标记机械框架槽位。每台机器可全部使用基础机械框架（`basic_machine_structure`）或全部使用高级机械框架（`advanced_machine_frame`）。RIC 的 `MatchContext` 在每次匹配中记录第一块框架的方块 ID，其余框架须使用相同 ID。旧粉碎机和精炼厂若按原混搭模板建造，加载复检时会解除成型。统一框架类型并右键控制器即可恢复运行。验证时分别用全基础、全高级和单块异型框架测试成型，并在成型后替换一块框架、跨区块重载，复检拆解及装配机框架供电。

- **液体燃料发电机。** 独立控制器注册在水车后，存档与 RIC 结构 ID 为 `machines_are_too_easy:refined_oil_generator`。升级配方为 `SRS / MGM / SFS`，S 钢板、R 转子、M 电动马达、G 固体燃料发电机控制器、F 高级机械框架。正对控制器从左到右读，底层近排 `FBC`、远排 `OFF`，上层近排 `FBT`、远排 `.FB`。储罐在控制器正上方，左后角输出口上方留空。源码模板按世界坐标排列，控制器朝北时从西向东读，与玩家正视图左右相反。成型后使用 `liquid_fuel_generator.bbmodel`，罐壳、供油管和机身一体渲染，隐藏对应储罐的独立外壳，液位仍由储罐按实际油量渲染，T 是动力秘银流体储罐，可从顶部接管。空手右键控制器正面成型。从精炼厂输出罐用流体管道向 T 输送精炼石油。每 tick 消耗 1 mB 并生成 128 RE，剩余空间不足 128 RE 时停烧。储罐独立存档，直连与管道合计最多 128 RE/t。单个黄铜、动力秘银管道端口各限 16、64 RE/t，需要满速时直连能接收 128 RE/t 的设备。验证四朝向、空罐、误装流体、满电、拆卸、读档和框架互斥。EMI 在控制器上按 U 查看搭建图。
- **固体燃料发电机。** [SolidFuelGeneratorStructure](../src/main/java/com/pixulse/machines/machine/SolidFuelGeneratorStructure.java) 定义朝北的模板。以控制器为前排左下角，底层前后两排是 `CFF`、`BFO`，上层是 `B.F`、`B.F`。`C` 为控制器，`F` 为机械框架，`B` 为耐火砖，`O` 为输出口，`.` 为空气。两处空气也参与追踪。炉门朝向由控制器放置时确定。空手右键炉门成型并打开界面。成型后，右键控制器任意一面、机械框架、耐火砖或输出口均可打开同一个界面。燃料通过界面的燃料槽投入，可用普通点击或 Shift 点击存取。燃料槽和原有待烧队列共用 64 个物品的容量，先烧队列中较早投入的燃料。接受 MITE 燃烧时长为正的物品，排除所有材质的岩浆桶。燃料有返还容器时，容器在点火时从控制器处掉落。拆件后修好并重新成型，暂时卸载的结构在所需区块重新可用时复检。发电速率为 `8 × MITE 燃料热等级` RE/t，输出口合计上限为 16 RE/t。燃烧时长取 MITE 炉用时长的四分之一，向下取整且至少为 1 tick。煤炭和木炭各燃烧 400 tick，分别发电 6,400 RE 和 3,200 RE。5,000 RE 缓冲空间不足以接收下一 tick 的发电量时暂停燃烧。TileEntity 沿用 `coal_generator` 存档 ID，读取旧存档时将 `Coal` 数量迁移到燃料队列并保留 `BurnTicks`。当前燃料热等级存为 `BurnHeatLevel`，缺少此键的旧存档按热等级 2 继续烧完当前燃料。界面燃料槽使用独立的 `FuelInput` NBT 键，拆除控制器时与队列一起掉落。

- **多方块装配机。** [AssemblerStructure](../src/main/java/com/pixulse/machines/machine/AssemblerStructure.java) 定义竖直 2×2 的朝北模板：底层 `CF`、上层 `FF`，`C` 为装配控制器（[AssemblerControllerBlock](../src/main/java/com/pixulse/machines/block/AssemblerControllerBlock.java)），`F` 为 3 个机械框架。控制器朝向由放置方向决定，并与固体燃料发电机通过 `MultiblockTracker.findAt()` 互斥共用方块。右键控制器成型并经 `S2COpenMachineGui.GUI_ASSEMBLER` 打开 [AssemblerGui](../src/main/java/com/pixulse/machines/client/gui/AssemblerGui.java)。成型后，右键控制器或任意一个所属机械框架均可打开同一个界面。控制器与已成型的 3 个机械框架均可接收 RE（10,000 RE 缓冲，输入上限 32 RE/t）。流体系统位于 `com.pixulse.machines.fluid`（`MATEFluid`、`FluidTank`、`FluidBuckets`），通过 GUI 的流体桶输入/输出槽位转移 1,000 mB MITE 金属桶（水/岩浆/牛奶/石油），亦可通过流体管道进出装配机储罐；储罐容量 4,000 mB。物品输入为 9 格（3×3），匹配 [AssemblerRecipeRegistry](../src/main/java/com/pixulse/machines/recipe/AssemblerRecipeRegistry.java) 中的配方（含物品、流体与每 tick 能耗），控制器 metadata 的成型位和运行位分别控制整机渲染与状态灯。

- **多方块粉碎机。** [CrusherStructure](../src/main/java/com/pixulse/machines/machine/CrusherStructure.java) 为竖直 2×2 结构，正视时底层为 `CF`、上层为 `FF`。面对控制器 `C`，在正上方及右侧上下各放一个机械框架 `F`。控制器由一个基础机械结构、一个电动马达和两根钢杆无序合成。右键控制器成型，之后可右键任一成员打开同一个界面。RIC 跟踪部件变化并排除与其它已成型机器共用方块。仅成型时控制器供电、进料和出料口生效。控制器容量 5,000 RE，每次接收上限 32 RE，各面均可接电，但机械框架占据顶面。其余可接触侧面将钢锭送入，底部抽取钢粉。每个钢锭产出一份钢粉，耗时 100 tick，每 tick 消耗 8 RE。断电、出料槽满和拆件期间暂停，保留库存、能量和加工进度。拆件后需重新右键成型，区块恢复时会复检已成型的结构。旧存档中的粉碎机方块作为控制器保留，原有库存和储能可在成型后继续使用。钢粉可用达到煤炭热等级的熔炉熔回钢锭。EMI 的粉碎机分类显示同一条配方。验证时检查四个朝向、跨区块搭建、共用方块、断电续作、满槽暂停、拆装和重载存档。

- **多方块提取机。** [ExtractorStructure](../src/main/java/com/pixulse/machines/machine/ExtractorStructure.java) 的朝北模板底层为 `TCW`、上层为 `TFF`。`T` 是动力秘银流体储罐，`C` 是提取机控制器，`W` 是工作方块，`F` 是机械框架。控制器朝北时，储罐在西，工作方块在东。控制器用一个高级机械框架、一个电动马达和一块钢板在工作台无序合成。右键控制器尝试成型并通过 `S2COpenMachineGui.GUI_EXTRACTOR` 打开 [ExtractorGui](../src/main/java/com/pixulse/machines/client/gui/ExtractorGui.java)。成型后空手右键任一节储罐也打开同一界面。界面从容器同步提取进度、状态和液位，储能使用 RIC 容器同步。接电后可从工作方块正前方每次消耗一块原木。每块耗时 100 tick、每 tick 消耗 8 RE，产出 250 mB 液态橡胶。成型后上下储罐组成一个 32,000 mB 单流体罐，两节接口均能通过管道或兼容桶存取整罐内容。已有流体向下归并，原有两节储罐的存档字段继续分别保存。不相容的流体必须先排空一节再成型。可用空间不足、罐内是另一种流体或电量不足时暂停，拆除机身部件后需重新成型。EMI 的提取机分类读取相同配方数据，可从原木查用途或从液态橡胶查来源。验证时检查四个朝向、跨区块成型、原木放错位置、断电、液面跨过两节之间的接缝、满罐时保留原木、上下接口共用容量、不同流体拒绝成型、拆除后恢复独立接口和读取存档。联机验证控制器及两节储罐开窗、运行中更新读数、拆除后界面状态变化，以及持桶交互只转移流体。

- **多方块精炼厂。** [RefineryStructure](../src/main/java/com/pixulse/machines/machine/RefineryStructure.java) 为宽 2、高 3、深 2 的结构。面对控制器，从左到右读每排，前排在斜线左边、后排在右边。底层 `CT/FO`、中层 `FF/FF`、顶层 `FF/FF`。`C` 为精炼厂控制器，`T` 为前排输入用动力秘银流体储罐，`O` 为后排输出用动力秘银流体储罐，`F` 为机械框架。控制器由高级机械框架、电动马达、钢板和黄铜流体管道各一个无序合成。右键控制器成型。若成型失败，聊天栏显示首个问题的世界坐标和对应方块。成型后可右键机器框架或空手右键任一储罐打开界面，[RefineryGui](../src/main/java/com/pixulse/machines/client/gui/RefineryGui.java) 同时展示输入/输出双液位槽、物品输出槽与进度。持兼容桶右键输入储罐或用流体管道向输入储罐注入流体；成型后的输出储罐仅允许通过流体管道抽取或持空桶装取产出流体，禁止向输出储罐注液。成型后控制器可接电，缓冲 10,000 RE，接收上限 32 RE；底面可用物品管道抽取物品产物。
- **石油精炼配方。** [RefineryRecipe](../src/main/java/com/pixulse/machines/recipe/RefineryRecipe.java) 与 [RefineryRecipeRegistry](../src/main/java/com/pixulse/machines/recipe/RefineryRecipeRegistry.java) 支持单物品输出、单流体输出及物品+流体双输出配方。每批用 1,000 mB 石油产出 500 mB 精炼石油和 1 个石油废渣，耗时 200 tick，功耗 16 RE/t，完工时扣除石油。精炼石油的存档 ID 为 `refined_oil`，可从输出储罐用流体管道抽取。EMI 的石油精炼分类读取同一份配方数据，并支持在 [RefineryGui](../src/main/java/com/pixulse/machines/client/gui/RefineryGui.java) 中对输入/输出流体条悬停按 `R`/`U` 查询。缺液、断电、物品输出槽满、输出储罐空间不足或流体不兼容，或结构中断时暂停，进度与当前配方随存档保留。验证时检查四个朝向、跨区块成型、结构共用冲突、错种流体、断电续作、满槽/满罐暂停和拆装、输出储罐防注液限制、存档重载，以及联机界面的双罐液量、进度和供电。

- **多方块熔铸厂。** [FoundryStructure](../src/main/java/com/pixulse/machines/machine/FoundryStructure.java) 为宽 3、高 2、深 2 的结构。面对机器从左到右读每排，斜线左边是前排，右边是后排。底层 `CFF/BBB`，上层 `BBB/FFF`。`C` 是熔铸厂控制器，`F` 是机械框架，`B` 是耐火砖。控制器用基础机械结构、耐火砖、电动马达和黄铜流体管道各一个无序合成。右键控制器成型，成型后可右键任意成员查看机器界面。控制器接电并提供 4,000 mB 的内置岩浆槽，可用兼容的岩浆桶或流体管道注入。物品管道可从控制器侧面进料、底面出料。
- **动力秘银熔铸。** [FoundryTile](../src/main/java/com/pixulse/machines/machine/FoundryTile.java) 每批将 1 个秘银锭、4 个红石粉和 1,000 mB 岩浆熔铸成 1 个动力秘银锭，耗时 200 tick，每 tick 消耗 16 RE。完工时扣除物品和岩浆。这条配方由基础合金炉迁入熔铸厂，EMI 可查询实际用量。验证时检查四个朝向、跨区块搭建、部件重叠、拆件后重新成型、缺电暂停、流体类型与用量、桶和管道供料、出料槽满、存档重载和联机界面的流体与能量读数。

**成员方块交互。** [StructuralBlock](../src/main/java/com/pixulse/machines/block/StructuralBlock.java) 在客户端根据成型标记和模板偏移判断点击是否命中结构成员，在服务端通过 `MultiblockTracker.findAt()` 查找控制器，并复用控制器的 GUI 权限校验和开窗流程。验证时检查两种机器的每类成员、不同朝向、跨区块成员、相邻但独立的结构块，以及拆除后点击剩余成员。

源码位于 RIC 的 `api/multiblock`、`internal/multiblock`、`mixin/world/WorldMixin.java` 和 `mixin/server/MinecraftServerMixin.java`。

## 客户端资源和界面

| 功能 | 入口 |
| --- | --- |
| 方块和物品渲染 | `Handlers.JsonModel` 的注册回调在 `TextureMap.registerIcons()` 返回处触发。按方块、物品或 metadata 使用 `registerBlockModel()`、`registerBlockState()`、`registerItemModel()`，也可注册 blockstate 属性解析器或物品模型谓词。模型和 blockstate 放在对应命名空间的资源目录。实现看 `JsonBlockModelManager` 与 `api/resource`。 |
| 机器模型与贴图规范 | 新建或改动 `.bbmodel` 模型与配套方块贴图时，按 [机器模型与像素风贴图规范](machine-model-art-guide.md) 执行 `1:1` UV 像素密度、整数坐标、项目工业配色与脚本验收；使用 Blockbench 渲染的方块仍须提供与 `registerBlock` 贴图名一致的 `textures/blocks/<方块名>.png`（供 MITE `EntityDiggingFX` 读取破坏/敲击粒子），避免破坏时出现缺图马赛克。 |
| 熔铸厂模型 | [foundry.bbmodel](../src/main/resources/assets/machines_are_too_easy/models/animated/foundry.bbmodel) 以控制器为原点，朝北时炉体向西跨两列，机身向南延伸一排。成型后控制器、机械框架和耐火砖的普通网格隐藏，`MultiblockMachineRenderer` 按控制器朝向绘制整机，运行位点亮炉膛、浇口和面板。控制器未成型外观、方块物品和破坏粒子使用同一张炉面贴图。验证时检查四个朝向、跨区块成型及拆除、待机和运行切换，以及控制器前面、外侧和底面的管道连接。 |
| 固体燃料发电机模型 | [MATEModels](../src/main/java/com/pixulse/machines/client/MATEModels.java) 注册各组件的方块和物品模型。未成型时显示普通方块，成型后用空网格隐藏所属组件，由控制器的 [MultiblockMachineRenderer](../src/main/java/com/pixulse/machines/client/MultiblockMachineRenderer.java) 在世界中加载 `models/animated/solid_fuel_generator.bbmodel`。整机按控制器朝向一起旋转。发电或对外供电时，控制器的运行位通过 `BlockbenchAppearance` 切换炉膛节点，并按客户端世界时间采样 `run` 循环动画。传动罩前的飞轮每秒转一圈，待机时回到模型原始姿势。成型后控制器和输出口不再遮挡相邻方块的面。成型状态变化会刷新结构、周边方块和导线的区块网格。验证时检查四个朝向、成型和拆除、飞轮启停与循环、底座下露出的地面，以及导线与后侧输出口的对齐。 |
| 装配机模型 | [MATEModels](../src/main/java/com/pixulse/machines/client/MATEModels.java) 为装配控制器注册同一多方块渲染器，加载 `models/animated/assembler.bbmodel`。未成型的控制器及其物品使用原方块模型，成型后控制器和所属的三个机械框架使用空网格。模型以控制器为原点随结构朝向旋转，运行位切换 `idle_` / `lit_` 状态灯并启停机械臂的 `run` 循环。推进需流体的配方时，按同一客户端世界时间叠加右侧注入器的 `inject` 动画。服务端通过 RIC 注册的装配机方块实体描述包同步注入状态，初次观察和状态变化时发送。客户端在成型状态或朝向变化时刷新结构及周边网格。验证时检查四个朝向、跨区块成型及拆除、干式配方与需流体配方的切换、断电复位、联机观察中途进入区块，以及邻近独立结构块与导线。 |
| 提取机模型 | [extractor.bbmodel](../src/main/resources/assets/machines_are_too_easy/models/animated/extractor.bbmodel) 按 `TCW / TFF` 的占位绘制共用的铸造底座和上梁，通高储罐和提取头嵌入机身，上层两处框架敞开显示摇臂与活塞，以控制器为原点旋转。控制器 metadata 的成型位让六个方块的普通网格切换为空网格，运行位切换控制台状态灯，并播放 1.2 秒一轮的摇臂摆动和活塞往复动画。通高观察窗使用镂空贴图，两节原有 [FluidTankTile](../src/main/java/com/pixulse/machines/machine/FluidTankTile.java) 各自同步数据，由 [FluidTankRenderer](../src/main/java/com/pixulse/machines/client/FluidTankRenderer.java) 根据总液量绘制一整根液柱。验证时检查四个朝向及跨区块的成型和拆除、首块原木产出的薄液层、液位跨过两节交界、管道抽取后液位下降。 |
| 粉碎机模型 | [crusher.bbmodel](../src/main/resources/assets/machines_are_too_easy/models/animated/crusher.bbmodel) 以粉碎机控制器为原点，朝北时机身占用控制器以西的一列及正上方。成型后，控制器和三个结构成员切换为空网格，整机由 [MultiblockMachineRenderer](../src/main/java/com/pixulse/machines/client/MultiblockMachineRenderer.java) 按朝向绘制。加工消耗 RE 时由控制器运行位点亮指示灯并驱动双辊反向转动；缺电、缺料、满槽和拆件都会停止动画。粉碎机控制器的光照不透明度为 0，放在草地上时天光可穿过底座。验证时在露天草地上放置控制器，检查底座下草方块，并检查四个朝向、跨区块成型与拆除、相邻独立框架、运行态切换及控制器破坏粒子。 |
| 精炼厂模型 | [refinery.bbmodel](../src/main/resources/assets/machines_are_too_easy/models/animated/refinery.bbmodel) 以控制器为原点覆盖宽 2、高 3、深 2 的整机，包含铸铁底座、铜制分馏塔、冷凝风扇、前排带观察窗的进油槽以及冷凝器下方后排带观察窗的出液槽。成型后控制器与所属框架、双储罐的普通网格隐藏。原前后储罐各自的方块实体渲染器继续在两个观察窗内绘制实时液位。运行位点亮控制台并启停风扇，运行时每秒一圈。控制器的物品模型和破坏粒子用同一张 16×16 贴图。验证时检查四个朝向、跨区块成型和拆除、前后双观察窗与液位、运行状态切换以及底部出料和周边管线。 |
| 基础合金炉模型 | 客户端通过 `TileEntityRendererRegisterEvent` 安装 [BasicAlloyFurnaceRenderer](../src/main/java/com/pixulse/machines/client/BasicAlloyFurnaceRenderer.java)，用 RIC `BlockbenchModels` 加载 `models/animated/basic_alloy_furnace.bbmodel`，在世界中以控制器 metadata 的朝向与 `LIT` 位切换 `run` 动画和自发光节点显隐（`BlockbenchAppearance`），物品栏与手持通过 `registerBuiltInRenderer`（`parent: builtin/entity`）渲染同一模型。 |
| 金属加工站模型 | 客户端通过 `TileEntityRendererRegisterEvent` 安装 [ProcessingStationRenderer](../src/main/java/com/pixulse/machines/client/ProcessingStationRenderer.java)，用 RIC `BlockbenchModels` 加载 `models/animated/processing_station.bbmodel`，在世界中按 metadata 的水平朝向渲染静态台面，物品栏与手持通过 `registerBuiltInRenderer`（`parent: builtin/entity`）渲染同一模型。 |
| 声音与方块音效 | FML 的 `SoundsRegisterEvent` 接入旧声音注册。RIC 的 `SoundEvents`、`ResourceSoundPlayer` 和 `BlockSoundSet` 支持按命名空间加载 `sounds.json`，并定义方块破坏、踩踏、放置、击打和落地音效。 |
| 方块手持模型 | RIC 会替换 MITE 的手持基础变换。注册的方块物品模型使用 `display.firstperson_righthand` 和 `display.thirdperson_righthand` 设置姿态与缩放。基础合金炉和金属加工站的 `builtin/entity` 回调根据持有者获取光照，第一人称沿用 MITE 在玩家位置的光照采样。 |
| 方块掉落模型 | 自定义 JSON 方块物品模型通过 `display.ground` 设置掉落姿态。使用自定义几何且未继承 RIC 内置方块模板的模型需显式设置或从项目模型继承该变换。本项目使用 RIC 的标准方块掉落缩放 `[0.25, 0.25, 0.25]` 和位移 `[0, 3, 0]`。与原版圆石一起丢到地上，检查机械框架、控制器和管道的尺寸，并检查单件与整堆。 |
| Tooltip、按键及界面钩子 | `Handlers.Tooltip` 支持多个提示位置，`Handlers.Keybinding` 提供按键注册，`Handlers.Screen` 提供初始化、渲染、输入和关闭回调。项目新增的客户端渲染、输入或 GUI 类应隔离在客户端注册路径，公共物品和方块类仍须可在专用服务端加载。 |
| Mod 容器界面 | 所有机器容器界面继承客户端基类 [MateContainerGui](../src/main/java/com/pixulse/machines/client/gui/MateContainerGui.java)，共享 [MateGuiTheme](../src/main/java/com/pixulse/machines/client/gui/MateGuiTheme.java)（极简炭黑圆角半透明主题）与 [MateGuiRenderer](../src/main/java/com/pixulse/machines/client/gui/MateGuiRenderer.java) 的程序化 OpenGL 绘制组件（圆角面板、分割线、槽位、火焰、进度箭头/进度条、RE 能量条、圆角 Tooltip 与按钮），无需每台机器单独切图。固体燃料发电机通过已有的 `S2COpenMachineGui` 开窗，使用容器属性同步发电状态和燃料槽上限，使用 RIC 同步 RE 缓冲。 |
| 高清窗口和字体 | [MateDisplay](../src/main/java/com/pixulse/machines/client/MateDisplay.java) 在窗口创建前请求 DPI 感知。RIC 的界面回调晚于窗口创建，也不覆盖视口和截图，因此用客户端 DisplayMixin 和 ViewportMixin 接入。保留 MITE 的逻辑尺寸及鼠标坐标，仅对窗口视口、截图、机器裁剪和字形使用实际像素倍率。机器界面使用内置 Inter Frozen Medium 和思源黑体 CN Medium，带格式码或缺字的行交给原版。 |

- Windows、Linux 和 macOS 的开发环境默认统一使用 LWJGL 2.9.3。Gradle 将 `lwjgl`、`lwjgl_util` 和 `lwjgl-platform` 锁定到同一版本，Loom 按平台选择原生库。用 `./gradlew -PmateLwjgl293=false runClient`（Windows 用 `gradlew.bat -PmateLwjgl293=false runClient`）可复测原版依赖，旧参数 `-PmateRetina=false` 仍有效。发布 JAR 不更换启动器的库，旧版 2.9.1 缺少像素倍率接口、接口调用失败或返回无效值时，按 1 倍运行，机器界面的文字测宽、绘制及阴影均使用 Minecraft 原版字体。接口正常返回 1 倍时仍使用内置字体。Windows 在建窗前通过 JDK 请求 DPI 感知，Windows 和 Linux 在窗口及缓冲区像素一致时按 1 倍运行，无需再乘桌面缩放率。JVM 参数 `-Dmate.hidpi=false` 可关闭本 Mod 的建窗请求，启动器主动开启的高清缓冲区仍按实际倍率绘制。
- 验证时看日志里的 `MATE drawable scale`，对照窗口尺寸和 F2 截图尺寸。在 2 倍 Retina 屏幕上以 854×480 窗口启动，预期截图为 1708×960。检查主菜单全景、附魔台、机器槽位悬停、液面裁剪、EMI 和跨屏切换。Windows 以 100%、125%、150%、175%、200% 分别检查点击位置，避免重复缩放。


- 加工站和基础合金炉通过 `MachineBlock#setBlockSound` 设置 RIC `BlockSoundSet`。当前 MITE 映射提供的底层入口仍是 `Block#setStepSound`。事件由 `MATEBlockSounds` 注册，采样由项目命名空间下的 `sounds.json` 配置，分别使用原版木头和金属撞击采样。
- EMI 1.1.26 直接用命名空间生成物品来源行，该调用没有显示名映射入口。客户端的可选 [EmiItemTooltipMixin](../src/main/java/com/pixulse/machines/mixin/client/EmiItemTooltipMixin.java) 在来源行渲染时把本项目的命名空间显示为 `MachinesATE`，EMI 的流体提示也使用该名称。该版本的搜索索引通过物品读取模组来源，因此 [EmiFluidSearchMixin](../src/main/java/com/pixulse/machines/mixin/client/EmiFluidSearchMixin.java) 在建立索引时为没有对应桶物品的本项目流体提供模组来源。验证时搜索液态橡胶并查看产出配方，开启来源显示后悬停黄铜流体管道和水，再关闭来源显示检查来源行是否隐藏。
| 玩家提示和 HUD | `HudChannel`、`HotbarHint`、`ServerBossBar`、`ToastType` 提供 Action Bar、定位提示、标题、BossBar 和 Toast。文本用 `api.chat.TextComponent`。更多例子见 RIC 源码树的 `docs/hud-api.md`。 |

## 其他扩展点

| 功能 | RIC 搜索入口 |
| --- | --- |
| 矿石、群系、结构、战利品 | `Handlers.OreGeneration`、`BiomeGenerate`、`BiomeDecoration`、`MapGen`、`StructureNBT`、`LootTable`，以及 `MinableWorldGen`。世界生成代理与自定义维度的开关可查 `RICConfig` 和 `MixinConfig.shouldApplyMixin()`。 |
| 土壤、耕种和植物 | `Handlers.Plant` 与 `api/plant` 的 `SoilDefinition`、`TillingRule`、`CropGrowthModifier`、`BonemealGrowth`。 |
| 实体、村民与玩家 | `RicRegistry`、`Handlers.EntityTracker`、`EntityEvent`、`EntityAttribute`、`SpawnCondition`、`Combat`、`Trading`、`PlayerAttribute`。 |
| 进度和数据资源 | `api/advancement/Advancements`、`CriteriaTriggers`、`AdvancementRecipes`。服务端的 `AdvancementResources` 加载模组和世界数据包，`PlayerAdvancements` 保存玩家进度。 |
| 命令、聊天、自定义包 | `Handlers.Command` 可注册旧式命令和 Brigadier 建议树。结构化文本用 `api/chat`。自定义包由 `Packet`、`PacketReader`、`PacketByteBuf` 和 `Network` 接入 MITE 的 payload，通道名含命名空间最多 20 个字符。 |

## 依赖和源码定位

| 项目 | 当前依据 |
| --- | --- |
| 游戏与构建 | [gradle.properties](../gradle.properties) 配置 `1.6.4-MITE`。[build.gradle](../build.gradle) 用 FML Loom 和 MCP 映射，Java 目标版本为 17。MITE 的签名以当前 Loom 映射后的 `net.minecraft` JAR 为准。 |
| FishModLoader | Gradle 坐标是 `3.4.3`。已检查本机该版本 JAR 的 `FishModLoader.class`，内置 mod metadata 写的是 `3.4.2`，与现有日志一致。诊断时同时记录 JAR 路径和运行时报告版本。 |
| RIC 构建依赖 | `org.moddedmite:rusted-iron-core:1.6.2`。需要包含 `Fluids` API 的 1.6.2 构件。Gradle 优先检查 Maven 本地仓库。若现有构件缺少该 API，在含流体 API 的 `../RustedIronCore` 执行 `./gradlew publishToMavenLocal`，再构建 MATE。 |
| EMI 可选依赖 | `com.github.MinecraftIsTooEasy:EMI:1.1.26` 用于编译客户端插件和本地开发运行。发布后的客户端安装 MITE 版 EMI 即可加载配方插件，专用服务端可独立运行。 |
| 运行依赖声明 | [fml.mod.json](../src/main/resources/fml.mod.json) 当前声明 FML `>=3.4.0`、RIC `>=1.6.2`。客户端和专用服务端都需要含新流体 API 的 RIC 构件。陶瓷管道使用 JSON multipart 与方块状态属性接口，机器动画使用 Blockbench 模型运行时。 |


## 石油与流体桶

- 精炼石油桶有远古金属、秘银和艾德曼三种。手持对应空桶右键精炼厂输出罐取出 1,000 mB，再右键液体燃料发电机顶部储罐注入，返还同材质空桶。金黄色为精炼石油，深色为原油。精炼石油可放置和回收，不参与油囊生成。

- [MATEBlocks](../src/main/java/com/pixulse/machines/register/MATEBlocks.java) 通过 RIC 1.6.2 的 `Fluids.register` 注册石油源方块和流动方块。[MATEItems](../src/main/java/com/pixulse/machines/register/MATEItems.java) 随后调用 `Fluids.registerBucket` 为远古金属、秘银和艾德曼注册满桶。RIC 负责方块数字 ID、流动更新、贴图及世界中手持桶的交互，`FluidBuckets` 沿用桶变体查询在储罐与装配机间转移每桶 1,000 mB。石油可以经流体管道运输，存档 ID 为 `oil`。
- [OilDepositGenerator](../src/main/java/com/pixulse/machines/world/OilDepositGenerator.java) 通过 RIC 的 `Handlers.BiomeDecoration` 在主世界和地下世界新生成的区块中放置油囊。每个区块的装饰阶段有 1/32 的概率尝试生成，主世界位于 Y=10–24，地下世界位于 Y=10–120，分两层，共 10 或 16 个源方块。生成前检查油囊范围及外侧一层均为普通石头，保留矿石、洞穴与基岩。已有存档可探索新生成区块寻找石油。
- 从科技创造栏取得石油桶即可放出油源。验证时在主世界的新区块检查油囊高度和石质外壳，挖开外壳后检查流动，用三种兼容桶从油源和储罐装油，并核对低级桶、流动层、管道与重开存档。

## 陶瓷管道

- 动力秘银流体储罐的工作台配方使用四角的动力秘银板、四边的铁锭和中央一个空铁桶。容量 16,000 mB，一次存一种流体。手持支持的桶右键转移整桶流体。作为已成型提取机部件时，空手右键打开提取机界面查看总液量。六面均可通过 `PipeFluidProvider` 连接流体管道。流体随方块实体写入存档，拆除时掉落空储罐。验证时检查整桶存取、满罐、不同流体互斥、管道进出及重开存档。

- 黄铜和动力秘银各有物品、流体、电力三种管道。工作台上下两行用陶瓷绝缘件夹住中行内芯，物品用 1 个金属棒配 1 个漏斗（`"KH "`），流体用 1 个金属板配 1 个空铁桶（`"KB "`），电力用 3 个金属线（`"KKK"`）。相同用途和内芯的管道可连成一网。电力管道使用 RustedEnergy 接机器。装配机控制器和电动马达的配方使用黄铜电力管道。
- 用配置工具点击接头或中央块的一面。已连接端口依次切换为抽取、输入、断开。右键断开但仍可连接的一面，先恢复默认连接，设备端恢复默认接收。管段可从接缝任一侧恢复，恢复时清除接缝两侧的断开设置。点击没有相容邻居的一面不改动设置。每面独立设置。管段相接时任意一侧断开即切断连接，抽取与输入只用于机器端口。同类管段使用 6 像素宽的连续陶瓷管身。只有设备端口有 8 像素宽、2 像素厚的法兰。未配置为蓝灰，抽取和输入的标记随内芯着色（黄铜金、动力秘银红），分别朝管身和设备。断开时收起该方向的接头，碰撞与模型共用连接状态。
- 服务端使用 RIC 的 `Handlers.Tick` 和 `Handlers.ChunkLoad`。管段无需 TileEntity。仅保存扳手配置，按维度写入 `mate_pipe_ports_<dimension>`，管网拓扑和端口索引可重建。RIC 的区块加载事件无逐玩家发送回调，`PipeChunkTrackingMixin` 在 MITE 为玩家跟踪已发送区块时，经 RIC 网络发送该区块有配置的端口。扳手改动和拆除清理只向当前观察者发送变化。客户端在区块卸载时丢弃缓存，更新后重绘管道和邻接方块。变动后立刻停用受影响的旧拓扑，每世界每 tick 最多清理或扩展 256 个拓扑工作项。稳态每世界每 tick 最多处理 64 张活动网，每网最多检查 16 对端口。未加载区块会切断管网，调度不主动加载区块。
- 黄铜和动力秘银的端口上限分别为每 10 tick 4 / 16 件物品、每 tick 50 / 200 mB 流体和每 tick 16 / 64 RE，且受机器可用槽位、容量、收发速率和调度预算约束。物品尊重 `ISidedInventory`，流体通过 `PipeFluidProvider` 接装配机与动力秘银流体储罐，电力通过 `RustedEnergy.find` / `move` 接输出口和接收端。资源直接由源端交给目的端。
- 设备端口默认可接收，手动标为输入也可接收。只需用扳手标记源端抽取，管网就会向同网内能接收的容器或设备送料。抽取端只出料，断开端不参与传输。管网重建时索引已加载的相容端口，放置或移除相邻容器时触发重建。
- 验证时仅标记源箱抽取，检查默认接收、堆叠、满箱、后放置接收箱及扳手断开。用两台成型装配机检查流体与不同流体互斥，用发电机输出口和工业灯检查 RE。对比等端口数的短网和跨区块长网，检查分支、扳手循环、从接缝两侧恢复连接、断管、区块卸载和重开存档。

- 管身用琥珀宽带、蓝色流道和双青线区分物品、流体和电力，黄铜沿用暖米白陶瓷，动力秘银沿用冷蓝灰陶瓷。敞开的直管端面显示金色黄铜或红色动力秘银的内芯截面。转角和分支的交汇处共用纯色陶瓷模型。配色与 UV 规则见[陶瓷管道美术规范](machine-model-art-guide.md#陶瓷管道)。模型验收覆盖六种管道的三轴直连、转角、三通、物品截面、六面设备法兰与断开。联机验证用两名玩家观察同一组管道，切换抽取、输入和断开，再离开区块、返回并重开存档，核对两名玩家看到的法兰颜色与端口状态。

## 引力坍缩阵列

- **注册与 GUI ID**。在 [MATERegistryInit](../src/main/java/com/pixulse/machines/register/MATERegistryInit.java) 末尾（精炼石油桶之后、配方之前）依次注册 [MATEItems.registerGraviticItems](../src/main/java/com/pixulse/machines/register/MATEItems.java)（`gravitic_link_card`、`gravitic_alloy_ingot`、`singularity_core`）和 [MATEBlocks.registerGraviticBlocks](../src/main/java/com/pixulse/machines/register/MATEBlocks.java)（9 个方块、6 个 TileEntity、4 个 `registerTileEntityData` 与 3 套 `MultiblockPattern`）。[S2COpenMachineGui](../src/main/java/com/pixulse/machines/network/S2COpenMachineGui.java) 使用 `GUI_GRAVITIC_COLLAPSER = 9`、`GUI_GRAVITIC_PYLON = 10`、`GUI_GRAVITIC_TRANSMITTER = 11`；由于 MITE 1.6.4 `Packet105UpdateProgressbar` 仅传 16 位有符号短整型，超出 `32,767` 的势能、流体与坐标均通过 `RustedEnergySyncTracker.addValues()` 32 位同步。
- **三套多方块与渲染**。[GraviticCollapserStructure](../src/main/java/com/pixulse/machines/gravitic/GraviticCollapserStructure.java) 为 `5×6×5` 主井（66 实体块 + 84 空气，奇点位于控制器基准偏移 `(0, +2.5, +2)`）；为防止 `Y=0` 外圈 15 格 `R` 槽位与可变仓方块重叠闪烁，`shouldHideWhenFormed()` 仅隐藏 `Y=1..5` 的外壳、线圈与聚焦极，`Y=0` 外圈外壳与三类仓保留各自方块模型。主井扫描水平半径 `4.0~7.5`、高差 `-1~+2` 内 8 座 `1×5×1` [引力投射塔](../src/main/java/com/pixulse/machines/gravitic/GraviticPylonStructure.java) 闭合囚笼，并要求 `16384.0D`（`getMaxRenderDistanceSquared()`）大视距防裁剪。
- **跨维登记表**。地下世界地幔（`BlockMantleOrCore.isMantle`）与下界地狱地核（`BlockMantleOrCore.isCore`）上的 `3×5×3` [跨维引力发射站](../src/main/java/com/pixulse/machines/gravitic/GraviticTransmitterStructure.java) 在完成一次性点火爆能（20,000 / 50,000 RE）后，于主世界 `Dimension 0` 的 `WorldSavedData` [GraviticLinkRegistry](../src/main/java/com/pixulse/machines/gravitic/GraviticLinkRegistry.java)（键 `mate_gravity_links`）生成唯一 `UUID`。不强加载异界区块，单座发射站最多同时供应 4 座主世界投射塔；回到异界区块加载并检测到拆件或地质失效时实时吊销。详细设计与分期配方见 [引力坍缩阵列设计书](gravitic-collapser-design.md)。

## EMI 多方块蓝图

- **入口与客户端隔离**。[MultiblockEmiRecipe](../src/main/java/com/pixulse/machines/client/emi/MultiblockEmiRecipe.java) 在所有 13 项多方块配方页（含水车 `3×3`/`5×5`/`7×7`、经典机器与引力坍缩阵列三套结构）提供 `投影蓝图` / `取消蓝图` 按钮。客户端状态与渲染集中在 `com.pixulse.machines.client.blueprint` 包下（[MultiblockBlueprint](../src/main/java/com/pixulse/machines/client/blueprint/MultiblockBlueprint.java)、[MultiblockBlueprintManager](../src/main/java/com/pixulse/machines/client/blueprint/MultiblockBlueprintManager.java)、[MultiblockBlueprintRenderer](../src/main/java/com/pixulse/machines/client/blueprint/MultiblockBlueprintRenderer.java)、[MultiblockBlueprintHud](../src/main/java/com/pixulse/machines/client/blueprint/MultiblockBlueprintHud.java)），仅在 [MATEModels.register](../src/main/java/com/pixulse/machines/client/MATEModels.java)（已通过 `!FishModLoader.isServer()` 守护）中向 `Handlers.Keybinding` 与 `Handlers.Tick` 注册，不在专用服务端加载。
- **渲染与 HUD 注入点**。[BlueprintWorldRenderMixin](../src/main/java/com/pixulse/machines/mixin/client/BlueprintWorldRenderMixin.java) 注入 `EntityRenderer.renderWorld` 的 `renderRainSnow(F)V` 调用前，先用 `JsonBlockModelManager.INSTANCE.renderBlockAsItemGeometry` 绘制 `0.56×` 微缩预览方块，再绘制半透明全息线框、空气/错位红框警示与引力坍缩仪 8 座投射塔地面参考点；[BlueprintHudMixin](../src/main/java/com/pixulse/machines/mixin/client/BlueprintHudMixin.java) 注入 `GuiIngame.renderGameOverlay` `TAIL` 使用 `MateGuiRenderer` 绘制深色玻璃进度面板。
- **交互约定**。瞄准已放置控制器方块时自动吸附并读取其 `metadata & 3` 朝向；按 `V` 锁定并自动进入逐层引导（`Auto`），`H` 旋转 `90°`（`Shift+H` 切换基础/高级框架），`[` / `]` 逐层翻页（`Shift` 切换全层/自动层），`Shift+V` 清除；当锁定锚点满足成型标记（`FORMED = 4` 或水车 `radius() >= wheelRadius`）时短暂提示后自动清除。
