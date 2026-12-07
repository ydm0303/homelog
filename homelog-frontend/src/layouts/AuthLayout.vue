<template>
  <div class="auth-page">
    <div class="auth-shell">
      <aside class="brand-panel">
        <div class="scene" aria-hidden="true">
          <svg viewBox="0 0 480 360" preserveAspectRatio="xMidYMax meet" class="scene-svg">
            <defs>
              <linearGradient id="sky" x1="0" y1="0" x2="0" y2="1">
                <stop offset="0%" stop-color="var(--sky-top)" />
                <stop offset="100%" stop-color="var(--sky-bottom)" />
              </linearGradient>
              <radialGradient id="sunG" cx="50%" cy="50%" r="50%">
                <stop offset="0%" stop-color="var(--sun-core)" />
                <stop offset="65%" stop-color="var(--sun-glow)" />
                <stop offset="100%" stop-color="var(--sun-glow)" stop-opacity="0" />
              </radialGradient>
              <linearGradient id="hillFar" x1="0" y1="0" x2="0" y2="1">
                <stop offset="0%" stop-color="var(--hill-far)" />
                <stop offset="100%" stop-color="var(--hill-near)" />
              </linearGradient>
              <linearGradient id="roofG" x1="0" y1="0" x2="0" y2="1">
                <stop offset="0%" stop-color="var(--roof)" />
                <stop offset="100%" stop-color="var(--wall)" />
              </linearGradient>
              <linearGradient id="wallG" x1="0" y1="0" x2="0" y2="1">
                <stop offset="0%" stop-color="var(--wall)" />
                <stop offset="100%" stop-color="var(--roof)" />
              </linearGradient>
              <radialGradient id="winG" cx="50%" cy="40%" r="60%">
                <stop offset="0%" stop-color="var(--win-glow)" />
                <stop offset="100%" stop-color="var(--win-warm)" />
              </radialGradient>
              <linearGradient id="canopyG" x1="0" y1="0" x2="0" y2="1">
                <stop offset="0%" stop-color="var(--tree-canopy)" />
                <stop offset="100%" stop-color="var(--trunk)" />
              </linearGradient>
            </defs>

            <circle class="sun" cx="378" cy="92" r="46" fill="url(#sunG)" />

            <g class="cloud cloud-1">
              <ellipse cx="120" cy="78" rx="34" ry="15" fill="var(--cloud)" />
              <ellipse cx="148" cy="70" rx="24" ry="17" fill="var(--cloud)" />
              <ellipse cx="98" cy="72" rx="20" ry="14" fill="var(--cloud)" />
            </g>
            <g class="cloud cloud-2">
              <ellipse cx="300" cy="120" rx="26" ry="11" fill="var(--cloud)" />
              <ellipse cx="320" cy="114" rx="18" ry="13" fill="var(--cloud)" />
            </g>

            <path class="bird bird-1" d="M150 110 q7 -7 14 0 q7 -7 14 0" fill="none" stroke="var(--bird)" stroke-width="2.4" stroke-linecap="round" />
            <path class="bird bird-2" d="M205 96 q6 -6 12 0 q6 -6 12 0" fill="none" stroke="var(--bird)" stroke-width="2.2" stroke-linecap="round" />

            <!-- 远山（半透明，与暖背景融合） -->
            <path class="hill" d="M0 258 C 90 224 170 242 250 234 C 330 226 410 246 480 232 L480 360 L0 360 Z" fill="url(#hillFar)" opacity="0.5" />

            <!-- 村舍群（主屋 + 两间小屋） -->
            <g class="village">
              <!-- 左小屋 -->
              <g class="cottage">
                <path d="M118 250 q30 -34 60 0 z" fill="url(#roofG)" />
                <rect x="124" y="248" width="48" height="44" rx="6" fill="url(#wallG)" />
                <rect class="win win-sm" x="140" y="262" width="16" height="16" rx="3" fill="url(#winG)" />
              </g>
              <!-- 右小屋 -->
              <g class="cottage cottage-r">
                <path d="M300 256 q28 -30 56 0 z" fill="url(#roofG)" />
                <rect x="306" y="254" width="44" height="40" rx="6" fill="url(#wallG)" />
                <rect class="win win-sm" x="320" y="266" width="14" height="14" rx="3" fill="url(#winG)" />
              </g>
              <!-- 主屋 -->
              <g class="main-house">
                <rect class="chimney" x="262" y="176" width="14" height="40" rx="3" fill="url(#roofG)" />
                <path d="M186 222 q64 -64 128 0 z" fill="url(#roofG)" />
                <rect x="196" y="218" width="108" height="76" rx="8" fill="url(#wallG)" />
                <circle class="win win-l" cx="224" cy="248" r="11" fill="url(#winG)" />
                <circle class="win win-r" cx="276" cy="248" r="11" fill="url(#winG)" />
                <path d="M238 294 v-26 a12 12 0 0 1 24 0 v26 z" fill="url(#roofG)" />
              </g>
              <!-- 炊烟 -->
              <g class="smoke">
                <circle class="puff puff-1" cx="269" cy="170" r="6" fill="var(--smoke)" />
                <circle class="puff puff-2" cx="269" cy="170" r="6" fill="var(--smoke)" />
                <circle class="puff puff-3" cx="269" cy="170" r="6" fill="var(--smoke)" />
              </g>
            </g>

            <!-- 近景草坡（半透明，柔化下缘） -->
            <path class="hill hill-near" d="M0 312 C 120 292 210 304 310 300 C 390 297 445 310 480 305 L480 360 L0 360 Z" fill="url(#hillFar)" opacity="0.42" />

            <!-- 树 -->
            <g class="tree tree-l">
              <rect x="74" y="276" width="9" height="34" rx="4" fill="var(--trunk)" />
              <circle cx="78" cy="262" r="26" fill="url(#canopyG)" />
              <circle cx="64" cy="274" r="16" fill="url(#canopyG)" />
              <circle cx="94" cy="274" r="15" fill="url(#canopyG)" />
            </g>
            <g class="tree tree-r">
              <rect x="396" y="282" width="8" height="30" rx="4" fill="var(--trunk)" />
              <circle cx="400" cy="270" r="22" fill="url(#canopyG)" />
              <circle cx="388" cy="280" r="13" fill="url(#canopyG)" />
              <circle cx="412" cy="280" r="12" fill="url(#canopyG)" />
            </g>
          </svg>
        </div>

        <div class="brand-top">
          <div class="logo-mark">
            <el-icon class="logo-icon"><House /></el-icon>
            <span>家记</span>
          </div>
          <p class="eyebrow">把日子，认真收好</p>
        </div>

        <div class="brand-copy">
          <h1>家里的事，<br />都记在这里</h1>
          <p class="description">
            日常的点滴、重要的计划，还有那些值得珍藏的小事，都有一个温暖的归处。
          </p>
        </div>

        <div class="brand-foot">只属于你和家人的私密空间 · 记录仅对你可见</div>
      </aside>

      <main class="login-panel">
        <section class="card-body">
          <slot />
        </section>
      </main>
    </div>
  </div>
