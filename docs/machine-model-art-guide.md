# 机器模型与像素风贴图规范

本规范适用于 Machines Are Too Easy 中的所有 `.bbmodel` 机器模型（[animated 模型目录](../src/main/resources/assets/machines_are_too_easy/models/animated)）、配套方块破坏粒子贴图（`textures/blocks/<machine>.png`），以及 `assets/machines_are_too_easy/` 下的工业方块与物品像素纹理。

目标是在保留本项目**铸铁、紫铜、黄铜、耐火砖与陶瓷**工业质感的前提下，严格守住 Minecraft `16px / 方块` 像素网格可读性。用实体层次、明暗色块和局部像素簇交代机器的构造。

## 已验收的项目风格基准

新机器和工业贴图以用户确认的[基础合金炉模型](../src/main/resources/assets/machines_are_too_easy/models/animated/basic_alloy_furnace.bbmodel)及其[破坏粒子贴图](../src/main/resources/assets/machines_are_too_easy/textures/blocks/basic_alloy_furnace.png)为项目内的视觉基准。开工前先打开模型和内嵌贴图。下图是这版的离线预览，从左上顺时针依次为待机、点燃、右侧和背面。

![基础合金炉风格基准，含待机、点燃、背面和右侧](images/basic-alloy-furnace-style.png)

| 合金炉基准 | 在其他机器上沿用 |
| --- | --- |
| **承重结构**。宽而深的铸铁底板托住内缩铜座，铜沿重新伸出，竖卡箍跨过铜沿并落在底板上。 | 先搭承重链，再搭工作件。台阶、托板和卡箍在侧视图中应占据真实体积。按设备功能调整尺寸和位置，保留底座、过渡和工作件之间的前后层次。 |
| **材质分块**。蓝灰铁贯穿底板、卡箍和上部罩壳。紫铜作为成块的结构材质，集中在下壳、炉口和法兰。 | 按材料和部件分配面积。金属设备优先用蓝灰铁连起承重件、护罩和卡箍，再用一块暖色或浅色标出工作部件。木、砖、陶瓷按功能选材，沿用相同的明暗层次。 |
| **细节密度**。炉帽保留大片连续深色面。较亮的铜色以短成组像素落在折边和出料唇，铜沿下面有连续的接触暗带。 | 大面先画主色和阴面。顶光以短簇沿实体转折收束，遮挡处用暗带压出接触。避免让整圈描边、均匀铆钉或铺满的纹理打碎主色块。 |
| **功能识别**。北面是退进去的炉口和出料唇。顶面投料槽与排气口分开，左右面和背面的检修件各有轮廓。待机时仍能读出炉口，点燃时全机最亮的颜色落在炉膛内。 | 用相应的进出料口、检修件、格栅或接口区分各面。把最高亮度留给该机的主要工作件或运行状态。 |

机器方块与物品的小贴图沿用配套模型的色块和亮暗顺序。合金炉粒子图压缩了深铁罩壳、暖铜腰部和深铁底边，仍能看出原模型的材质分布。

## Oritech 参考拆解

样本取自 `oritech-2.0.0-exp16.jar`。对照 `assets/oritech/geckolib/models/block/models/*.geo.json` 的分件尺寸、`assets/oritech/textures/models/*.png` 的原始 UV 图，以及手册中 `assets/oracle_index/books/oritech/assets/oritech/item/` 的整机图。

| 参考 | 读图要点 |
| --- | --- |
| `powered_furnace`、`centrifuge`、`pipe_booster` | 复用同一套底盘比例。前两者下部依次为 `14×2×14` 底板、`12×3×12` 内缩腰身、`14×2×14` 锁环和 `12×2×12` 上台。侧面的深色立夹跨过数层，和暖色壳体形成整块的明暗对比。上半部分分别露出热柱、管阵和转轴。 |
| `pulverizer`、`basic_generator` | 同样用暗底板托住暖色箱体。粉碎机把浅色压辊和外壳分开，发电机把最亮的热源收在深色上盖中。一个用宽浅色面说明工作部件，一个用小面积高亮说明热源，两者的亮部面积取决于部件。 |
| `foundry`、`assembler`、`industrial_chiller` | 熔铸机的平台分段承托罐体和悬臂。装配机的屏幕、台面、工具区各占一块面。冷却机在同一底盘上并置冷却罐和暖色机箱。大型设备以占地和分件位置呈现功能分区，每一区有自己的主色块和接口。 |
| `pump`、`steam_engine`、`item_pipe`、`energy_pipe` | 泵以分立的脚和支杆托住摇臂，蒸汽机以长底盘承托倾斜缸体。物流部件沿轴向留出连续色带，把对比集中在接头和端面。 |

