/**
 * 管理端浮层滚轮滚动隔离（与用户端一致）。
 * 在弹窗/抽屉/气泡浮层内滚动到边界时阻止滚轮穿透滚动下层页面。
 */

const OVERLAY_SELECTOR = [
  '.el-overlay',
  '.el-popper',
  '.el-dialog',
  '.el-drawer',
  '.el-message-box',
  '[data-scroll-isolate]'
].join(',')

const SCROLLABLE_OVERFLOW = /(auto|scroll|overlay)/

function isScrollableY(el) {
  const style = window.getComputedStyle(el)
  return SCROLLABLE_OVERFLOW.test(style.overflowY) && el.scrollHeight > el.clientHeight + 1
}

function isScrollableX(el) {
  const style = window.getComputedStyle(el)
  return SCROLLABLE_OVERFLOW.test(style.overflowX) && el.scrollWidth > el.clientWidth + 1
}

function canScrollY(el, deltaY) {
  if (!isScrollableY(el)) return false
  if (deltaY > 0) return el.scrollTop + el.clientHeight < el.scrollHeight - 1
  if (deltaY < 0) return el.scrollTop > 0
  return false
}

function canScrollX(el, deltaX) {
  if (!isScrollableX(el)) return false
  if (deltaX > 0) return el.scrollLeft + el.clientWidth < el.scrollWidth - 1
  if (deltaX < 0) return el.scrollLeft > 0
  return false
}

function canConsumeWheel(target, root, deltaX = 0, deltaY = 0) {
  let node = target instanceof Element ? target : null
  while (node && node !== document.documentElement && node !== document.body) {
    if (deltaY && canScrollY(node, deltaY)) return true
    if (deltaX && canScrollX(node, deltaX)) return true
    if (node === root) break
    node = node.parentElement
  }
  return false
}

function handleWheel(event) {
  if (!event || event.defaultPrevented) return
  const target = event.target
  if (!(target instanceof Element)) return
  const root = target.closest(OVERLAY_SELECTOR)
  if (!root) return
  const deltaX = event.deltaX || 0
  const deltaY = event.deltaY || 0
  if (deltaX === 0 && deltaY === 0) return
  if (canConsumeWheel(target, root, deltaX, deltaY)) return
  event.preventDefault()
}

export function installScrollIsolation(targetWindow = window) {
  if (!targetWindow || typeof targetWindow.addEventListener !== 'function') return () => {}
  const listener = (event) => handleWheel(event)
  targetWindow.addEventListener('wheel', listener, { passive: false, capture: true })
  return () => targetWindow.removeEventListener('wheel', listener, { capture: true })
}
