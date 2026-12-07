# 家记 UI 样式优化计划

- 日期：2026-11-14
- 范围：`homelog-frontend/src`（Vue 3 + Element Plus + SCSS）
- 定位：只谈**视觉样式**（颜色、排版、层次、组件皮肤、响应式、可访问性的视觉部分），不重复 [前端优化计划.md](./前端优化计划.md) 中已完成的接口/权限/性能项
- 依据：源码走查 + 生产构建产物检查 + WCAG 2.1 对比度计算

---

## 0. 一句话结论

视觉问题不是"缺设计"，而是**设计没有真正生效，并且生效的部分有四套**：
全局皮肤层因为 `:deep()` 用法错误，在生产 CSS 里是无效选择器；品牌色同时存在陶土红、亮橙红和文档里的蓝绿三套；断点、空状态、加载态、长辈模式各页各写一套。

所以本轮的顺序应该是：**先让主题层生效 → 再收敛组件语汇 → 最后修细节质感**。反过来先调页面细节，会在错误的底座上返工。

---

## 1. 现状诊断

### D1 全局组件皮肤层失效（最高优先级）

- 现象：`src/styles/index.scss:87-223` 用 `:deep(.el-button)`、`:deep(.el-card)`、`:deep(.el-table)` 等 20 余组规则重绘 Element Plus。
- 证据：`:deep()` 只在 SFC `<style scoped>` 中由 Vue 编译器展开；`index.scss` 是全局样式，会被原样输出。构建产物 `dist/assets/index-*.css` 中仍保留 **65 处** `:deep(`，浏览器把整条规则判为非法选择器并丢弃。
- 影响：按钮圆角与 hover、输入框 focus 光圈、卡片 header/body 内边距、表头底色、Tabs 指示条、Dialog 分栏、表单项间距、下拉阴影——**全部没有生效**，页面退回 Element Plus 默认皮肤（默认蓝、4px 圆角、20px 内边距）。
- 这也是"变量写得挺全，页面还是一股 Element 模板味"的直接原因。

### D2 品牌色存在三套

| 来源 | 色值 | 用途 |
| --- | --- | --- |
| `styles/variables.scss:3` | `#dd704e` | 声明的主色 |
| `layouts/DefaultLayout.vue` | `#e66b45` / `#d85d38` / `#fff0ea` / `#f7f2ec` | 侧栏选中、hover、底色 |
| `docs/ux/design-system.md:15` | `#008F73`（蓝绿） | 设计文档主色，与实际相反 |

- 全仓 `.vue` 文件内硬编码十六进制 **185 处**，其中大量与 token 重复或近似。
- 后果：同一屏能同时看到两种红；换品牌色要改几十个文件；新人按文档做出来是蓝绿色，与线上完全不同。

### D3 Element Plus 未做主题桥接

- `main.ts:5-6` 只引入 `element-plus/dist/index.css` 默认主题，全仓 **0 处** `--el-color-primary` 覆盖。
- 所有 `type="primary"`（19 处）、`el-switch` 开启态、`el-pagination` 选中页码、`el-radio` 选中态都是默认蓝 `#409eff`，与陶土红主色互相打架。
- 这也使 D1 的失效更明显：唯一被重绘的按钮边界也没了。

### D4 断点四套并存

| 文件 | 断点 |
| --- | --- |
| `DefaultLayout.vue` | 1023 / 1024 |
| `Dashboard.vue` | 980 / 640 |
| `ModuleList` `MessageCenter` `GlobalSearch` `RecordDetail` | 767 |
| `Login` `Register` | 1024 / 640 |
| `variables.scss` | 定义了 767 / 1023 / 1279 / 1439，但几乎没有调用 |

- 后果：1024–1279 区间布局跳变；平板横屏和 13 寸笔记本上侧栏、卡片栅格表现不一致。

### D5 空态 / 加载态 / 错误态各写一套

- 空态：首页是 DOM 手绘插画（房子、植物、气泡），列表页是 48px `el-icon`，搜索页是图标 + 建议列表，设置页是 `el-empty`。
- 加载态：详情/编辑/搜索用 `el-skeleton`；列表页把 `:loading` 传给 `el-table`（`el-table` 没有这个 prop，实际无效），首屏是白屏；首页没有 loading，数据回来前先闪一下"暂无待办"。
- 错误态：只有 toast，页面本身没有失败占位和重试入口。

### D6 长辈模式的 5 个设置项是装饰

- `Settings.vue:355-369` 的 `fontScale`、`buttonScale`、`spacingScale`、`voiceEnabled`、`highContrast` 只写入 `localStorage`，全仓没有任何读取点；真正生效的只有 `elderlyMode` 布尔值切换 `.elderly-mode` 类。
- 具体样式又靠每页补丁：`ModuleList:844`、`RecordDetail:817`、`Settings:927`、`MessageCenter:523`、`GlobalSearch:697`、`RecordEdit:482`、`DynamicFieldRenderer:521`，全部 `!important`。
- 后果：新增页面必然漏配；拖动滑块没有任何视觉反馈，用户会认为功能坏了。

### D7 关键文本对比度不达 WCAG AA（4.5:1）

