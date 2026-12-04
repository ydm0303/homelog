# 家记前端样式规范 —— 首页样板间

> 适用范围：`src/views/**`、`src/layouts/**`、`src/components/**` 的所有 `.vue` 样式
> 事实源：`variables.scss`（token）、`_breakpoints.scss`（断点）、`../components/ui/`（复用组件）
> 制定于 2026-11-26 的 PC 端质感优化，样板间为 `views/Dashboard.vue`

## 为什么要这一份

设计令牌层一直是完备的，**问题出在视图层没用它**。优化前 `Dashboard.vue` 里：

- 同类卡片圆角有 `8 / 10 / 12 / 14 / 18px` 五种，而 `AppCard` 是 12px —— 首页卡片 18px、消息中心 12px，跨页对不齐；
- 字号有 `11 / 13 / 15 / 17 / 18 / 22 / 26px` 七种，token 只认 `12 / 13 / 14 / 16 / 20 / 28`；
- 卡片头部、空态、加载态各页自己写一套，`MessageCenter` 用 `AsyncState` 骨架屏，首页却用 `v-loading` 转圈。

用户说的「不够细腻」，具体就是这些对不齐。**所以本轮不是加东西，是把视图层接回已有的 token 与组件层，并用守卫锁住。**

## 三条硬约定

1. **尺寸只从 token 取**。需要新档位先回 `variables.scss` 加，不要在页面里裸写 px。
2. **卡片 / 空态 / 加载态一律复用 `components/ui/`**，不要自写 `.soft-card`、`.empty-state`。
3. **动效只用 mixin**，不要 `transition: all`（会连带过渡 width/height/padding，鼠标扫过列表时整片内容抽动）。

## 魔法数字 → token 映射

改旧页面时照这张表替换，别自己发明新值。

### 圆角

| 旧值 | 新 token | 用在哪 |
| --- | --- | --- |
| `2px` | `$border-radius-micro` | 行内 `<mark>` 高亮 |
| `4px` | `$border-radius-sm` | 小标签、分页项 |
| `6px / 8px` | `$border-radius-base` | 输入框、图标底座 |
| `10px / 12px / 14px / 18px` | `$border-radius-lg` | **卡片外壳与列表项** —— `AppCard` 即 12px，首页原先的 18px 一并收到这里 |
| `16px` | `$border-radius-xl` | 仅留给刻意要更round的大面板；卡片体系不用，否则又和 `AppCard` 对不齐 |
| `999px` | `$border-radius-pill` | 胶囊搜索框、徽标、圆钮 |
| `50%` | `$border-radius-pill` | 正圆（等效，统一写法） |

> 卡片该用哪档只有一个答案：**跟 `AppCard` 一致，用 `$border-radius-lg`**。
> 首页原先 18px / 消息中心 12px 的分裂就是「不细腻」本身，别再引入第三档。

### 字号

| 旧值 | 新 token | 用在哪 |
| --- | --- | --- |
| `11px` | `$text-caption` (12) | 说明文字 —— 11px 低于可读下限，且与 12px 只差 1px，两档并存无意义 |
| `12px` | `$text-caption` | 次要说明、时间戳 |
| `13px` | `$text-label` | 表单标签、列表副文案 |
| `14px` | `$text-body` | 正文 |
| `15px` | `$text-body-lg` | 卡片内条目标题、欢迎语副文案 |
| `16px / 17px / 18px` | `$text-title` | 卡片标题 —— 与 `AppCard` 的 `.app-card-title` 同值 |
| `20px` | `$text-heading` | 页面主标题（`PageHeader`） |
| `22px / 24px / 26px` | `$text-stat` | 指标数字、日期卡 |
| `28px+` | `$text-display` | 展示级大标题 |

### 间距

| 旧值 | 新 token |
| --- | --- |
| `2px` | `$spacing-micro` |
| `4px` | `$spacing-xs` |
| `6px / 8px` | `$spacing-sm` |
| `10px / 12px / 14px` | `$spacing-md-soft` |
| `16px` | `$spacing-md` |
| `18px / 20px / 22px` | `$spacing-lg-soft` |
| `24px / 28px` | `$spacing-lg` |
| `32px` | `$spacing-xl` |
| `40px` | `$spacing-2xl` |
| `56px` | `$spacing-3xl` |

命名里 `-soft` = 「紧邻命名档之下的半档」：`md-soft`(12) 在 sm(8) 与 md(16) 之间。

### 其它已收拢的档

