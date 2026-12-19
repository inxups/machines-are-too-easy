# Fish Example Mod

MATE 客户端和服务端均需安装 InxvsCore 0.9.0 或更高版本。请将 InxvsCore 的模组 JAR 放入 `mods` 目录。

机器界面、指南书和蓝图 HUD 复用 InxvsCore 的客户端绘制 API。字体、高清显示和视口 Mixin 由 InxvsCore 提供。请搭配迁移后的 MATE 使用，避免旧版 MATE 再次缩放视口。可用 JVM 参数 `-Dinxvscore.display=false` 关闭窗口适配。开发时可用 `-PinxvsLwjgl293=false` 禁用 LWJGL 版本覆盖，原有 `mateLwjgl293` 和 `mateRetina` 参数仍可用。

悬停物品并长按 G 半秒打开全屏指南。左侧按模组和分区浏览，点击“目录”可收起物品列表。左右两栏独立滚动，支持滚轮和拖动滚动条。按 Esc、再次按指南键或点击“返回”回到原界面。指南交互和渲染由 InxvsCore 提供。MATE 在 `MATEGuide` 注册内容，`GuideIndex` 根据本模组配方和多方块结构生成索引。

指南正文按顺序显示结构、用途、制作配方和机器加工信息。工作台保留有序配方的空格，熔炉标注所需热量等级。每个物品页只列出能制得当前物品的配方，机器控制器页也遵循此规则。每组配方通过右上角的左右按钮独立翻页，悬停槽位可查看物品或流体用量。配方来自现有注册表，`MachineGuideRecipe` 负责将加工条件、流体和能耗转换为指南布局，指南无需安装 EMI。

多方块控制器的详情页直接显示搭建结构。左键拖动旋转，右键放大或还原，悬停方块查看名称。点击“成品”查看组装效果，用 + / - 逐层搭建，点击层号拉开或合拢各层。支持替换框架和切换水轮尺寸。

指南和 EMI 共用 InxvsCore 的 `StructureViewer` 控制分层、展开、尺寸、材料和投影，使用 `StructurePreview` 绘制。EMI 单独提供网格图和帮助页。MATE 的 `MultiblockBlueprint` 从 `MachinePattern` 生成各档框架布局，`MultiblockPreview` 提供水轮、风车和飞轮的特殊绘制。普通机器通过 `MultiblockMachineRenderer.preview` 选择模型、动画和外观。指南可在未安装 EMI 的情况下使用。

在指南书或 EMI 配方页点击“投影蓝图”，回到世界后用 V 锁定、H 旋转、[ 和 ] 切层，Shift + V 清除。Shift + H 切换可替换框架，Shift + [ 或 Shift + ] 切换全部层和自动层。MATE 在客户端初始化时调用 `BlueprintManager.register()`，两个入口共用 InxvsCore 的投影、按键和进度 HUD。MATE 的 `MultiblockBlueprint` 负责控制器朝向、成型检测、水轮部件、引力仓和塔位等机器规则。

## Setup

InxvsCore 0.9.0 目前仅在本地测试。先在相邻的 InxvsCore 项目运行 `./gradlew publishToMavenLocal`，再构建 MATE。Gradle 优先从本机 Maven 仓库解析此依赖。

使用 GitHub Packages 上已发布的版本时，在用户目录的 `~/.gradle/gradle.properties` 中设置 `gpr.user`（GitHub 用户名）和 `gpr.key`（具备 `read:packages` 权限的 classic PAT）。请勿将令牌提交到项目。

For setup instructions please see the [fish documentation page](https://minecraftistooeasy.github.io/pages/docs-navigation.html) that relates to the IDE that you are using.

项目内的方块、物品、事件、能源和多方块接入方式见 [MITE、FML 和 RIC 开发手册](docs/mite-ric.md)。

## License

This project is licensed under the [MIT License](LICENSE).

Some content refers to Fabric Example Mod