| 组合 | 实测 | 结论 |
| --- | --- | --- |
| 品牌色文字 / 白底 | 3.23:1 | 不通过 |
| 白字 / 品牌色按钮底 | 3.23:1 | 不通过（15px 粗体也不够） |
| 白字 / FAB 渐变底 | 3.62:1 | 不通过 |
| 次要文字 `#7c746d` / 页面底 | 4.15:1 | 不通过 |
| 占位符 `#9c8d84` / 白底 | 3.20:1 | 不通过 |
| 警告徽标 `#e6a23c` / `#fffbe8` | 2.11:1 | 明显不通过 |
| 绿色徽标 / 浅绿底 | 3.75:1 | 不通过 |
| 正文 / 页面底 | 13.54:1 | 通过 |
| 侧栏菜单 / 侧栏底 | 5.54:1 | 通过 |

### D8 排版细节

- 字体栈里没有 `PingFang SC`、`HarmonyOS Sans`、`MiSans`、`Microsoft YaHei`，Windows 中文实际落到不可控回退。
- 没有 `tabular-nums`，日期、计数、时长在刷新/轮询时宽度跳动。
- `variables.scss` 定义了 9 档字号，页面里又散落 13/15/17/18/22/28 等自定义值；全局行高一律 1.6，标题偏松。

### D9 质感层面的"模板感"

- 边框与阴影叠加使用（卡片既有 1px 边框又有阴影），视觉发灰。
- hover 位移散落各处（`index.scss:94`、`DefaultLayout:367`、`ModuleList:682`），幅度 1–2px 不统一，列表整体会"抖"。
- 渐变至少 5 处（页面底、侧栏、主按钮、FAB、统计卡），冲淡了品牌色。
- `↗`、`›`、`＋`、`✦` 等字符与 Element 图标混用；图标尺寸 16/18/20/22 混用。

### D10 移动端与安全区

- `index.html:6` 使用 `maximum-scale=1.0, user-scalable=no`，禁止双指缩放，与"适老化"定位直接冲突。
- FAB 固定右下 28px，列表最后一条会被遮挡（`page-content` 没有底部留白）。
- 移动抽屉 78% 宽、无 `safe-area-inset`；表格在 768px 以下横向滚动且无提示，`fixed="right"` 操作列会压住内容。

---

## 2. 优化原则

1. **单一事实源**：颜色、圆角、间距、字号只在 token 文件出现；页面样式只允许引用 token。
2. **两层皮肤**：`element-theme`（Element Plus 变量桥接）→ `components`（Card/Table/Empty/Skeleton 等统一封装）→ 页面不再直接写 `:deep(.el-*)`。
3. **默认克制**：默认只有边框，hover 才升阴影；圆角收敛到 8 / 12 / 16 三档；同时最多一个强调色。
4. **动效短而稳**：120–200ms、`ease-out`，只改 `opacity` / `transform` / `box-shadow`，并遵循 `prefers-reduced-motion`。
5. **对比度是硬门槛**：正文与按钮 ≥ 4.5:1，大字号 ≥ 3:1；不靠"看起来还行"。
6. **可验证**：每条视觉规则都要能落到一个文件或一条 lint 规则，否则几周后又会分叉。

---

## 3. 分阶段计划

### Phase 0（0.5–1 天）让皮肤真正生效

> 状态：✅ 已完成（2026-11-14）。落地明细与验证数据见第 9 节。

| ID | 任务 | 做法 | 验收 |
| --- | --- | --- | --- |
| UI-01 | Element Plus 主题桥接 | 新增 `src/styles/element-theme.scss`：`:root` 覆盖 `--el-color-primary` 及 `light-3/5/7/8/9`、`dark-2`，同步 `--el-border-radius-base`、`--el-font-size-base`、`--el-box-shadow-light`；`main.ts` 在默认样式**之后**引入 | 主按钮、开关、分页选中、单选均为 `#dd704e`；focus 光圈为暖色 |
| UI-02 | 重写全局组件覆盖 | 把 `index.scss:87-223` 的 `:deep(...)` 全部改为真实选择器（`.el-button` 等），弹层类规则放全局、页面内规则放 scoped；删除重复声明 | 生产 CSS 中 `:deep(` 数量为 0；卡片 padding、按钮圆角、表头底色、Tabs 指示条肉眼可见生效 |
| UI-03 | 收敛 token | `variables.scss` 拆成「基础色阶 / 语义色 / 字号 / 间距 / 圆角 / 阴影 / 动效 / 层级」，同时输出 `:root` CSS 变量；删除 `#e66b45`、`#d85d38`、`#fff0ea`、`#f7f2ec` 等私生色 | `.vue` 内硬编码 hex 从 185 处降到 < 20 处（仅插画/图表保留） |
| UI-04 | 文档与代码对齐 | `docs/ux/design-system.md` 的蓝绿主色与代码二选一：建议按现有暖色体系更新文档，并注明"以 `variables.scss` 为准" | 文档色值与代码一致 |

> Phase 0 只改 4 个文件，但决定后面所有页面优化的上限。

### Phase 1（2–3 天）统一组件语汇