画本项目机器时，先在正面和三个侧面定出承重件、工作件、接口各自占的位置。外伸底板、台阶、夹具和支脚用整像素几何构成轮廓。画贴图时，先按部件分配成块的明暗和冷暖，再把有方向的短像素簇放在转角、接合处和磨损边。高光可以在转角截断，阴影在夹具压住的位置加深。检修口、格栅和铆钉按功能落位，避免在每一面重复同一圈边框和四角点。

合金炉可从 `powered_furnace` 借底盘的收放比例，从 `foundry` 借熔铸部件的分区。固体燃料发电机可从 `basic_generator` 借深色罩体围住热区的做法。加工站可从 `assembler` 借台面与操作区的分割。各机器继续使用本项目的材料色阶和 `1:1` UV 密度。

---

## 一、几何建模硬约束（对齐 16px 方块网格）

- **整像素方块单位（1 方块 = 16 单位）**：所有 cube 的 `from` / `to` 尺寸应尽量取整（如 `14×2×14`、`12×3×12`、`4×8×2`、`1×8×1`、`2×6×1`）。避免 `2.04`、`1.58`、`1.4×6.0×0.8`、`0.1` 这类小数尺寸导致贴图像素拉扁或出现亚像素细条。
- **防 Z-Fighting**：仅在两个共面几何确实贴合重叠时使用极小偏移或 `inflate`（`0.01`～`0.02`），且**保持该面 UV 跨度仍为整数**，不要为了躲闪而把 cube 整体做成奇怪小数。
- **轮廓层级**：单方块或小型机器按四层搭建剪影：
  1. 承重底座（如 `14×2×14` 倒角底板）
  2. 核心炉体 / 腔室（内缩 `12×3×12` 等形成腰线）
  3. 结构卡扣、框架、管道或散热片（外凸 `1px～2px` 建立体积转折）
  4. 视觉焦点（炉门、熔池核心、RE 指示灯、仪表盘）
- **RIC `BlockbenchModels` 接入约定**：
  - `meta` 固定为 `"format_version": "5.0"`、`"model_format": "free"`、`"box_uv": false`（逐面 Per-Face UV）。
  - 模型正面默认朝北（`-Z`），与 [BasicAlloyFurnaceRenderer](../src/main/java/com/pixulse/machines/client/BasicAlloyFurnaceRenderer.java)  的水平旋转约定一致。
  - 状态切换显隐使用 `idle_` / `lit_` 节点命名前缀配合 `BlockbenchAppearance`。
  - 世界与手持渲染使用 `JsonModelRenderType.CUTOUT`：贴图像素只允许**完全不透明（`alpha = 255`）**或**完全透明（`alpha = 0`）**，禁止使用半透明 Alpha 渐变。

---

## 二、UV 映射铁律（严格 1:1 像素密度）

- **铁律：`1 贴图像素 = 1 方块单位（1/16 方块）`**
  - 对实际物理尺寸为 `W × H`（方块单位）的任意面，其 UV 跨度 `|u2 - u1| × |v2 - v1|` **必须严格等于 `W × H`**（即 `1.0 × 1.0`；仅在极少数无法取整的斜向或动画过渡件上允许 `[0.85, 1.15]` 容差）。
  - **严禁**把一张通用 `16×16` 色卡硬塞进 `14×2`、`10×1`、`1×8`、`2×2` 等窄面或小面中。
