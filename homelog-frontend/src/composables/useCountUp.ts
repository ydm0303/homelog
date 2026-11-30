import { onUnmounted, ref, watch, type Ref } from 'vue'
import { useMediaQuery } from './useMediaQuery'

const ELDERLY_DURATION_CAP = 2400

// easeOutCubic：先快后慢，数字滚动收尾自然
function easeOutCubic(t: number): number {
  return 1 - Math.pow(1 - t, 3)
}

function isElderlyMode(): boolean {
  return typeof document !== 'undefined' && document.body.classList.contains('elderly-mode')
}

/**
 * 数字滚动动画。target 变化时从当前显示值补间到新值。
 * - prefers-reduced-motion 命中：直接赋终态，不跑帧。
 * - 长辈模式：时长 ×1.5 并封顶，避免过快看不清。
 */
export function useCountUp(target: Ref<number>, duration = 800): Readonly<Ref<number>> {
  const display = ref(target.value)
  const reducedMotion = useMediaQuery('(prefers-reduced-motion: reduce)')
  let rafId = 0

  function run(from: number, to: number) {
    if (rafId) cancelAnimationFrame(rafId)
    if (reducedMotion.value || from === to) {
      display.value = to
      return
    }

    const total = isElderlyMode() ? Math.min(Math.round(duration * 1.5), ELDERLY_DURATION_CAP) : duration
    const start = performance.now()

    const step = (now: number) => {
      const progress = Math.min((now - start) / total, 1)
      display.value = Math.round(from + (to - from) * easeOutCubic(progress))
      if (progress < 1) {
        rafId = requestAnimationFrame(step)
      } else {
        rafId = 0
      }
    }

    rafId = requestAnimationFrame(step)
  }

  watch(target, (next, prev) => run(prev ?? 0, next))
  // reduced-motion 中途开启时立即定格
  watch(reducedMotion, (reduce) => {
    if (reduce) {
      if (rafId) cancelAnimationFrame(rafId)
      display.value = target.value
    }
  })

  onUnmounted(() => {
    if (rafId) cancelAnimationFrame(rafId)
  })

  return display
}