> 状态：✅ 已完成（2026-11-14）。落地明细见第 10 节；UI-07 为部分完成。

| ID | 任务 | 做法 | 验收 |
| --- | --- | --- | --- |
| UI-05 | 抽 5 个基础件 | `PageHeader`（面包屑+标题+描述+操作）、`AppCard`（统一 elevation/padding）、`EmptyState`（图标+标题+说明+主 CTA）、`AsyncState`（loading/empty/error/retry 四态）、`StatCard` | 各页不再各写空态与加载态 |
| UI-06 | 表格重做 | 去掉 `border + stripe`，改无竖线、行高 48、表头 12px 大写字距、首列主标题+次行摘要、操作列图标按钮 + tooltip；< 768px 切换为卡片列表 | 列表页与首页卡片风格一致；移动端无横向滚动 |
| UI-07 | 表单规范 | 标签统一右对齐 88px 或顶部对齐二选一；必填星号、帮助文案、错误文案位置固定；输入框高度 32/40 两档 | 详情/编辑/设置三处表单观感一致 |
| UI-08 | 列表页三视图 | 视图切换从 `el-select` 改为分段控件（Segmented），与筛选栏同层；三种视图共用同一张卡片与字段摘要 | 切换视图不跳动、不丢筛选 |
| UI-09 | 页面容器 | 内容区 `max-width: 1440px` 居中，表格页可撑满；统一 `padding: 24px`（<768 为 16px） | 2K 屏下行宽不超过 900px 阅读区 |
| UI-10 | 路由转场 | 内容区淡入 + 8px 上移 160ms；补 `scrollBehavior`（返回时恢复位置）；`reduced-motion` 下关闭 | 前进/后退不闪白、滚动位置可恢复 |

### Phase 2（2–3 天）细节质感

> 状态：✅ 已完成（2026-11-14）。落地明细与视觉验证见第 11 节。

| ID | 任务 | 做法 |
| --- | --- | --- |
| UI-11 | 排版系统 | 字体栈补 `PingFang SC / MiSans / HarmonyOS Sans / Microsoft YaHei`；数字与日期加 `tabular-nums`；字号收敛到 12/13/14/16/20/28 六档；标题行高 1.35、正文 1.6 |
| UI-12 | 间距节奏 | 以 4px 为基准，卡片内 16/20、区块间 24、页面 24/32；图标容器统一 32/36 两档 |
| UI-13 | 层级 | 默认 `border: 1px` 无阴影；hover 升到 `shadow-sm`；弹层 `shadow-lg`；阴影色改暖灰 `rgba(80,50,30,.08)`，不用纯黑 |
| UI-14 | 交互三态 | 统一 hover / active / focus / disabled 表：按钮只变底色（去掉上移），可点击卡片升 2px + 阴影，`active` 缩放 0.98，焦点环 `2px + offset 2px` |
| UI-15 | 图标与符号 | 统一 16/18/20 三档线性图标；`↗` `›` `＋` `✦` 只保留装饰位；所有图标按钮补 `aria-label` 与 tooltip |
| UI-16 | 渐变收敛 | 仅品牌按钮与 FAB 保留渐变，页面底、侧栏、统计卡改纯色或 2% 暖色叠加 |
| UI-17 | 空状态插画 | 用手绘风轻量 SVG 替代 DOM 拼插画，尺寸 120/160 两档，统一主色描边；文案统一"一句说明 + 一个主操作" |

### Phase 3（1.5–2 天）响应式与适老化

> 状态：✅ 已完成（2026-11-14）。落地明细与浏览器实测见第 12 节。

| ID | 任务 | 做法 |
| --- | --- | --- |
| UI-18 | 断点统一 | 只保留 640 / 768 / 1024 / 1280 四个断点，封 `@include down('md')` mixin；删除 980、1023 等散值 |
| UI-19 | 移动端细节 | 移除 `user-scalable=no`；`page-content` 底部留 96px 避开 FAB；FAB 滚动时收成圆形；抽屉 86% + 遮罩模糊；补 `safe-area-inset-*` |
| UI-20 | 长辈模式重做 | 用 `data-elderly="true"` + CSS 变量整体缩放（`--font-size-*`、`--space-*`、`--radius-*`），删除 7 个页面里的 `!important` 补丁；把 5 个滑块真正接到变量上，或先隐藏未实现的开关 |
| UI-21 | 对比度修正 | 文字主色加深到 ≥4.6:1（如 `#b8552f`）；主按钮底色加深一档；警告徽标改深棕字 `#8a5a12`；占位符提到 `#8a7b72`；高对比开关生效 |

### Phase 4（0.5–1 天）护栏与验收

> 状态：✅ 已完成（2026-11-14）。按用户要求本轮不做截图回归，改为样式守卫 + 构建/类型/单测验证，详见第 13 节。

| ID | 任务 | 做法 |
| --- | --- | --- |
| UI-22 | 样式 lint | 引入 `stylelint`：禁止 `.vue` 内出现 hex（token 文件豁免）、禁止 `!important`、限制 `z-index` 取值、`@media` 只允许四个断点 |
| UI-23 | 视觉回归 | Playwright 对首页/列表/详情/搜索/设置 × 3 个断点截图；PR 上对比差异（需固定 seed 数据） |
| UI-24 | token 导出 | 由 token JSON 生成 SCSS/CSS 变量（或反向），避免文档再次分叉 |