</template>

<script setup lang="ts">
import { House } from '@element-plus/icons-vue'
</script>

<style lang="scss" scoped>
@use '@/styles/variables' as *;
@use '@/styles/decorations' as *;

.auth-page {
  position: relative;
  width: 100%;
  min-height: 100vh;
  min-height: 100dvh;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: $spacing-xl $spacing-lg;
  background: $gradient-login-bg;
  overflow-x: hidden;
}

.auth-shell {
  position: relative;
  z-index: $z-index-sidebar;
  width: 100%;
  max-width: 1120px;
  min-width: 0;
  min-height: 680px;
  display: flex;
  background: rgba($card-bg, 0.72);
  border: 1px solid $primary-soft-border;
  border-radius: $border-radius-xl;
  box-shadow: $shadow-book;
  backdrop-filter: blur(18px);
  overflow: hidden;
  animation: shell-rise $transition-slow $ease-out both;
}

.brand-panel {
  position: relative;
  flex: 1.15;
  min-width: 0;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  gap: $spacing-xl;
  padding: 56px 54px 40px;
  background: $gradient-brand-panel;
  border-right: 1px solid rgba($primary-color, 0.08);
  overflow: hidden;
}

// 「家」场景动画：放在面板底部，避开上方 logo / 文案
.scene {
  // SVG 渐变停止色（来自 token，模板内用 var() 读取）
  --sky-top: #{$scene-sky-top};
  --sky-bottom: #{$scene-sky-bottom};
  --sun-core: #{$scene-sun-core};
  --sun-glow: #{$scene-sun-glow};
  --hill-far: #{$scene-hill-far};
  --hill-near: #{$scene-hill-near};
  --tree-canopy: #{$scene-tree-canopy};
  --trunk: #{$scene-trunk};
  --roof: #{$scene-roof};
  --wall: #{$scene-wall};
  --win-glow: #{$scene-window-glow};
  --win-warm: #{$scene-window-warm};
  --smoke: #{$scene-smoke};
  --cloud: #{$scene-cloud};
  --bird: #{$scene-bird};

  position: absolute;
  left: 0;
  right: 0;
  bottom: 0;
  height: 48%;
  pointer-events: none;
  overflow: hidden;
  -webkit-mask-image: linear-gradient(180deg, transparent 0%, $text-primary 26%, $text-primary 100%);
  mask-image: linear-gradient(180deg, transparent 0%, $text-primary 26%, $text-primary 100%);
}

