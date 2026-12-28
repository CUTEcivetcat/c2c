import { describe, it, expect, beforeEach, afterEach } from 'vitest'
import { handleWheel } from './scrollIsolation'

function makeWheelEvent(target, deltaY = 0, deltaX = 0) {
  return {
    target,
    deltaX,
    deltaY,
    defaultPrevented: false,
    preventDefault() { this.defaultPrevented = true }
  }
}

function makeEl(tag, className = '', attrs = {}) {
  const el = document.createElement(tag)
  if (className) el.className = className
  for (const [k, v] of Object.entries(attrs)) el.setAttribute(k, v)
  return el
}

function setScroll(el, { scrollHeight, clientHeight, scrollTop = 0, overflowY = 'auto' }) {
  el.style.overflowY = overflowY
  Object.defineProperty(el, 'scrollHeight', { value: scrollHeight, configurable: true })
  Object.defineProperty(el, 'clientHeight', { value: clientHeight, configurable: true })
  el.scrollTop = scrollTop
}

describe('scrollIsolation 浮层滚轮隔离', () => {
  beforeEach(() => { document.body.innerHTML = '' })
  afterEach(() => { document.body.innerHTML = '' })

  it('普通页面区域不拦截滚轮', () => {
    const page = makeEl('div')
    document.body.appendChild(page)
    const event = makeWheelEvent(page, 100)
    expect(handleWheel(event)).toBe(false)
    expect(event.defaultPrevented).toBe(false)
  })

  it('鼠标在遮罩层上时不穿透滚动下层页面', () => {
    const overlay = makeEl('div', 'el-overlay')
    document.body.appendChild(overlay)
    const event = makeWheelEvent(overlay, 100)
    expect(handleWheel(event)).toBe(true)
    expect(event.defaultPrevented).toBe(true)
  })

  it('客服悬浮窗消息区内部可滚动时放行，滚动到边界后拦截', () => {
    const panel = makeEl('div', 'chat-widget-panel', { 'data-scroll-isolate': '' })
    const messages = makeEl('div', 'cw-messages')
    panel.appendChild(messages)
    document.body.appendChild(panel)
    setScroll(messages, { scrollHeight: 600, clientHeight: 200, scrollTop: 50 })

    const inner = makeWheelEvent(messages, 100)
    expect(handleWheel(inner)).toBe(false)
    expect(inner.defaultPrevented).toBe(false)

    messages.scrollTop = 400 // 已到底部
    const atBottom = makeWheelEvent(messages, 100)
    expect(handleWheel(atBottom)).toBe(true)
    expect(atBottom.defaultPrevented).toBe(true)

    messages.scrollTop = 0 // 已到顶部向上滚
    const atTop = makeWheelEvent(messages, -100)
    expect(handleWheel(atTop)).toBe(true)
    expect(atTop.defaultPrevented).toBe(true)
  })

  it('客服悬浮窗头部等不可滚动区域拦截滚轮', () => {
    const panel = makeEl('div', 'chat-widget-panel')
    const header = makeEl('div', 'cw-header')
    panel.appendChild(header)
    document.body.appendChild(panel)
    const event = makeWheelEvent(header, 100)
    expect(handleWheel(event)).toBe(true)
    expect(event.defaultPrevented).toBe(true)
  })

  it('快捷抽屉列表内部滚动放行，边界与遮罩拦截', () => {
    const overlay = makeEl('div', 'el-overlay')
    const drawer = makeEl('div', 'quick-drawer el-drawer')
    const body = makeEl('div', 'qd-body', { 'data-scroll-isolate': '' })
    drawer.appendChild(body)
    overlay.appendChild(drawer)
    document.body.appendChild(overlay)
    setScroll(body, { scrollHeight: 800, clientHeight: 300, scrollTop: 100 })

    const scrollEvent = makeWheelEvent(body, 120)
    expect(handleWheel(scrollEvent)).toBe(false)

    body.scrollTop = 500
    const edgeEvent = makeWheelEvent(body, 120)
    expect(handleWheel(edgeEvent)).toBe(true)
    expect(edgeEvent.defaultPrevented).toBe(true)

    const maskEvent = makeWheelEvent(overlay, 120)
    expect(handleWheel(maskEvent)).toBe(true)
    expect(maskEvent.defaultPrevented).toBe(true)
  })

  it('Element Plus 弹窗/气泡内部滚动容器可正常滚动，边界不穿透', () => {
    const overlay = makeEl('div', 'el-overlay')
    const dialog = makeEl('div', 'el-dialog')
    const body = makeEl('div', 'el-dialog__body')
    dialog.appendChild(body)
    overlay.appendChild(dialog)
    document.body.appendChild(overlay)
    setScroll(body, { scrollHeight: 500, clientHeight: 200, scrollTop: 0 })

    const downEvent = makeWheelEvent(body, 100)
    expect(handleWheel(downEvent)).toBe(false)

    const upEvent = makeWheelEvent(body, -100)
    expect(handleWheel(upEvent)).toBe(true)
    expect(upEvent.defaultPrevented).toBe(true)
  })
})