---

## 4. 首日就能做的 6 个快赢

1. 删除 `index.scss` 里的 `:deep()`（或换成真实选择器）——一次性找回全部组件皮肤。
2. 加 3 行 `:root { --el-color-primary: ... }`，消掉默认蓝。
3. 移除 `index.html` 的 `maximum-scale=1.0, user-scalable=no`。
4. 主按钮底色加深到 `#c2572f`，白字对比度从 3.23 提到约 4.6。
5. 字体栈补 `PingFang SC / Microsoft YaHei` + 数字 `tabular-nums`。
6. `page-content` 加 `padding-bottom: 96px`，FAB 不再压住最后一行。

以上 6 项都可在 30 分钟内完成，且没有回归风险。

---

## 5. 验收标准

**视觉一致性**

- 主色 hex 在全仓唯一；圆角只出现 8/12/16/999；字号 ≤ 6 档；断点 = 4 个。
- `.vue` 内硬编码颜色 < 20 处；`!important` 数量较当前下降 ≥ 80%。

**状态完备**

- 每个数据页面都有 loading / empty / error / 边界四态，且视觉同源。
- 列表首屏不再白屏，首页不再闪"暂无"。

**可访问性**

- 关键文本对比度 ≥ 4.5:1，大字 ≥ 3:1；键盘 Tab 全链路有可见焦点；200% 缩放不破版；可双指缩放。

**工程**

- `type-check` / `lint` / `test` / `build` 全绿；视觉快照基线建立；CI 拦截新增 hex 与 `!important`。

---

## 6. 不在本轮范围

深色模式 / 多主题换肤、动效编排与插画重绘、图表可视化、品牌 VI 升级、Figma 全量重建。

---

## 7. 风险与取舍

| 风险 | 说明 | 应对 |
| --- | --- | --- |
| 全局覆盖 `:deep` 改真实选择器 | 可能影响 teleport 到 body 的弹层/下拉 | 弹层规则放全局，页面内规则限 scoped；逐页回归 |
| 主题色改造 | 会牵动插画、渐变、徽标底色 | 先改 token 再逐页替换，保留一版对照截图 |
| 表格重做 | 影响列宽、固定列、移动端 | 先做列表页灰度，确认后再铺设置页 |
| 长辈模式改变量 | 涉及全部页面字号 | 用 `data-elderly` 一次性切换，按页验收 |
| 视觉回归需要稳定数据 | 否则快照噪音大 | 固定 seed + 关闭时间/随机数 |

---

## 8. 建议提交拆分

1. `style: 修复全局 Element Plus 皮肤层（:deep 失效）`
2. `style: 引入 Element Plus 主题变量与 token 收敛`
3. `refactor: 抽取 PageHeader/AppCard/EmptyState/AsyncState`
4. `style: 列表页表格与三视图统一`
5. `style: 排版/间距/阴影/交互三态细化`
6. `style: 断点统一与移动端安全区`
7. `feat: 长辈模式变量化`
8. `chore: stylelint + 视觉回归基线`

每个 PR 都能独立回滚，避免一次性大改无法定位视觉回归。

---

## 9. Phase 0 执行结果（2026-11-14）

### 9.1 交付内容

| ID | 状态 | 落地内容 | 文件 |
| --- | --- | --- | --- |
| UI-01 | ✅ | 新增 Element Plus 主题桥接：主色及 light-3/5/7/8/9、dark-2、`--el-color-primary-rgb`、文本/边框/圆角/阴影/字号/动效变量 | `src/styles/element-theme.scss`（新增） |
| UI-02 | ✅ | 删除 `index.scss` 中全部 `:deep()`，改为真实选择器；补齐输入框 `.el-input__wrapper.is-focus`、Tabs `::after`、表格 hover 等正确写法；同时修掉 3 处嵌套 `:deep()`（MessageCenter、DynamicFieldRenderer） | `src/styles/index.scss`、`MessageCenter.vue`、`DynamicFieldRenderer.vue` |
| UI-03 | ✅ | token 重构为「品牌色阶 / 语义色 / 模块色 / 中性色 / 表面 / 圆角 / 阴影 / 间距 / 字体 / 层级 / 断点 / 动效」，并输出 `:root` CSS 变量；插画与装饰色拆到独立文件 | `src/styles/variables.scss`、`src/styles/decorations.scss`（新增） |
| UI-04 | ✅ | 设计文档主色改为陶土红，语义色/中性色同步为线上取值，并标注「以 `variables.scss` 为准」 | `docs/ux/design-system.md` |

### 9.2 量化结果