.scene-svg {
  display: block;
  width: 100%;
  height: 100%;
}

.sun {
  transform-box: fill-box;
  transform-origin: center;
  animation: sun-breathe 7s ease-in-out infinite;
}

.cloud {
  animation: cloud-drift 30s linear infinite;
}

.cloud-2 {
  animation-duration: 42s;
  animation-delay: -16s;
}

.bird {
  transform-box: fill-box;
  transform-origin: center;
  animation: bird-flap 1.4s ease-in-out infinite, bird-glide 16s linear infinite;
}

.bird-2 {
  animation-delay: 0s, -7s;
}

.village {
  animation: house-rise $transition-slow $ease-out both;
  animation-delay: 120ms;
}

.main-house,
.cottage {
  transform-box: fill-box;
  transform-origin: center bottom;
  animation: breathe 9s ease-in-out infinite;
}

.cottage-r {
  animation-delay: -3s;
}

.win {
  transform-box: fill-box;
  transform-origin: center;
  animation: window-glow 5s ease-in-out infinite;
}

.win-r {
  animation-delay: -2.5s;
}

.win-sm {
  animation-delay: -1.2s;
}

.chimney {
  transform-box: fill-box;
}

.puff {
  transform-box: fill-box;
  transform-origin: center;
  opacity: 0;
  animation: smoke-rise 6s ease-out infinite;
}

.puff-2 {
  animation-delay: 2s;
}

.puff-3 {
  animation-delay: 4s;
}

.tree {
  transform-box: fill-box;
  transform-origin: center bottom;
  animation: sway 7s ease-in-out infinite;
}

.tree-r {
  animation-delay: -3.5s;
}

.brand-top {
  position: relative;
}

.logo-mark {
  display: inline-flex;
  align-items: center;
  gap: 10px;
  color: $primary-text;
  font-size: $text-display;
  font-weight: $font-weight-bold;
  letter-spacing: 0.04em;
}

.logo-icon {
  font-size: $icon-size-xl;
}

.eyebrow {
  margin: 14px 0 0;
  color: $primary-text;
  font-size: $text-label;
  font-weight: $font-weight-semibold;
  letter-spacing: 0.18em;
}

.brand-copy {
  position: relative;
  max-width: 480px;

  h1 {
    margin: 0;
    color: $text-primary;
    font-size: $text-display;
    line-height: 1.25;
    font-weight: $font-weight-bold;
    letter-spacing: -0.01em;
  }

  .description {
    margin: 20px 0 0;
    max-width: 440px;
    color: rgba($text-primary, 0.7);
    font-size: $text-body;
    line-height: 1.9;
  }
}

.brand-foot {
  position: relative;
  color: rgba($text-primary, 0.6);
  font-size: $text-caption;
  letter-spacing: 0.04em;
}

.login-panel {
  flex: 0.95;
  min-width: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 52px 48px;
  background: rgba($card-bg, 0.4);
}

.card-body {
  width: 100%;
  max-width: 380px;
  animation: card-rise $transition-slow $ease-out both;
  animation-delay: 60ms;
}

@keyframes shell-rise {
  from {
    opacity: 0;
    transform: translateY(16px) scale(0.99);
  }
  to {
    opacity: 1;
    transform: translateY(0) scale(1);
  }
}

