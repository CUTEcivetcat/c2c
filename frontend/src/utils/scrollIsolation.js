/**
 * 浮层滚轮滚动隔离。
 *
 * 在弹窗、抽屉、气泡浮层、客服/搜索悬浮面板上滚动鼠标时：
 * - 浮层内部仍有可滚动区域且还能继续滚动 → 允许原生滚动（保留列表/消息区正常滚动）；
 * - 已到顶部/底部边缘，或鼠标位于不可滚动区域 → 阻止事件默认行为，避免滚轮穿透滚动下层页面。
 *
 * 说明：capture 阶段监听 window 的 wheel 事件，能在浏览器执行默认滚动前拦截；
 * 同时要求监听器为 passive: false，否则 preventDefault 不会生效。
 */

const OVERLAY_SELECTOR = [
  '.el-overlay',
  '.el-popper',
  '.el-dialog',
  '.el-drawer',
  '.el-message-box',
  '.chat-widget-panel',
  '.quick-drawer',
  '.st-search-pop',
  '.st-more-pop',
  '.mobile-menu-mask',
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

/**
 * 判断目标节点到浮层根节点之间是否有能消费本次滚动的滚动容器。
 */
export function canConsumeWheel(target, root, deltaX = 0, deltaY = 0) {
  let node = target instanceof Element ? target : null
  while (node && node !== document.documentElement && node !== document.body) {
    if (deltaY && canScrollY(node, deltaY)) return true
    if (deltaX && canScrollX(node, deltaX)) return true
    if (node === root) break
    node = node.parentElement
  }
  return false
}

/**
 * 处理单个 wheel 事件；返回是否被拦截（便于单元测试）。
 */
export function handleWheel(event) {
  if (!event || event.defaultPrevented) return false
  const target = event.target
  if (!(target instanceof Element)) return false
  const root = target.closest(OVERLAY_SELECTOR)
  if (!root) return false
  const deltaX = event.deltaX || 0
  const deltaY = event.deltaY || 0
  if (deltaX === 0 && deltaY === 0) return false
  if (canConsumeWheel(target, root, deltaX, deltaY)) return false
  event.preventDefault()
  return true
}

/**
 * 安装全局滚轮滚动隔离，返回卸载函数。
 */
export function installScrollIsolation(targetWindow = window) {
  if (!targetWindow || typeof targetWindow.addEventListener !== 'function') return () => {}
  const listener = (event) => handleWheel(event)
  targetWindow.addEventListener('wheel', listener, { passive: false, capture: true })
  return () => targetWindow.removeEventListener('wheel', listener, { capture: true })
}