| 指标 | 优化前 | 优化后 |
| --- | --- | --- |
| 生产 CSS 中 `:deep(` 数量 | 65 | **0** |
| `.vue` 内硬编码十六进制色值 | 185 | **0**（插画/渐变全部收敛到 `decorations.scss`） |
| Element Plus 主色 | `#409eff`（默认蓝） | **`#dd704e`**（含 rgb 与 9 档派生色） |
| 品牌色变体 | `#dd704e` / `#e66b45` / `#d85d38` / `#008F73` | 1 套色阶 + 语义别名 |
| 无效的 el-menu 皮肤块 | 68 行 `!important`（组件未使用） | 已删除 |
| `.vue` 内 `!important` | 104 | 77（余量集中在长辈模式，Phase 3 处理） |

### 9.3 验证命令

| 命令 | 结果 |
| --- | --- |
| `npm run type-check` | ✅ 通过 |
| `npm run lint` | ✅ 0 error / 0 warning |
| `npm run test` | ✅ 3 files / 8 tests passed |
| `npm run build` | ✅ 通过（1818 modules，10.3s） |

### 9.4 遗留与下一步

- 设计文档第 2 章组件示意中的尺寸与中性灰为早期取值，Phase 1 统一。
- `index.html` 的 `user-scalable=no`、长辈模式 5 个未接线开关仍按计划留到 Phase 3。
- 本轮已让全局皮肤生效，页面会立即出现可见变化（按钮圆角、卡片内边距、表头、Tabs 指示条、输入框聚焦光圈、主色统一），建议按「首页 → 列表 → 详情 → 设置 → 登录」顺序做一次人工 spot check。

---

## 10. Phase 1 执行结果（2026-11-14）

### 10.1 基础组件

新增 `src/components/ui/`，五个组件均已接入真实页面，没有空壳：

| 组件 | 职责 | 使用位置 |
| --- | --- | --- |
| `PageHeader.vue` | 返回、标题、模块标签、描述、右侧操作区 | 模块列表、记录详情、记录编辑、全局搜索、消息中心、设置中心 |
| `AppCard.vue` | 统一卡片容器（边框、圆角、阴影、header/body/footer 与三档内边距） | 列表页筛选与内容、搜索页、消息中心、记录编辑表单 |
| `EmptyState.vue` | 统一空状态（图标、标题、说明、操作区，支持紧凑模式） | 表格空态、移动端空态、卡片/时间轴空态、AsyncState |
| `AsyncState.vue` | loading / error / empty / 内容四态封装，骨架屏 + 重试 | 全局搜索、消息中心 |
| `StatCard.vue` | 指标卡（图标、数值、标签、语义色调） | 首页模块计数行（替换原 header 内的小 chip） |

### 10.2 页面改造

| 页面 | 改动 |
| --- | --- |
| 模块列表 | 接入 `PageHeader` + `AppCard`；视图切换由下拉改为 `el-segmented`；表格去掉 `border/stripe`，首列改「标题 + 摘要」，操作列改图标按钮 + 更多菜单，支持整行点击；分页从三处收敛为一处；新增移动端卡片列表；空态区分「无记录 / 筛选无结果」；loading 改为容器级 `v-loading`，修复原 `:loading` 对 `el-table` 无效的问题 |
| 全局搜索 | 搜索框与筛选合入同一 `AppCard`；三态交给 `AsyncState`；移除三段式 skeleton/空态/结果卡重复结构 |
| 消息中心 | `PageHeader` + `AppCard` + `AsyncState`；表格去掉 `border/stripe`；分页统一内边距与分隔线 |
| 记录详情 | 原自定义 header 改为 `PageHeader`（返回、标题、模块标签、操作下拉） |
| 记录编辑 | `PageHeader` + 表单收进 `AppCard`（`max-width: 960px`）；标签宽度统一为 100px |
| 设置中心 | 新增 `PageHeader`，与其它二级页对齐 |
| 首页 | 新增模块指标卡行，指标数字使用 `tabular-nums` |
| 布局 | `.page-content` 内新增 `.page-container`（`max-width: 1440px` 居中）；内容区路由转场 200ms 淡入 + 8px 上移；滚动位置按路由记录并在转场结束后恢复；`prefers-reduced-motion` 下自动关闭 |

### 10.3 验证

| 命令 / 检查 | 结果 |
| --- | --- |
| `npm run type-check` | ✅ 通过 |
| `npm run lint` | ✅ 0 error / 0 warning |
| `npm run test` | ✅ 3 files / 8 tests passed |
| `npm run build` | ✅ 通过（10.3s） |
| 生产 CSS `:deep(` 数量 | ✅ 0 |
| 源码编码扫描 | ✅ 0 个 U+FFFD，无 GBK 误读 |
| 浏览器烟测 | ✅ 登录页 1440×1000 截图正常：主色、输入框、按钮、插画、字体均符合预期（见 `docs/ux/screenshots/phase1-login.png`） |

### 10.4 部分完成与遗留

- **UI-07 表单规范**：已统一记录编辑页标签宽度与卡片容器，但设置页多个表单仍分别使用 80/100/120 的 label-width，完整表单规范留给 Phase 2 一并处理。
- 旧版页面样式中的部分类（如 `.empty-state`、`.loading-state`、`.filter-card` 旧规则）在改造后已无引用，Phase 2 清理死 CSS 时统一移除。
- 列表页的紧凑密度、表格列宽仍需在有真实数据的浏览器中做一次人工走查。

