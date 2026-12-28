<template>
  <div id="app-container" :class="{ 'mobile': isMobile }">
    <app-header v-if="showHeader" />
    <main class="main-content" :class="mainClass">
      <router-view v-slot="{ Component }">
        <!-- :duration 显式指定过渡时长：Vue 改用定时器结束过渡，不再依赖 transitionend 事件。
             修复偶发白屏：transitionend 在登录后弹窗/多接口同帧竞争时可能丢失，
             out-in 模式下旧页面（白底登录页）会永久卡在 opacity:0 的"离开中"状态遮住首页 -->
        <transition :name="transitionName" mode="out-in" :duration="200">
          <!-- 首页/搜索页缓存：从商品详情返回时保留分页、筛选和滚动位置 -->
          <keep-alive :include="keepAliveViews">
            <!-- key 用完整路径：路由参数变化时强制重建组件，避免复用旧数据（如 /product/1 → /product/2） -->
            <component :is="Component" :key="route.fullPath" />
          </keep-alive>
        </transition>
      </router-view>
    </main>
    <app-footer v-if="showFooter" />
    <!-- 手机端底部导航（闲鱼式，独立流程页不显示） -->
    <mobile-tab-bar v-if="showTabBar" />
    <!-- 回到顶部 -->
    <div v-show="showBackTop" class="back-top" @click="scrollToTop">
      <el-icon :size="22"><Top /></el-icon>
    </div>

    <!-- 全局悬浮 AI 客服入口（聊天全屏页隐藏） -->
    <chat-widget v-if="showWidget" />

    <!-- 全局登录弹窗（未登录操作就地弹出，蒙版遮罩当前页） -->
    <login-dialog />
    <!-- 二级列表页快捷抽屉（收藏 / 订单 / 公告等，可展开为整页） -->
    <quick-drawer />
    <!-- 全局右侧悬浮工具条（卖 / 消息 / 搜索 / 收藏 / 订单 / 客服 / 更多，桌面端） -->
    <side-toolbar v-if="showSideToolbar" />

    <!-- 活动弹窗（登录后拉取生效中活动，按账号一次性；独立流程页不弹出） -->
    <activity-popup v-if="showGlobalPopup" />

    <!-- 强制公告弹窗（登录后弹出，最低停留秒数内不可关闭；独立流程页不弹出） -->
    <el-dialog v-if="showGlobalPopup" v-model="forceDialog" :show-close="false" width="460px" class="force-dialog"
      :close-on-click-modal="false" :close-on-press-escape="false" align-center
      :destroy-on-close="true" :lock-scroll="false" @closed="onDialogClosed"
      :modal="false" append-to-body>
      <template #header>
        <div class="force-dialog-head">
          <span class="fd-icon">📢</span>
          <span>{{ current?.title || '平台公告' }}</span>
          <el-tag v-if="current?.isForce === 1" type="danger" size="small">强制阅读</el-tag>
        </div>
      </template>
      <div class="force-dialog-body">{{ current?.content }}</div>
      <template #footer>
        <div class="force-dialog-foot">
          <span v-if="remain > 0" class="remain-tip">请阅读 {{ remain }} 秒后可关闭…</span>
          <el-button v-else type="primary" @click="nextOrClose">
            {{ queue.length > 1 ? '下一条' : '我知道了' }}
          </el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, ref, watch, onMounted, onUnmounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useUserStore } from '@/stores/userStore'
import { getAnnouncementForce } from '@/api/announcement'
import AppHeader from './components/layout/AppHeader.vue'
import AppFooter from './components/layout/AppFooter.vue'
import MobileTabBar from './components/layout/MobileTabBar.vue'
import ChatWidget from './components/chat/ChatWidget.vue'
import LoginDialog from './components/layout/LoginDialog.vue'
import QuickDrawer from './components/layout/QuickDrawer.vue'
import SideToolbar from './components/layout/SideToolbar.vue'
import ActivityPopup from './components/popup/ActivityPopup.vue'

