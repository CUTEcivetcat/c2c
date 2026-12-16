/**
 * 二级列表页"悬浮窗 + 可展开"快捷抽屉
 *
 * 用法：
 *   import { openQuickDrawer } from '@/composables/useQuickDrawer'
 *   openQuickDrawer('favorite')                 // 打开我的收藏
 *   openQuickDrawer('order', { tab: 'sell' })   // 打开订单，并切到"卖出"
 *
 * 抽屉右侧滑出，宽度固定；点"展开"跳转到对应整页路由。
 *
 * @author wzh
 */
import { reactive } from 'vue'

// key → { title, path(整页路由), component(懒加载), props(透传给页面组件) }
export const QUICK_DRAWER_REGISTRY = {
  chat: { title: '消息', path: '/chat', component: () => import('@/views/ChatListView.vue') },
  publish: { title: '发布闲置', path: '/publish', width: '720px', component: () => import('@/views/ProductPublishView.vue') },
  suggestion: { title: '意见反馈', path: '/suggestion', component: () => import('@/views/SuggestionView.vue') },
  favorite: { title: '我的收藏', path: '/favorite', component: () => import('@/views/FavoriteListView.vue') },
  order: { title: '我的订单', path: '/order/list', component: () => import('@/views/OrderListView.vue') },
  announcement: { title: '平台公告', path: '/announcement', component: () => import('@/views/AnnouncementListView.vue') },
  intent: { title: '我的意向', path: '/intent', component: () => import('@/views/IntentListView.vue') },
  browseHistory: { title: '最近浏览', path: '/browse-history', component: () => import('@/views/BrowseHistoryView.vue') },
  report: { title: '我的举报', path: '/my/report', component: () => import('@/views/MyReportView.vue') },
  appeal: { title: '我的整改申诉', path: '/my/appeal', component: () => import('@/views/MyAppealView.vue') },
  // 以下仅用于个人主页左侧菜单的本页内嵌（不在右侧工具条里）
  wallet: { title: '我的钱包', path: '/wallet', component: () => import('@/views/WalletView.vue') },
  profileEdit: { title: '个人资料', path: '/profile/edit', component: () => import('@/views/ProfileEditView.vue') },
  address: { title: '收货地址', path: '/address', component: () => import('@/views/AddressListView.vue') },
  coupon: { title: '优惠券', path: '/coupon/my', component: () => import('@/views/CouponMyView.vue') },
  review: { title: '审核工作台', path: '/review', component: () => import('@/views/ReviewWorkbenchView.vue') }
}

export const quickDrawer = reactive({ visible: false, key: '', props: {}, sticky: true })
// sticky：true = 点击打开，只能手动关闭；false = 悬停打开，鼠标离开抽屉即关闭

export const openQuickDrawer = (key, props = {}, { sticky = true } = {}) => {
  if (!QUICK_DRAWER_REGISTRY[key]) return
  quickDrawer.key = key
  quickDrawer.props = props
  quickDrawer.sticky = sticky
  quickDrawer.visible = true
}
export const stickQuickDrawer = () => { quickDrawer.sticky = true } // 点击抽屉内容后转为常驻
// 悬停打开的抽屉：鼠标离开工具条 / 抽屉 300ms 内没有回来就关闭（工具条与抽屉共用同一个计时器）
let hoverTimer = null
export const scheduleHoverClose = () => {
  if (quickDrawer.sticky) return
  clearTimeout(hoverTimer)
  hoverTimer = setTimeout(() => { if (!quickDrawer.sticky) quickDrawer.visible = false }, 300)
}
export const cancelHoverClose = () => { clearTimeout(hoverTimer); hoverTimer = null }
export const closeQuickDrawer = () => { cancelHoverClose(); quickDrawer.visible = false }