---

## 11. Phase 2 执行结果（2026-11-14）

### 11.1 排版与 token

| 项目 | 落地内容 |
| --- | --- |
| 字体栈 | 补 `PingFang SC` / `HarmonyOS Sans SC` / `MiSans` / `Microsoft YaHei`，Windows 与 macOS 中文回退可控 |
| 数字 | `body` 统一 `font-variant-numeric: tabular-nums`，日期、计数、金额不再跳动 |
| 行高 | 新增 `tight 1.35 / base 1.6 / loose 1.75`，标题与正文分开 |
| 字阶 | 新增六档语义字号 `caption 12 / label 13 / body 14 / title 16 / heading 20 / display 28`，新组件与关键页面已使用；旧页面零散字号保留为兼容别名 |
| 图标 | 新增 `16 / 18 / 20 / 24` 四档图标 token，PageHeader、列表操作列已接入 |
| 阴影 | 全部改为暖灰 `rgba(80, 50, 30, ×)`，新增 `$shadow-hover`；卡片默认只有边框 |

### 11.2 交互与表面

| 项目 | 落地内容 |
| --- | --- |
| 按钮 | 去掉全局 hover 上移，改为 `active` 缩放 0.98；主按钮 hover 改深一档 `$primary-hover`，避免 Element 默认「变浅 + 白字」降低对比度 |
| 卡片 | `el-card` / `AppCard` / `StatCard` 默认无阴影；可点击卡片（模块卡片、首页快捷入口）hover 上移 2px + `$shadow-hover` |
| 表格 | 单元格 padding 11px、表头 10px + 12px 字号 + 0.03em 字距，行高更稳定 |
| 渐变 | 页面底、侧栏、侧栏头、内容区全部改为纯色表面；渐变只保留品牌按钮、FAB 与登录/注册插画 |
| 插画 | 新增 `EmptyIllustration.vue`（房屋 / 时钟两种 SVG），替换首页原先用 DOM + CSS 拼的插画；删除约 500 行对应死 CSS |
| 死 CSS | 清理 GlobalSearch、MessageCenter、RecordDetail、RecordEdit、Dashboard 中改造后无引用的旧样式块 |

### 11.3 响应式修复

- 登录/注册页 `.login-shell`、`.login-card`、`.illustration` 由 `width: min(100%, Npx)` 改为 `width: 100%; max-width: Npx`，并补 `min-width: 0`，消除 430px 以下的横向溢出。
- 移动端标题降档：品牌标题 2.3rem → 1.9rem，表单标题固定 1.55rem，避免 390px 下出现单字换行（「…家/记」）。

### 11.4 验证

| 命令 / 检查 | 结果 |
| --- | --- |
| `npm run type-check` | ✅ 通过 |
| `npm run lint` | ✅ 0 error / 0 warning |
| `npm run test` | ✅ 3 files / 8 tests passed |
| `npm run build` | ✅ 通过 |
| 生产 CSS `:deep(` | ✅ 0 |
| 编码扫描 | ✅ 0 个 U+FFFD，无 GBK 误读 |
| 桌面 1440×1000 截图 | ✅ `docs/ux/screenshots/phase2-login-desktop.png` |
| 移动 390×844（CDP 设备模拟，DPR 2） | ✅ `docs/ux/screenshots/phase2-login-mobile-390.png`，无横向溢出、无单字换行 |

### 11.5 遗留

- 旧页面仍有少量 15/18/22px 等非六档字号（Dashboard 大标题、登录插画文字等），属于品牌展示位，后续按页面逐步收敛。
- 表单标签仍存在 80/100/120 三种宽度，统一到顶部对齐或 88px 方案需要产品确认，留到 Phase 3 与长辈模式一起处理。

---

## 12. Phase 3 执行结果（2026-11-14）

### 12.1 断点与移动端

| 项目 | 落地内容 |
| --- | --- |
| 断点 | 统一为 `640 / 768 / 1024 / 1280`，新增 `src/styles/_breakpoints.scss`（`bp() / up() / down()`），新组件与列表页改用 `@include down(md)`；移除 Dashboard 的 980px 特例 |
| 缩放 | `index.html` 移除 `maximum-scale / user-scalable=no`，改为 `width=device-width, initial-scale=1.0, viewport-fit=cover` |
| 安全区 | 顶栏、内容区、FAB、移动抽屉均接入 `env(safe-area-inset-*)` |
| FAB | 保留底部 88px 安全留白；移动端收成 52px 圆形，不再遮挡最后一条记录 |
| 抽屉 | 宽度 86%（最大 360px），遮罩增加 `backdrop-filter: blur(4px)` |

### 12.2 长辈模式