const route = useRoute()
const router = useRouter()
const store = useUserStore()
const isMobile = ref(window.innerWidth < 768)
const showBackTop = ref(false)

// ---- 强制公告弹窗 ----
const forceDialog = ref(false)
const queue = ref([])        // 待弹出的强制公告队列
const current = ref(null)    // 当前展示的公告
const remain = ref(0)        // 剩余停留秒数
const shownIds = ref([])     // 本次已展示的公告 id（用于会话内去重）
let countdownTimer = null
const readFlagKey = 'c2c_force_read'

// 独立流程页：隐藏头尾/客服窗
const hideLayoutPages = ['Chat', 'ChatList', 'RechargeH5']
// 需要缓存的列表页：从详情页返回时保留分页与滚动位置
const keepAliveViews = ['HomeView', 'ProductSearchView']
// 不弹全局活动/公告弹窗的页面：独立流程页 + 认证跳转页（登录/注册/找回密码）
const popupHiddenPages = [...hideLayoutPages, 'Login', 'Register', 'ForgotPassword']
const showGlobalPopup = computed(() => !popupHiddenPages.includes(route.name))

const showNext = () => {
  if (!queue.value.length) {
    forceDialog.value = false
    return
  }
  const item = queue.value.shift()
  current.value = item
  shownIds.value.push(item.id)
  remain.value = Number(item.minSeconds || 0)
  forceDialog.value = true
  if (countdownTimer) clearInterval(countdownTimer)
  if (remain.value > 0) {
    countdownTimer = setInterval(() => {
      remain.value--
      if (remain.value <= 0) { clearInterval(countdownTimer); countdownTimer = null }
    }, 1000)
  }
}
const nextOrClose = () => { showNext() }

// 弹窗完全关闭后：记录已读 id（会话内去重）并兜底恢复页面滚动
const onDialogClosed = () => {
  if (countdownTimer) { clearInterval(countdownTimer); countdownTimer = null }
  if (shownIds.value.length) {
    const readIds = JSON.parse(sessionStorage.getItem(readFlagKey) || '[]')
    const merged = Array.from(new Set(readIds.concat(shownIds.value)))
    sessionStorage.setItem(readFlagKey, JSON.stringify(merged))
  }
  shownIds.value = []
  current.value = null
  // 兜底：确保弹窗关闭后页面可滚动（防 Element Plus 锁滚动残留）
  document.body.style.overflow = ''
  document.documentElement.style.overflow = ''
  document.body.classList.remove('el-popup-parent--hidden')
}

// 登录后拉取强制公告并弹出（会话内只弹一次：sessionStorage 记录已读公告 id）；独立流程/认证页不打扰
watch(() => store.isLoggedIn(), async (loggedIn) => {
  if (!loggedIn) return
  if (popupHiddenPages.includes(route.name)) return
  try {
    const list = await getAnnouncementForce() || []
    const readIds = JSON.parse(sessionStorage.getItem(readFlagKey) || '[]')
    const unread = list.filter(a => !readIds.includes(a.id))
    if (!unread.length) return
    queue.value = unread.slice()
    if (queue.value.length) showNext()
  } catch (e) { /* 接口异常忽略，不影响使用 */ }
}, { immediate: true })

onUnmounted(() => { if (countdownTimer) clearInterval(countdownTimer) })

// 隐藏头尾的页面
const showHeader = computed(() => !hideLayoutPages.includes(route.name))
const showFooter = computed(() => !hideLayoutPages.includes(route.name))
// 悬浮客服窗：聊天全屏页与消息列表页不重复展示
const showWidget = computed(() => !hideLayoutPages.includes(route.name))
// 右侧工具条：聊天全屏页 / 登录等独立页不显示；个人主页自带左侧菜单，也不显示（避免重复入口）
const showSideToolbar = computed(() => !hideLayoutPages.includes(route.name) && !['Chat', 'Profile'].includes(route.name))
// 手机端底部导航：仅小屏 + 有头部的页面
const showTabBar = computed(() => isMobile.value && showHeader.value)
const mainClass = computed(() => ({
  'has-header': showHeader.value,
  'chat-page': route.name === 'Chat',
  'has-tabbar': showTabBar.value
}))
const transitionName = computed(() => 'fade')