- 图标底座：`$icon-tile-size`(40) / `$icon-tile-size-sm`(36)，圆角统一 `$border-radius-base`，着色用 `rgba($color, $icon-tile-alpha)`
- 控件高度：`$control-height-sm`(32) / `$control-height-md`(36) —— 此前 32/34/36 混用，同一行控件不齐
- 仅图标的按钮：`$icon-button-size`(28)，视觉紧凑，触屏下套 `touch-hit-area`
- 布局骨架：`$layout-sidebar-width`、`$layout-header-height`、`$layout-content-max-width`、`$layout-fab-*` 等，页面层只引用不复写
- hover 位移：`$lift-on-hover`(2) / `$shift-on-hover`(1)

## 复用组件的选用规则

| 场景 | 用 | 不要用 |
| --- | --- | --- |
| 内容面板外壳 | `ui/AppCard.vue` | 自写 `.soft-card` / `.card-header` / `.title-wrap` |
| 页面顶部标题区 | `ui/PageHeader.vue` | 裸 `<h1>` + 手写返回钮 |
| 加载中 / 失败 / 空 三态 | `ui/AsyncState.vue` | 只写 `v-loading` |
| 空态（无插画） | `ui/EmptyState.vue` | 自写 `.empty-state` |
| 空态（带插画） | `EmptyState` 的 `#figure` 插槽塞 `ui/EmptyIllustration.vue` | 把插画和图标圆底叠一起 |
| 指标数字块 | `ui/StatCard.vue` | 手写数字 + 标签 |

`AppCard` 的图标底座：传 `icon` prop，配色用 CSS 变量注入，**不要 `:deep()` 覆盖**：

```scss
.panel-recent {
  --app-card-icon-bg: #{rgba($accent-purple, $icon-tile-alpha)};
  --app-card-icon-color: #{$accent-purple};
}
```

改卡片底色同理走 `--app-card-bg`，而不是写 `.soft-card { background: ... }` —— 后者要靠 scoped 样式的注入顺序才能赢过组件自身，换构建方式就会翻车。自定义属性会从带 scoped 标记的父元素继承进子组件根元素，所以这套注入不需要 `:deep()`。

## 动效 mixin

```scss
.foo {
  @include transition-interactive;  // 只过渡 bg/border/color/shadow/transform
  @include pressable;                // :active scale(0.98)，与 el-button 一致
}
@include down(lg) {
  .icon-btn { @include touch-hit-area; }  // 视觉不变，可点区撑到 44px
}
```

## 可访问性与移动端（改样式时顺带守住）

- 自定义可点元素（`role="button" tabindex="0"`）必须有 `:focus-visible` 描边：
  `box-shadow: 0 0 0 3px rgba($primary-color, 0.12)`
- **hover-only 的操应在触屏上等于不存在**。「悬停才显形」的按钮要包进 `@include up(lg)`，`down(lg)` 下常驻可见。首页 `.record-actions` 是这个模式的样板。
- 断点只用 `@include up(md|lg|xl)` / `down(...)`，不要裸写 `@media (max-width: 1023px)`。
- 字号走 token 而非写死 px，否则设置页的适老化 `--elderly-font-scale` 会失效。

## 守卫与豁免表

`pnpm lint` 会跑 `scripts/lint-styles.mjs`，除原有规则外新增：

> `.vue` 的 `<style>` 块中，`font-size` / `border-radius` / `padding` / `margin` / `gap` 禁止裸 px。

放行：`0`、`1px` 描边、百分比、`calc()` / `clamp()` / `env()` / `var()` / `v-bind()`、Sass 变量与 `#{}` 插值、注释行、模板内联样式。

**已清零、不得回退**（不在豁免表内，一旦再出现裸 px 直接报错）：

- `views/Dashboard.vue`
- `layouts/DefaultLayout.vue`
- `components/ui/*.vue`
- `components/HighlightText.vue`

**存量豁免**见 `scripts/style-baseline.json`（13 个文件、271 处）。规则是额度**只减不增**：

- 改完一页使违规数下降 → 跑 `node scripts/lint-styles.mjs --update` 重新生成，额度自动收紧；
- 某页清零 → 脚本会提示你把该条从 baseline 删掉，删掉后这页进入「不得回退」名单；
- 试图给已有页加新裸 px → 超额报错。

下一轮按违规数从大到小推进：`ModuleList`(63) → `GlobalSearch`(57) → `RecordDetail`(36) → `AuthLayout`(30) → `Settings`(23)，照首页这套改法即可。

## 本轮验证结论

`pnpm lint` / `pnpm type-check` / `pnpm test`(8/8) / `pnpm build` 全绿；守卫拦截新文件裸 px、拦截超额均实测生效。
