import { describe, it, expect, beforeEach, afterEach, vi } from 'vitest'
import { nextTick } from 'vue'
import { useTheme } from './useTheme'

const { theme, isDark, toggleTheme } = useTheme()

describe('useTheme 明暗切换与扩散动画', () => {
  beforeEach(() => {
    theme.value = 'light'
    document.documentElement.classList.remove('dark')
    document.documentElement.style.colorScheme = ''
  })

  afterEach(() => {
    delete document.startViewTransition
    document.documentElement.classList.remove('dark')
    document.documentElement.style.colorScheme = ''
    vi.restoreAllMocks()
  })

  it('不支持 View Transition 时直接完成主题切换', () => {
    toggleTheme()
    expect(isDark.value).toBe(true)
    expect(document.documentElement.classList.contains('dark')).toBe(true)
    expect(document.documentElement.style.colorScheme).toBe('dark')

    toggleTheme()
    expect(isDark.value).toBe(false)
    expect(document.documentElement.classList.contains('dark')).toBe(false)
  })

  it('从点击位置生成圆形扩散的 View Transition 动画', async () => {
    const animate = vi.fn()
    Object.defineProperty(document.documentElement, 'animate', {
      value: animate,
      configurable: true
    })

    let updateCallback
    const ready = Promise.resolve()
    document.startViewTransition = vi.fn((cb) => {
      updateCallback = cb
      return { ready, finished: Promise.resolve() }
    })

    const button = document.createElement('button')
    document.body.appendChild(button)
    toggleTheme({ clientX: 120, clientY: 80, detail: 1, currentTarget: button, target: button })

    expect(document.startViewTransition).toHaveBeenCalledTimes(1)
    await updateCallback()
    await nextTick()
    await Promise.resolve()
    await Promise.resolve()

    expect(document.documentElement.classList.contains('dark')).toBe(true)
    expect(animate).toHaveBeenCalledTimes(1)
    const [keyframes, options] = animate.mock.calls[0]
    expect(keyframes.clipPath).toHaveLength(4)
    expect(keyframes.clipPath[0]).toBe('circle(0px at 120px 80px)')
    expect(keyframes.clipPath[3]).toMatch(/^circle\(\d+(\.\d+)?px at 120px 80px\)$/)
    expect(keyframes.offset).toEqual([0, 0.45, 0.72, 1])
    expect(options.duration).toBe(2200)
    expect(options.pseudoElement).toBe('::view-transition-new(root)')
    button.remove()
  })
})
