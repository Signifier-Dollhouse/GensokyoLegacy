# 商店气泡台词

购买、收购和代加工成功后，商店随机显示一句对应台词，并播放原版物品拾取音效。
钱款或材料不足时，显示对应失败台词。成功和失败台词都持续 4 秒，以服务器结果为准。
失败商品的图标还会轻微左右抖动，持续 300 毫秒，最大位移为 1.5 像素并逐渐减弱。
购买成功时，对应商品图标播放一次原版快捷栏获取物品的拉伸动画，持续 5 tick。

## 数据包格式

台词存放在 `data/<命名空间>/gensokyolegacy/trade_speech/<路径>.json`。
它使用 `CodecRegistry.TRADE_SPEECH` 数据包注册表，随服务器注册表同步到客户端。
内置的 5 个通用台词池由 `TradeSpeechGen` 生成，路径为 `common/*.json`。
购买、收购和代加工的 9 句使用成功事件，另外 7 句使用钱款或材料不足事件。

下面的配置让霖之助和灵梦在成功出售面包或马铃薯后使用同一句话：

```json
{
  "trigger": "success",
  "characters": [
    "gensokyolegacy:morichika_rinnosuke",
    "gensokyolegacy:hakurei_reimu"
  ],
  "items": [
    {"item": "minecraft:bread"},
    {"item": "minecraft:potato"}
  ],
  "kind": "trade",
  "lines": [
    {"text": "谢谢惠顾，这些都是刚准备好的。"}
  ]
}
```

| 字段 | 用途 |
| --- | --- |
| `trigger` | 必填。`success`、`hover`、`insufficient_money`、`insufficient_materials` 或 `out_of_stock`。 |
| `characters` | NPC 实体类型 ID 列表。省略或空列表匹配所有 NPC。 |
| `offers` | 交易条目 ID 列表，如 `gensokyolegacy:reimu/sell_bread`。省略或空列表匹配所有交易。 |
| `items` | Minecraft 原料格式，支持物品、物品列表和标签。省略时匹配所有商品。 |
| `kind` | 可选。`trade` 为购买，`buying` 为收购，`processing` 为代加工。 |
| `priority` | 可选整数，默认为 `0`。数值较高的匹配配置优先。 |
| `lines` | 必填文本组件列表。支持 `text` 直接文本和 `translate` 翻译键。 |

同一列表内的 ID 满足任意一项即可；不同字段之间必须同时满足。
`items` 匹配 UI 中显示的商品：购买和代加工匹配产物，收购匹配第一项原料。
要区分同一种物品的不同配方、数据组件或售价，可使用 `offers` 精确指定交易。

优先级相同时，比较配置的限定程度。`characters`、`offers` 和 `items` 每个非空字段计 2 分，
`kind` 计 1 分。只从最高分配置中随机选台词；多个配置同分时合并台词池。
因此，NPC 或商品专属配置会覆盖同类型的通用配置。空 `lines` 不参与匹配。

钱款不足的配置使用同一套选择规则，只需将 `trigger` 改为 `insufficient_money`。
材料不足则改为 `insufficient_materials`。内置通用台词使用翻译键；中文在
`src/test/resources/gensokyolegacy/lang/zh_cn/trade_speech.json`，英文在 `GLLang.Trade`。
修改中文后运行 `organize.ResourceOrganizer`，修改生成器后运行 `runData`。

`hover` 仍可用于数据包自定义的商品介绍。进入商品槽位时选择一句，停留期间保持不变，离开后隐藏。
成功或失败台词暂时覆盖悬停介绍，4 秒后恢复。内置通用台词没有悬停介绍。
`out_of_stock` 用于库存耗尽；默认只抖动图标，数据包可为它补充台词。

## 显示与支付

`TradeSpeechBubble` 从妖精的 `textures/bubble/bubble.png` 读取左上角的 48×24 区域。
使用 3 像素边框分成九块绘制，只拉伸边缘和内部，不绘制尾巴。文字使用深色并自动换行。

商店保持原有居中位置。气泡只使用商店左侧的空白区域，最大宽度为 144 像素。
余量不足时缩窄气泡、减小文字和内边距，商店坐标保持不变。气泡不绘制在商品槽位上。

气泡以右边缘的中点为支点弹出，边框和文字整体缩放。动画持续 220 毫秒，
从正常尺寸的 60% 放大至约 104%，再回到 100%。曲线采用系数为 `1.70158` 的 `easeOutBack`。
布局按最大回弹尺寸预留屏幕边距。过高的气泡整体缩小，以保持在屏幕内；文字按最终布局换行。

每条新的成功或失败反馈都会重播动画，即使抽到相同台词。悬停台词首次出现、切换商品，
以及交易反馈结束后恢复悬停台词时，也会播放动画。交易反馈显示期间切换悬停商品，当前反馈继续播放。
动画从内容实际显示时开始，持续悬停不会反复触发。原有 4 秒显示时长包含入场动画，退出时直接隐藏。

字幕与对话框共用 `DialogTypewriter`，每 tick 显示 1.5 个 Unicode 码点。
气泡尺寸和换行按完整台词计算，再逐字绘制，展开期间保持布局稳定。
每隔随机 2～3 个非空白字符播放一次短音，每 tick 最多一次。
短音使用 NPC 的对话音色、`VOICE` 音量分类和 `0.15` 音量，并沿用对话框的半音变化。
新台词与弹出动画同时从头播放；气泡隐藏、字幕完成或商店关闭后停止触发短音。

物品提示框保持原有行为。抖动只作用于对应商品图标及数量，价格标签和点击区域保持原位。
购买成功的动画沿用 `Gui#renderSlot` 的缩放公式，以图标内的 `(8, 12)` 为中心，
横向压缩、纵向拉伸后恢复。数量文字不参与缩放；收购页显示的是交出的原料，不播放获取动画。

商品点击由 `TradeMenu` 在服务器执行。客户端发送商品点击，不预扣本地交易库存。
服务器发放物品并更新交易库存后，通过 `TradeFeedbackToClient` 返回成功事件；失败时返回原因。
消息包含菜单 ID，关闭菜单后的迟到消息会被忽略。反馈按顺序处理，每次成功交易播放一次音效。

服务器先检查库存，耗尽时返回 `out_of_stock`，再检查全部支付条件。全部支付不足时，再单独检查货币原料。
货币不足显示钱款台词；货币充足时显示材料台词。两者都不足时优先提示钱款。
硬币堆沿用 `CoinPurse` 的折算规则，非硬币货币仍按物品原料检查。失败交易不扣款、不消耗材料。

## 材质替换

新增的 `加工标签.png` 用于 `textures/gui/sprites/trade/price_processing.png`。
新增的 `御守.png` 用于 `textures/gui/container/talisman_pocket.png`；本次源文件与原有目标文件相同。
御守袋继续使用原有布局，代加工标签继续由 `TradeScreen` 的 `PRICE_PROCESSING` 引用。