- **整数 UV 坐标**：所有 `[u1, v1, u2, v2]` 必须使用精确整数（如 `[0, 0, 14, 2]`）。禁止使用 `[0.1, 0.1, 15.9, 15.9]` 这类小数内缩 hack。
- **画布尺寸与元数据一致性**：
  - 常规单方块机器优先 `64×64`；结构较复杂的多部件单方块或小型多方块用 `128×128`（大型多方块上限 `256×256`）。
  - `resolution.width/height`、`textures[0].width/height`、`textures[0].uv_width/uv_height` 以及内嵌 PNG 的实际像素宽高四者必须完全一致。
- **对称复用 vs 功能独立**：
  - 几何尺寸完全一致的对称结构件（如 4 个相同角柱/卡扣、底板四侧边）**应当复用同一块尺寸完全匹配的 UV 区域**（可通过交换 `u1`/`u2` 做水平镜像），在省出贴图空间的同时保证零拉伸。
  - 具有辨识度的功能面（正面面板、炉膛口、状态灯、背面管路汇流排）**必须分配独立 UV 区域**。
  - 被相邻实体完全遮挡的内部隐藏面直接设为 `"texture": null`。
- **透明留白**：未占用的贴图空白区域保持全透明 `RGBA(0, 0, 0, 0)`，不要铺满深色底色，便于直观检查 UV 岛边界与实际占位率。

---

## 三、本项目统一工业配色表（MATE Palette）

### 克制原则（2 主材 + 1 强调色）

- 每台机器最多选取 **2 种主结构材质**（最常见为**铸铁蓝灰 + 工业紫铜/黄铜**，或**铸铁蓝灰 + 耐火砖**）+ **1 种功能强调色**（**炉火橙黄**或 **RE 青绿**）。
- **单张贴图色数预算**：`64×64` 控制在 **16～30 色**，`128×128` 控制在 **20～42 色**。每种材质用少量明确的主面、阴面和高光色阶，极深色留给内腔和接触阴影，最亮色留给局部高光。合金炉基准为 `64×64`、**18 色**。若单方块机器超过 **48 色**，通常意味着存在随机噪点或非像素风平滑渐变。
- 禁止在同一台机器上混入与工业主题无关的色相（如深绿条纹、婴儿蓝顶框、黑紫噪点块）。

### 本项目标准色阶（取自现有方块、物品与 GUI 主题）

