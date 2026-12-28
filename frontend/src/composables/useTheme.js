// 主题切换：亮色 / 暗色，localStorage 持久化，html.dark 驱动 CSS 变量与 Element 暗色
// @author wzh
import { ref, computed, nextTick } from 'vue'

const STORAGE_KEY = 'c2c_theme'

function readStored() {
  try { return localStorage.getItem(STORAGE_KEY) || '' } catch (e) { return '' }
}

const theme = ref(readStored() === 'dark' ? 'dark' : 'light')

function apply(t) {
  const el = document.documentElement
  el.classList.toggle('dark', t === 'dark')
  el.style.colorScheme = t === 'dark' ? 'dark' : 'light'
  try { localStorage.setItem(STORAGE_KEY, t) } catch (e) { /* 隐私模式下忽略 */ }
}

// 模块加载即应用一次，避免首帧闪烁（index.html 内联脚本已先置 class）
apply(theme.value)

function prefersReducedMotion() {
  try {
    return typeof window !== 'undefined' &&
      window.matchMedia?.('(prefers-reduced-motion: reduce)').matches
  } catch (e) { return false }
}

// 动画圆心：优先取点击坐标；键盘触发时取按钮中心，最终兜底到视口右上角
function resolveOrigin(event) {
  if (typeof window === 'undefined') return { x: 0, y: 0 }
  const target = event?.currentTarget || event?.target
  const rect = target?.getBoundingClientRect?.()
  const keyboardTriggered = event && event.detail === 0 && !event.clientX && !event.clientY
  if (event && !keyboardTriggered && Number.isFinite(event.clientX) && Number.isFinite(event.clientY)
      && (event.clientX || event.clientY)) {
    return { x: event.clientX, y: event.clientY }
  }
  if (rect) return { x: rect.left + rect.width / 2, y: rect.top + rect.height / 2 }
  return { x: window.innerWidth - 60, y: 64 }
}

function switchWithReveal(next, event) {
  const update = () => {
    theme.value = next
    apply(next)
  }
  const doc = typeof document !== 'undefined' ? document : null
  if (!doc || typeof doc.startViewTransition !== 'function' || prefersReducedMotion()) {
    update()
    return
  }
  const { x, y } = resolveOrigin(event)
  const radius = Math.hypot(
    Math.max(x, window.innerWidth - x),
    Math.max(y, window.innerHeight - y)
  )
  try {
    const transition = doc.startViewTransition(async () => {
      update()
      // 等 Vue 完成图标/开关状态更新后再截取新主题画面
      await nextTick()
    })
    transition.ready.then(() => {
      // 水波纹扩散：半径分段放缓，形成一圈圈向外漾开的节奏
      doc.documentElement.animate(
        {
          clipPath: [
            `circle(0px at ${x}px ${y}px)`,
            `circle(${radius * 0.62}px at ${x}px ${y}px)`,
            `circle(${radius * 0.86}px at ${x}px ${y}px)`,
            `circle(${radius}px at ${x}px ${y}px)`
          ],
          offset: [0, 0.45, 0.72, 1]
        },
        {
          duration: 2200,
          easing: 'cubic-bezier(0.22, 1, 0.36, 1)',
          pseudoElement: '::view-transition-new(root)'
        }
      )
    }).catch(() => { /* 快速连点时浏览器可能跳过过渡，主题已切换 */ })
  } catch (e) {
    update()
  }
}

export function useTheme() {
  const isDark = computed(() => theme.value === 'dark')
  const toggleTheme = (event) => {
    const next = theme.value === 'dark' ? 'light' : 'dark'
    switchWithReveal(next, event)
  }
  return { theme, isDark, toggleTheme }
}