// 响应式
const onResize = () => { isMobile.value = window.innerWidth < 768 }
const onScroll = () => { showBackTop.value = window.scrollY > 300 }
const scrollToTop = () => { window.scrollTo({ top: 0, behavior: 'smooth' }) }

onMounted(() => {
  window.addEventListener('resize', onResize)
  window.addEventListener('scroll', onScroll)
})
onUnmounted(() => {
  window.removeEventListener('resize', onResize)
  window.removeEventListener('scroll', onScroll)
})
</script>

<style>
#app-container {
  min-height: 100vh;
  min-height: 100dvh; /* 移动端动态viewport高度 */
  display: flex;
  flex-direction: column;
  background: transparent;
}
.main-content {
  flex: 1;
  width: 100%;
  animation: fadeIn 0.3s ease-out;
}
.main-content.has-header {
  margin-top: 60px;
}
/* 底部导航高度，避免遮挡内容 */
.main-content.has-tabbar { padding-bottom: calc(64px + env(safe-area-inset-bottom)); }
.main-content.chat-page {
  margin-top: 0;
  height: 100vh;
  overflow: hidden;
}

/* 路由过渡：仅轻微淡入，不做上下位移 */
.fade-enter-active, .fade-leave-active {
  transition: opacity 0.15s ease;
}
.fade-enter-from, .fade-leave-to { opacity: 0; }

/* 回到顶部 */
.back-top {
  position: fixed; bottom: 32px; right: 32px; z-index: 999;
  width: 44px; height: 44px; border-radius: 50%;
  background: var(--glass-bg);
  backdrop-filter: var(--glass-blur);
  -webkit-backdrop-filter: var(--glass-blur);
  border: 1px solid var(--glass-border);
  box-shadow: var(--glass-shadow);
  display: flex; align-items: center; justify-content: center;
  cursor: pointer; transition: all 0.3s;
  color: var(--c2c-text-secondary);
}
.back-top:hover { background: var(--c2c-primary); color: var(--c2c-on-primary); transform: translateY(-2px); }

/* 强制公告弹窗 */
.force-dialog { border-radius: 16px; }
.force-dialog-head {
  display: flex; align-items: center; gap: 8px; font-size: 17px; font-weight: 700;
}
.fd-icon { font-size: 20px; }
.force-dialog-body {
  white-space: pre-wrap; word-break: break-word;
  font-size: 14px; line-height: 1.9; color: var(--c2c-text-secondary);
  background: var(--c2c-bg-soft); border-radius: 12px; padding: 16px;
  max-height: 320px; overflow-y: auto; overscroll-behavior: contain;
}
.force-dialog-foot { display: flex; align-items: center; justify-content: space-between; }
.remain-tip { font-size: 13px; color: var(--c2c-text-secondary); font-weight: 600; }

@keyframes fadeIn { from { opacity: 0; } to { opacity: 1; } }

/* ===== 全局 uiverse 风格覆盖（用户端） ===== */

/* 卡片统一样式 */
#app-container .el-card {
  border-radius: 18px !important;
  border: 1px solid var(--c2c-line-soft) !important;
  background: var(--glass-bg-strong) !important;
  backdrop-filter: var(--glass-blur);
  -webkit-backdrop-filter: var(--glass-blur);
  transition: all 0.25s ease !important;
}
#app-container .el-card:hover {
  box-shadow: var(--glass-shadow) !important;
}