| 材质 / 用途 | 色阶（由暗到亮，十六进制） | 项目基准来源 |
| --- | --- | --- |
| **铸铁 / 工业蓝灰钢**（底座、机壳、框架、卡扣） | `#161a20`（极深缝隙/内腔）→ `#252b32`（1px 暗边框/深槽）→ `#343c45`（暗面/内框）→ `#39434c`（主底色）→ `#4b5766`（中亮面/斜撑）→ `#566271`（外框/面板亮面）→ `#667484`（顶边 1px 高光/铆钉点） | [iron_frame.png](../src/main/resources/assets/machines_are_too_easy/textures/blocks/iron_frame.png)、[generator_controller.png](../src/main/resources/assets/machines_are_too_easy/textures/blocks/generator_controller.png)、[power_outlet.png](../src/main/resources/assets/machines_are_too_easy/textures/blocks/power_outlet.png)、[basic_alloy_furnace.bbmodel](../src/main/resources/assets/machines_are_too_easy/models/animated/basic_alloy_furnace.bbmodel) |
| **浅铁 / 锡质饰条**（护板、散热鳍片、仪表圈） | `#465963` → `#627c86` → `#7b929b` → `#aebfc4` | [iron_plate.png](../src/main/resources/assets/machines_are_too_easy/textures/items/iron_plate.png)、[tin_ingot.png](../src/main/resources/assets/machines_are_too_easy/textures/items/tin_ingot.png) |
| **工业紫铜**（法兰、管道、导热件、线圈） | `#592814`（极暗阴影）→ `#84442e`（暗面/箍圈）→ `#a5552f` / `#b76b44`（主色）→ `#d78254`（中亮面）→ `#eaad73`（1px 高光带） | [copper_plate.png](../src/main/resources/assets/machines_are_too_easy/textures/items/copper_plate.png) |
| **黄铜**（阀门、精密接口、表圈） | `#5c3e0c` → `#957329` → `#cfa945` → `#e2c35e` → `#fff0a2` | [brass_ingot.png](../src/main/resources/assets/machines_are_too_easy/textures/items/brass_ingot.png)、[brass_plate.png](../src/main/resources/assets/machines_are_too_easy/textures/items/brass_plate.png) |
| **耐火砖**（炉膛内衬、蓄热砌砖） | 砖缝 `#6c5e55`；砖体 `#93765e` → `#9b7d62` → `#ac9074` → `#bca288` | [refractory_bricks.png](../src/main/resources/assets/machines_are_too_easy/textures/blocks/refractory_bricks.png) |
| **陶瓷米白**（绝缘子、接口背板、表盘） | `#86745f` → `#a59372` → `#ccb897` → `#e8d9b6` | [ceramic_insulator.png](../src/main/resources/assets/machines_are_too_easy/textures/items/ceramic_insulator.png)、[power_outlet.png](../src/main/resources/assets/machines_are_too_easy/textures/blocks/power_outlet.png) |
| **木构**（仅早期手工设备，如加工台） | `#26180e` → `#412616` → `#733e22` → `#826238` → `#b08c58` → `#c29d62` | [processing_station.bbmodel](../src/main/resources/assets/machines_are_too_easy/models/animated/processing_station.bbmodel)、[processing_station.png](../src/main/resources/assets/machines_are_too_easy/textures/blocks/processing_station.png) |
| **炉火 / 熔融核心**（运行态高热强调色） | `#5c190c` → `#8f2514` → `#c93822` → `#e06c3a` → `#f0a341` → `#ffeca7` | [MateGuiTheme.java](../src/main/java/com/pixulse/machines/client/gui/MateGuiTheme.java)（`FLAME_FILL`）、[basic_alloy_furnace.bbmodel](../src/main/resources/assets/machines_are_too_easy/models/animated/basic_alloy_furnace.bbmodel) |
| **RE 能源 / 状态指示**（能源灯、能量槽点缀） | `#1f3c39`（待机暗青）→ `#2f665e` → `#4ca89a`（充能主色）→ `#8ed6c8`（高光） | [MateGuiTheme.java](../src/main/java/com/pixulse/machines/client/gui/MateGuiTheme.java)（`ENERGY_FILL`） |
| **工业暖白灯**（照明亮态） | `#c08842` → `#ffeca7` | [industrial_lamp_lit.png](../src/main/resources/assets/machines_are_too_easy/textures/blocks/industrial_lamp_lit.png) |

---

## 四、像素风绘制技法（杜绝噪点与塑料感）

- **大色块与局部像素簇**：金属大面先画连续的亮面、主面和阴面。用成组短线刻画折边，用沿接缝走向的像素簇刻画擦痕和磨损。禁用遍布整面的 `±1～3 RGB` 随机噪点与程序化平滑渐变。
- **色相偏移（Hue Shifting）**：暗部不仅压低亮度，还要微偏冷/深（铸铁向深蓝灰 `#252b32` / `#161a20` 偏移，紫铜向深锈红褐 `#84442e` / `#592814` 偏移）；高光微提暖或亮（铜高光 `#eaad73`、铁高光 `#667484`）。
- **统一顶光与烘焙接触阴影（AO）**：以朝上的实体折边和受光转角决定高光的位置与长度。法兰、卡扣和管道的遮挡处画紧贴部件的接触阴影。
- **常用 1px～2px 工业母题**：
  - **面板收边**：凹入的检修盖可用 1px 暗缝（`#252b32`），在受光的折边用短亮线（`#566271`）提示厚度。
  - **铆钉 / 螺栓**：在实际固定位置点 1px 高光（`#667484`），紧贴下方或外侧配 1px 暗影（`#252b32`）。
  - **散热格栅**：1px 深槽（`#161a20`）与 1px 金属条（`#4b5766`）交替排列，外框用 `#252b32` 收口。
  - **铜管 / 圆柱体**：沿轴向画 3～4 条清晰纵向色带（`#84442e → #b76b44 → #eaad73 → #a5552f`），管箍与转折处加 1px `#592814` 暗环。
  - **炉芯 / 熔池**：由外向内同心阶梯像素块（`#8f2514 → #c93822 → #e06c3a → #f0a341 → #ffeca7`），边缘保持硬朗像素转折，禁用柔边羽化。
  - **透明观察窗（`CUTOUT`）**：中间全透明 `alpha = 0`，四周 1px 金属边框，仅在角落斜向点 1～2px `#aebfc4` 反光点。