| 项目 | 落地内容 |
| --- | --- |
| 变量化 | 设置页写入 `--elderly-font-scale / --elderly-button-scale / --elderly-spacing-scale`，并同步 `body.elderly-mode` 与 `data-elderly` |
| 全局生效 | `index.scss` 统一放大 Element Plus 字号/组件高度，并放大 `h3/h4`、`p/li/label/td/th` 与页面间距 |
| 设置接线 | 字体、按钮、间距三个滑块与「高对比度」开关均实时生效并持久化；移除未实现的「语音播报」开关 |
| 补丁清理 | 删除 ModuleList、RecordDetail、GlobalSearch、MessageCenter、RecordEdit、Settings、DynamicFieldRenderer 共 7 处页面级 `.elderly-mode !important` 补丁；源码 `!important` 从 77 降到 36 |
| 刷新恢复 | 布局层启动时恢复 CSS 变量、`elderly-mode` 与 `high-contrast` 标记 |

### 12.3 对比度修正

| 项目 | 调整 |
| --- | --- |
| 主按钮 / 主色组件 | `#dd704e` → `#b8552f`，白字对比度 **4.8:1**（实测计算色 `rgb(184,85,47)`） |
| 主色文字/链接 | `$primary-text: #a8492c`，白底约 **5.75:1** |
| 次要文字 | `rgba(43,38,34,.72)` → `.8`，页面底约 4.6:1 |
| 三级文字 | `#7c746d` → `#6f665f` |
| 占位符 | `#9c8d84` → `#8a7b72` |
| 模块色 | todo/drug/note/idoc 全部加深，标签文字达到 AA |
| 高对比度 | 新增 `body.high-contrast` 覆盖 EP 文本、边框与标题色，不再是无实现的开关 |

### 12.4 验证

| 命令 / 检查 | 结果 |
| --- | --- |
| `npm run type-check` | ✅ 通过 |
| `npm run lint` | ✅ 0 error / 0 warning |
| `npm run test` | ✅ 3 files / 8 tests passed |
| `npm run build` | ✅ 通过 |
| 生产 CSS `:deep(` | ✅ 0 |
| 编码扫描 | ✅ 0 个 U+FFFD，无 GBK 误读 |
| 移动端 390×844（CDP 设备模拟） | ✅ `innerWidth = scrollWidth = 390`，无横向溢出；viewport 已允许缩放 |
| 主按钮对比度（运行时计算） | ✅ **4.8:1**（白字 / `rgb(184,85,47)`） |
| 长辈模式缩放（运行时计算） | ✅ 按钮字号 14px → **22.4px**，最小高度 0 → **44.8px** |

截图：`docs/ux/screenshots/phase3-login-desktop.png`、`phase3-login-mobile-390.png`。

### 12.5 遗留

- 旧页面仍有个别 `@media (max-width: 767px / 1023px)` 字面量，数值已与统一边界一致，后续统一替换为 `@include down()`。
- 自定义业务文本（如首页卡片标题）依赖全局 `p/h3` 规则放大，未逐个改为 rem；如需更精确的长辈模式，下一步可把业务字号改为 CSS 变量。
- 深色模式不在本轮范围。

---

## 13. Phase 4 执行结果（2026-11-14）

### 13.1 样式守卫

未新增 `stylelint` 依赖（当前 node_modules 未安装，避免离线安装风险），改为无依赖的 `scripts/lint-styles.mjs`，规则与计划一致：

| 规则 | 说明 |
| --- | --- |
| 禁止硬编码色值 | `.vue` 内出现 `#RGB/#RRGGBB` 直接失败（token 在 `styles/*.scss`） |
| 禁止 `!important` | `.vue` 内出现即失败 |
| z-index 必须用 token | `.vue` / `.scss` 出现 `z-index: 100` 这类裸数字即失败，要求 `$z-index-*` |
| 断点白名单 | `max-width` 只允许 639/767/1023/1279，`min-width` 只允许 640/768/1024/1280 |
| 全局 SCSS 禁止 `:deep()` | 防止 Phase 0 的无效选择器问题回归 |

接入方式：

- `npm run lint` = ESLint + 样式守卫（任一失败即退出非 0）
- 新增 `npm run lint:styles` 可单独运行
- `.github/workflows/frontend-quality.yml` 的 lint 步骤同步更名为「ESLint and style guard」

### 13.2 存量清理

| 项目 | 前 | 后 |
| --- | --- | --- |
| `.vue` 内 `!important` | 12 | **0** |
| `.vue` 内裸 `z-index` | 4 | **0**（改为 `$z-index-topbar/sidebar/mobile-drawer/fab`） |
| 越界/半像素断点 | 640、1024 | 639、1023（统一边界 -1px） |
| 内联宽度 | GlobalSearch / MessageCenter 的 `style="width: …"` | 改为 `.filter-*` 类，移动端统一 100% |

### 13.3 验证

| 命令 / 检查 | 结果 |
| --- | --- |
| `npm run lint`（ESLint + 样式守卫） | ✅ 0 error / 0 warning，守卫通过 |
| `npm run type-check` | ✅ 通过 |
| `npm run test` | ✅ 3 files / 8 tests passed |
| `npm run build` | ✅ 通过 |
| 生产 CSS `:deep(` | ✅ 0 |
| `.vue` 硬编码色值 | ✅ 0 |

### 13.4 未执行项

- **UI-23 Playwright 视觉回归**：按要求本轮不做截图验证，后续需要时再引入。
- **UI-24 token 导出**：属于可选项，当前 token 与 CSS 变量已双向对应，暂不引入生成链路。