@keyframes card-rise {
  from {
    opacity: 0;
    transform: translateY(12px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

@keyframes sun-breathe {
  0%,
  100% {
    transform: scale(1);
    opacity: 0.9;
  }
  50% {
    transform: scale(1.08);
    opacity: 1;
  }
}

@keyframes cloud-drift {
  from {
    transform: translateX(-30px);
  }
  to {
    transform: translateX(120px);
  }
}

@keyframes house-rise {
  from {
    opacity: 0;
    transform: translateY(14px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

@keyframes window-glow {
  0%,
  100% {
    opacity: 0.78;
    filter: brightness(0.94);
  }
  50% {
    opacity: 1;
    filter: brightness(1.08);
  }
}

@keyframes smoke-rise {
  0% {
    opacity: 0;
    transform: translate(0, 0) scale(0.5);
  }
  25% {
    opacity: 0.55;
  }
  100% {
    opacity: 0;
    transform: translate(-16px, -54px) scale(1.7);
  }
}

@keyframes breathe {
  0%,
  100% {
    transform: scale(1);
  }
  50% {
    transform: scale(1.012);
  }
}

@keyframes bird-flap {
  0%,
  100% {
    transform: scaleY(1);
  }
  50% {
    transform: scaleY(0.55);
  }
}

@keyframes bird-glide {
  0% {
    opacity: 0;
    translate: -20px 12px;
  }
  12% {
    opacity: 0.85;
  }
  85% {
    opacity: 0.85;
  }
  100% {
    opacity: 0;
    translate: 230px -34px;
  }
}

@keyframes sway {
  0%,
  100% {
    transform: rotate(-1.6deg);
  }
  50% {
    transform: rotate(1.6deg);
  }
}

// 迷你品牌标识仅在窄屏（brand-panel 隐藏后）显示
.brand-mini {
  display: none;
}

@media (max-width: 1023px) {
  .auth-page {
    padding: $spacing-lg $spacing-md;
  }

  .auth-shell {
    min-height: auto;
    max-width: 520px;
  }

  .brand-panel {
    display: none;
  }

  .login-panel {
    background: transparent;
    padding: 44px 32px;
  }
}

@media (max-width: 639px) {
  .auth-page {
    padding: calc(14px + env(safe-area-inset-top)) $spacing-sm calc(14px + env(safe-area-inset-bottom));
    align-items: flex-start;
    overflow-y: auto;
  }

  .auth-shell {
    border-radius: $border-radius-lg;
    box-shadow: $shadow-lg;
  }

  .login-panel {
    padding: 34px 22px;
  }
}
</style>

<style lang="scss">
@use '@/styles/variables' as *;

// 表单样式（slot 内容渲染于子组件，需全局作用域，限定在 .card-body 下）
.card-body {
  .form-header {
    text-align: left;
    margin-bottom: $spacing-lg;

    h2 {
      margin: 0;
      color: $text-primary;
      font-size: $text-heading;
      line-height: 1.25;
      font-weight: $font-weight-bold;
      letter-spacing: -0.01em;
    }

    p {
      margin: 10px 0 0;
      color: rgba($text-primary, 0.68);
      font-size: $text-body;
    }
  }

  .form-label {
    display: block;
    margin-bottom: 8px;
    color: $text-primary;
    font-size: $text-label;
    font-weight: $font-weight-semibold;
  }

  .login-form {
    .el-form-item {
      margin-bottom: 18px;
    }

    .el-form-item__content {
      display: block;
    }

    .el-form-item__error {
      margin-top: 6px;
      font-size: $text-caption;
    }

    .el-checkbox__label {
      color: rgba($text-primary, 0.7);
      font-size: $text-label;

      a {
        color: $primary-text;
        text-decoration: none;

        &:hover {
          text-decoration: underline;
        }
      }
    }
  }

  .el-input__wrapper {
    height: 52px;
    border-radius: $border-radius-lg;
    background: $field-bg;
    border: 1px solid rgba($text-primary, 0.06);
    box-shadow: none;
    transition: all 0.2s ease;

    &:hover {
      border-color: rgba($primary-color, 0.3);
    }

    &.is-focus {
      background: $card-bg;
      border-color: rgba($primary-color, 0.7);
      box-shadow: 0 0 0 4px rgba($primary-color, 0.12);
    }
  }

  .el-input__inner {
    color: $text-primary;
    font-size: $text-body;
  }

  .el-input__prefix {
    color: $text-placeholder;
  }

  .el-checkbox {
    --el-checkbox-checked-bg-color: #{$primary-color};
    --el-checkbox-checked-border-color: #{$primary-color};
    --el-checkbox-checked-text-color: #{$text-primary};
    color: $text-primary;
    font-weight: $font-weight-medium;
  }

  .submit-btn {
    width: 100%;
    height: 52px;
    border-radius: $border-radius-lg;
    border: none;
    background: $gradient-primary;
    color: $card-bg;
    font-size: $text-title;
    font-weight: $font-weight-bold;
    letter-spacing: 0.04em;
    box-shadow: 0 14px 24px rgba($primary-color, 0.2);

    &:hover,
    &:focus {
      background: $gradient-primary-hover;
    }
  }

  .register-line {
    margin-top: 22px;
    display: flex;
    align-items: center;
    justify-content: center;
    gap: 8px;
    color: rgba($text-primary, 0.72);
    font-size: $text-body;

    .el-button {
      padding: 0;
      height: auto;
      color: $primary-text;
      font-weight: $font-weight-bold;
    }
  }

  .form-note {
    margin-top: 18px;
    text-align: center;
    color: rgba($text-primary, 0.5);
    font-size: $text-caption;
    line-height: 1.8;
    letter-spacing: 0.02em;
  }
}

@media (max-width: 639px) {
  .card-body {
    .form-header h2 {
      font-size: $text-title;
    }

    .form-label {
      font-size: $text-label;
    }

    .register-line {
      flex-wrap: wrap;
    }
  }
}
</style>