/* 按钮统一样式 */
#app-container .el-button {
  border-radius: 12px !important;
  font-weight: 600 !important;
  transition: all 0.2s ease !important;
}
#app-container .el-button--primary {
  background: linear-gradient(135deg, var(--c2c-primary), var(--c2c-primary-light)) !important;
  border: none !important;
  color: var(--c2c-on-primary) !important;
}
#app-container .el-button--primary:hover {
  background: linear-gradient(135deg, var(--c2c-primary-dark), var(--c2c-primary)) !important;
  transform: translateY(-1px);
  box-shadow: 0 4px 14px var(--c2c-primary-border) !important;
}
#app-container .el-button--primary:active {
  transform: translateY(0);
}
/* 钱包余额卡内的按钮：与反转后的卡片底色保持反差 */
#app-container .balance-actions .el-button--primary {
  background: var(--c2c-on-primary) !important;
  color: var(--c2c-primary) !important;
  box-shadow: none !important;
}
#app-container .balance-actions .el-button--primary:hover {
  background: var(--c2c-on-primary) !important;
  opacity: 0.86;
  transform: none;
  box-shadow: none !important;
}
#app-container .el-button--success {
  background: linear-gradient(135deg, #67c23a, #85ce61) !important;
  border: none !important;
  color: #fff !important;
}
#app-container .el-button--success:hover {
  box-shadow: 0 4px 14px rgba(103,194,58,0.3) !important;
  transform: translateY(-1px);
}
#app-container .el-button--danger {
  background: linear-gradient(135deg, var(--c2c-danger), #f06b5a) !important;
  border: none !important;
  color: #fff !important;
}
#app-container .el-button--danger:hover {
  box-shadow: 0 4px 14px rgba(231,76,60,0.3) !important;
  transform: translateY(-1px);
}
#app-container .el-button.is-plain {
  background: transparent !important;
  border: 1.5px solid currentColor !important;
}
#app-container .el-button.is-plain:hover {
  transform: translateY(-1px);
  box-shadow: 0 4px 12px rgba(0,0,0,0.06) !important;
}

/* 输入框统一样式 */
#app-container .el-input__wrapper {
  border-radius: 12px !important;
  box-shadow: 0 1px 4px rgba(0,0,0,0.02) !important;
  transition: all 0.2s ease !important;
}
#app-container .el-input__wrapper:focus-within {
  box-shadow: 0 0 0 3px var(--c2c-primary-soft) !important;
  border-color: var(--c2c-primary) !important;
}
#app-container .el-select .el-input__wrapper {
  border-radius: 12px !important;
}

/* 标签统一样式 */
#app-container .el-tag {
  border-radius: 8px !important;
  font-weight: 600 !important;
  border: none !important;
}

/* 弹窗统一样式 */
#app-container .el-dialog {
  border-radius: 20px !important;
  overflow: hidden;
}
#app-container .el-dialog__header {
  padding: 24px 24px 0 !important;
  font-weight: 700 !important;
}
#app-container .el-dialog__body {
  padding: 20px 24px !important;
}
#app-container .el-dialog__footer {
  padding: 0 24px 20px !important;
}

/* 分页统一样式 */
#app-container .el-pagination {
  font-weight: 500;
  padding: 12px 0 !important;
}
#app-container .el-pagination button {
  border-radius: 8px !important;
}
#app-container .el-pager li {
  border-radius: 8px !important;
  font-weight: 600 !important;
}

@media (max-width: 768px) {
  .back-top { bottom: 20px; right: 12px; width: 38px; height: 38px; }
  .main-content.has-header { margin-top: 56px; }
}
@media (max-width: 480px) {
  .back-top { bottom: 16px; right: 10px; width: 34px; height: 34px; }
}

/* ===== 浮层滚动隔离：弹窗/抽屉/悬浮面板滚动到边界时不穿透滚动下层页面 ===== */
.el-dialog__body,
.el-drawer__body,
.el-overlay,
.el-overlay-dialog,
.el-popper,
.el-message-box,
.chat-widget-panel,
.cw-messages,
.cw-chips,
.cw-human,
.qd-body,
.force-dialog-body,
.mobile-menu,
.st-search-pop,
.st-more,
[data-scroll-isolate] {
  overscroll-behavior: contain;
}

</style>