- **配套破坏粒子贴图**：MITE 原生 `EntityDiggingFX` 通过 `block.getIcon(0, metadata)`（即 `registerBlock` 注册的 `blockIcon`）获取破坏与敲击粒子。每台采用 Blockbench 渲染的机器都**必须**按 `registerBlock` 贴图名提供 `textures/blocks/<machine>.png`。将机体主要材质和结构带压缩到 `16×16`，从模型取色，并按实际结构选择要保留的细节。同步在 `models/block/<machine>.json` 的 `"particle"` 中指向 `machines_are_too_easy:blocks/<machine>`。

---

## 陶瓷管道

参考 [Pipez 的管道展示](https://www.curseforge.com/minecraft/mc-mods/pipez/gallery)中用管身颜色标出输送用途的做法，以及 Mekanism 用护壳和内部工作件分层的做法（[物品](https://wiki.aidancbrady.com/wiki/Logistical_Transporter)、[流体](https://wiki.aidancbrady.com/wiki/Mechanical_Pipe)、[电力](https://wiki.aidancbrady.com/wiki/Universal_Cable)）。两种内芯都使用现有陶瓷绝缘件，管身沿用各自的陶瓷釉面和用途色带，内芯金属从端面可见。

| 用途 | 管身识别 | 敞开端面及物品截面 |
| --- | --- | --- |
| 物品 | 4px 琥珀宽带，沿用工业紫铜色阶 `#a5552f`、`#eaad73`。 | 方形暗槽。 |
| 流体 | 4px 蓝色流道，使用亮蓝 `#7da9c4` 和深蓝 `#385c7a`。 | 圆角暗孔。 |
| 电力 | 两条 1px 青绿导电线 `#4ca89a`，中间隔 2px 深青绝缘槽 `#1f3c39`。 | 成对导体。 |

| 内芯 | 陶瓷护壳 | 截面金属 |
| --- | --- | --- |
| 黄铜 | 暖米白，主面 `#ccb897`，高光 `#e8d9b6`，暗面 `#a59372`。 | 黄铜 `#957329`、`#e2c35e`。 |
| 动力秘银 | 冷蓝灰，主面 `#7b929b`，高光 `#aebfc4`，暗面 `#627c86`。 | 取动力秘银锭已有的红色阶 `#7a202d`、`#dc4c54`。 |

- 管身为 6px 宽。直管未连接的轴向端面与物品模型共用内芯截面。三轴直管的色带沿管轴贯通并在方块边界对齐。转角、三通和其他分支共用同宽的纯色陶瓷中心，各支路的色带在交汇处收住。
- 设备端才加 8px 宽、2px 厚的蓝灰法兰。未配置时是灰色接缝，黄铜接口用金色 `#e2c35e`，动力秘银接口用红色 `#dc4c54`，抽取标记朝管身，输入标记朝设备，断开时法兰和接管一并收起。
- 模型用 RIC JSON multipart 选择三轴管身及转角、分支贴图，统一使用整像素且保持 `1:1` UV。每张 `16×16` 管道贴图最多 16 色，包含透明留白。并排检查六种成品在三轴直连、转角、三通、设备端以及物品栏的识别度，再放大核对接缝与箭头方向。

## 五、生成后自动验收清单与检查脚本

每次生成或修改 `.bbmodel` 后，**必须**运行下面这条纯标准库 Python 3 检查脚本（不依赖 `PIL`/第三方库），并打开导出的 6× 最近邻放大图目视检查：

```bash
python3 - <<'EOF' <path/to/model.bbmodel> [optional_zoom_out.png]
import sys, json, base64, zlib, struct
from collections import Counter

if len(sys.argv) < 2:
    print("Usage: check.py <model.bbmodel> [zoom_out.png]")
    sys.exit(1)

bb_path = sys.argv[1]
zoom_out = sys.argv[2] if len(sys.argv) > 2 else None

with open(bb_path) as f:
    d = json.load(f)

res = d.get("resolution", {})
tex0 = (d.get("textures") or [{}])[0]
src = tex0.get("source", "")
assert src.startswith("data:image/png;base64,"), "textures[0] missing embedded PNG"
png_bytes = base64.b64decode(src.split(",", 1)[1])

def decode_png(data):
    assert data[:8] == b"\x89PNG\r\n\x1a\n"
    pos, idat, plte, trns = 8, bytearray(), None, None
    w = h = ct = 0
    while pos < len(data):
        ln = struct.unpack(">I", data[pos:pos + 4])[0]
        tp = data[pos + 4:pos + 8]
        ck = data[pos + 8:pos + 8 + ln]
        pos += 12 + ln
        if tp == b"IHDR":
            w, h, bd, ct, _, _, _ = struct.unpack(">IIBBBBB", ck)
            assert bd == 8, "Only 8-bit PNG supported"
        elif tp == b"PLTE":
            plte = [tuple(ck[i:i + 3]) for i in range(0, len(ck), 3)]
        elif tp == b"tRNS":
            trns = ck
        elif tp == b"IDAT":
            idat.extend(ck)
        elif tp == b"IEND":
            break
    raw = zlib.decompress(bytes(idat))
    bpp = {0: 1, 2: 3, 3: 1, 4: 2, 6: 4}[ct]
    stride = w * bpp
    rec = bytearray(h * stride)
    for y in range(h):
        ft = raw[y * (stride + 1)]
        row = raw[y * (stride + 1) + 1:(y + 1) * (stride + 1)]
        o = y * stride
        for x in range(stride):
            a = rec[o + x - bpp] if x >= bpp else 0
            b = rec[o - stride + x] if y > 0 else 0
            c = rec[o - stride + x - bpp] if (x >= bpp and y > 0) else 0
            v = row[x]
            if ft == 1: v = (v + a) & 255
            elif ft == 2: v = (v + b) & 255
            elif ft == 3: v = (v + ((a + b) >> 1)) & 255
            elif ft == 4:
                p = a + b - c
                pa, pb, pc = abs(p - a), abs(p - b), abs(p - c)
                pr = a if (pa <= pb and pa <= pc) else (b if pb <= pc else c)
                v = (v + pr) & 255
            rec[o + x] = v
    px = []
    for y in range(h):
        for x in range(w):
            i = y * stride + x * bpp
            if ct == 6: px.append((rec[i], rec[i + 1], rec[i + 2], rec[i + 3]))
            elif ct == 2: px.append((rec[i], rec[i + 1], rec[i + 2], 255))
            elif ct == 3:
                r, g, b = plte[rec[i]]
                a = trns[rec[i]] if (trns and rec[i] < len(trns)) else 255
                px.append((r, g, b, a))
            elif ct == 4: px.append((rec[i], rec[i], rec[i], rec[i + 1]))
            else: px.append((rec[i], rec[i], rec[i], 255))
    return w, h, px

def write_png_rgba(path, w, h, px):
    def ck(t, b):
        return struct.pack(">I", len(b)) + t + b + struct.pack(">I", zlib.crc32(t + b) & 0xffffffff)
    raw = bytearray()
    for y in range(h):
        raw.append(0)
        for x in range(w):
            raw.extend(px[y * w + x])
    ihdr = struct.pack(">IIBBBBB", w, h, 8, 6, 0, 0, 0)
    with open(path, "wb") as f:
        f.write(b"\x89PNG\r\n\x1a\n" + ck(b"IHDR", ihdr) + ck(b"IDAT", zlib.compress(bytes(raw), 9)) + ck(b"IEND", b""))

pw, ph, pixels = decode_png(png_bytes)
print("Model:", bb_path)
print("  Resolution:", res, "| tex0:", (tex0.get("width"), tex0.get("height")), "uv:", (tex0.get("uv_width"), tex0.get("uv_height")), "| PNG:", (pw, ph))
assert (res.get("width"), res.get("height")) == (pw, ph), "Resolution mismatch with PNG!"
assert (tex0.get("uv_width"), tex0.get("uv_height")) == (pw, ph), "tex0 uv_width/height mismatch with PNG!"

semi_alpha = sum(1 for p in pixels if 0 < p[3] < 255)
opaque = [p[:3] for p in pixels if p[3] == 255]
uniq_rgb = len(set(opaque))
print("  Opaque: %d/%d (%.1f%%) | Semi-alpha: %d | Unique RGB: %d" % (len(opaque), pw * ph, 100.0 * len(opaque) / (pw * ph), semi_alpha, uniq_rgb))

bad_uv_ratio, frac_uv, frac_dim = [], [], []
for e in d.get("elements", []):
    nm = e.get("name", "<unnamed>")
    fr, to = e.get("from", [0, 0, 0]), e.get("to", [0, 0, 0])
    sz = [abs(to[i] - fr[i]) for i in range(3)]
    for i, s in enumerate(sz):
        if abs(s - round(s)) > 1e-4:
            frac_dim.append((nm, round(sz[0], 3), round(sz[1], 3), round(sz[2], 3)))
            break
    dims = {"north": (sz[0], sz[1]), "south": (sz[0], sz[1]), "east": (sz[2], sz[1]), "west": (sz[2], sz[1]), "up": (sz[0], sz[2]), "down": (sz[0], sz[2])}
    for fn, fd in e.get("faces", {}).items():
        if not fd or fd.get("texture") is None:
            continue
        uv = fd.get("uv", [0, 0, 0, 0])
        if any(abs(v - round(v)) > 1e-4 for v in uv):
            frac_uv.append((nm, fn, uv))
        uw, uh = abs(uv[2] - uv[0]), abs(uv[3] - uv[1])
        bw, bh = dims.get(fn, (0, 0))
        if bw > 0 and bh > 0:
            rx, ry = uw / bw, uh / bh
            if not (0.8 <= rx <= 1.25 and 0.8 <= ry <= 1.25):
                bad_uv_ratio.append((nm, fn, round(bw, 2), round(bh, 2), round(uw, 2), round(uh, 2), round(rx, 2), round(ry, 2)))

print("  Non-integer cube sizes:", len(frac_dim), frac_dim[:6])
print("  Non-integer UV coords:", len(frac_uv), frac_uv[:6])
print("  UV ratio outside [0.8, 1.25]:", len(bad_uv_ratio), bad_uv_ratio[:8])

if zoom_out:
    scale = 6
    out_px = [pixels[(y // scale) * pw + (x // scale)] for y in range(ph * scale) for x in range(pw * scale)]
    write_png_rgba(zoom_out, pw * scale, ph * scale, out_px)
    print("  Wrote 6x nearest-neighbor preview:", zoom_out)
EOF
```

### 验收标准

- `Non-integer UV coords` 必须为 `0`；
- `UV ratio outside [0.8, 1.25]` 必须为 `0`（理想为所有面严格 `1.0 × 1.0`）；
- `Semi-alpha` 必须为 `0`（适配 `CUTOUT` 渲染）；
- `Unique RGB` 控制在预算内（`64×64` ≤ 30 色，`128×128` ≤ 42 色，上限不超过 48 色）；
- 目视检查导出的 `zoom_out.png`。确认色块和短像素簇边缘清楚，接触暗带紧贴部件，贴图与配套破坏粒子色板一致。
- 用同样尺度和照明并排查看新模型与合金炉基准的整机预览，至少检查正面斜视和背面斜视。有状态变化时对照待机和运行态。先缩小看剪影、底座承重、主材分区与工作焦点，再放大查看折边和接缝。确认正面朝北（`-Z`），`idle_` / `lit_` 节点正确切换，卡箍和底板交界处无重叠闪烁。

### 反面案例备忘（重构前 `basic_alloy_furnace.bbmodel` 问题）

1. 所有不同尺寸的块面都直接套用了 `16×16` 通用色块（`[0.1, 0.1, 15.9, 15.9]`），`1×8` 立柱横向过采样达 **15.8 倍**，完全失去像素颗粒感；
2. 画布只画了 8 块方正色卡、下半全填实底色，共 **58 色**含大量近色随机噪点，且混入深绿、婴儿蓝、黑紫等无关色相；
3. 存在 `2.04`、`1.58`、`1.4×6.0×0.8`、`0.1` 等小数几何尺寸。