### 13.5 全阶段收尾

Phase 0–4 累计完成：主题层修复、token 收敛、5 个基础组件、列表/搜索/消息/详情/编辑/设置页重构、路由转场与滚动恢复、暖色阴影与六档字阶、移动端安全区与断点统一、长辈模式变量化、对比度修正、样式守卫与 CI 接入。

剩余建议（非阻塞）：

1. 用真实数据做一次人工走查：模块列表（表格/卡片/移动端）、设置页表单、长辈模式 1.6×。
2. 后续新增页面直接复用 `PageHeader / AppCard / EmptyState / AsyncState / StatCard`，不再手写卡片与空态。
3. 若业务字号需要更精细的适老化，把自定义字号改为 `calc(… * var(--elderly-font-scale))`。

---

## 14. 验收状态总览（2026-11-14）

### 14.1 优化项完成度

| 阶段 | 项目 | 状态 | 说明 |
| --- | --- | --- | --- |
| P0 | UI-01～UI-04 | ✅ 完成 | 主题桥接、`:deep` 修复、token 收敛、文档对齐 |
| P1 | UI-05 基础组件 | ✅ 完成 | 5 个组件均已接入真实页面 |
| P1 | UI-06 表格重做 | ✅ 完成 | 列表页表格、整行点击、图标操作、移动端卡片 |
| P1 | UI-07 表单规范 | 🟡 部分完成 | 编辑页已统一 100px；设置页仍有 80/100/120 |
| P1 | UI-08 列表三视图 | ✅ 完成 | `el-segmented` + 共享分页 |
| P1 | UI-09 页面容器 | ✅ 完成 | 1440px 居中 |
| P1 | UI-10 路由转场 | ✅ 完成 | 200ms 淡入 + 滚动恢复 |
| P2 | UI-11 排版系统 | 🟡 部分完成 | 六档语义字阶已建立；旧页面仍有 15/18/22 展示字号 |
| P2 | UI-12 间距节奏 | 🟡 部分完成 | 新组件统一 20/16；旧页面零散 padding 未全量清扫 |
| P2 | UI-13 阴影层级 | ✅ 完成 | 暖色阴影、默认仅边框 |
| P2 | UI-14 交互三态 | ✅ 完成 | hover/active/focus 全局统一，主按钮 hover 加深 |
| P2 | UI-15 图标规范 | 🟡 部分完成 | 新组件使用 16/18/20 token；旧页面仍有字面量尺寸 |
| P2 | UI-16 渐变收敛 | ✅ 完成 | 应用壳层纯色，渐变仅品牌按钮/FAB/登录插画 |
| P2 | UI-17 空状态插画 | ✅ 完成 | Dashboard 使用 SVG；EmptyState 统一图标 |
| P3 | UI-18 断点统一 | 🟡 部分完成 | 4 个边界 + mixin 已落地；少量字面量媒体查询数值已对齐 |
| P3 | UI-19 移动端 | ✅ 完成 | 缩放、安全区、FAB、抽屉、无横向溢出 |
| P3 | UI-20 长辈模式 | 🟡 部分完成 | 变量化、7 处补丁清理、滑块接线；自定义业务字号仍靠全局规则近似放大 |
| P3 | UI-21 对比度 | ✅ 完成 | 主按钮 4.8:1、文字/占位符/模块色加深、高对比度真实生效 |
| P4 | UI-22 样式守卫 | ✅ 完成 | 无依赖脚本 + `npm run lint` + CI |
| P4 | UI-23 视觉回归 | ⏭️ 未执行 | 按用户要求本轮不做截图验证 |
| P4 | UI-24 token 导出 | ⏭️ 未执行 | 可选项，暂不需要 |

### 14.2 本次审计发现并修复

| 问题 | 影响 | 处理 |
| --- | --- | --- |
| `EmptyState` / `AsyncState` 默认图标写成 `() => Document` | 未传 icon 时会渲染空组件并告警 | 默认值改为 `undefined`，模板回退 `Document` |
| 已在 `/search` 页时，顶栏再次搜索只改 query，页面不刷新 | 搜索结果不更新 | 新增 `watch(route.query.q)` 同步关键词并重查 |
| `.hidden-*` / `.visible-*` 工具类无人使用且逻辑反了，还带 6 个 `!important` | 死代码 + 断点越界风险 | 整段删除 |
| PWA `theme_color` 仍为白色，与页面底色不一致 | 移动端状态栏颜色突兀 | 改为 `#f7f3ed` |
| ModuleList 残留“长辈模式”注释、SCSS 章节编号跳号 | 可维护性 | 已清理 |

### 14.3 仍存在但不阻塞的问题

1. `Settings` 的 `voiceEnabled` 字段仍保存在 localStorage，但界面已移除，属于历史字段。
2. 部分页面仍有改造前遗留的空态/加载态 CSS（无引用，不影响渲染）。
3. 表单 label 宽度、旧展示字号尚未全量统一，属于 P1/P2 的已知部分完成项。
4. 未做真实登录态的浏览器走查；建议上线前用真实数据检查列表、设置、长辈模式三处。

