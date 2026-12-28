<template>
  <header class="app-header">
    <div class="header-inner">
      <!-- 手机汉堡按钮 -->
      <button class="hamburger-btn" @click="mobileMenuOpen=!mobileMenuOpen">
        <el-icon :size="22"><component :is="mobileMenuOpen ? 'Close' : 'Menu'" /></el-icon>
      </button>

      <!-- Logo + 「首页」导航项：和右侧 消息/收藏/公告 同一套样式，自然表达"点这里回首页" -->
      <router-link to="/" class="logo" aria-label="回到首页">
        <span class="logo-icon">🌾</span>
        <span class="logo-text">青禾集市</span>
        <span class="logo-sub">二手</span>
      </router-link>
      <router-link to="/" class="nav-item home-item" :class="{ active: route.name === 'Home' }" aria-label="首页">
        <el-icon :size="22"><HomeFilled /></el-icon>
        <span>首页</span>
      </router-link>

      <!-- 搜索栏：首页 / 搜索页常驻展开；其它页面收成一个图标，点击再展开输入框 -->
      <div class="search-bar" :class="{ compact: !searchExpanded }">
        <button v-if="!searchExpanded" type="button" class="search-compact-btn" aria-label="搜索商品" title="搜索商品" @click="expandSearch">
          <el-icon :size="18"><Search /></el-icon>
        </button>
        <div v-else class="search-input-wrap">
          <el-icon class="search-icon"><Search /></el-icon>
          <input ref="searchInputRef" v-model="keyword" type="search" placeholder="搜索你想要的二手好物…" class="search-input" aria-label="搜索商品" @keyup.enter="goSearch" @keydown.esc="searchExpanded = false" />
          <button v-if="keyword" class="search-clear" @click="keyword=''" type="button" aria-label="清空"><el-icon><Close /></el-icon></button>
          <button class="search-btn" type="button" @click="goSearch">搜索</button>
        </div>
      </div>

      <!-- 桌面端操作 -->
      <div class="nav-actions hidden-mobile">
        <theme-toggle class="header-theme-toggle" />
        <template v-if="store.isLoggedIn()">
          <!-- 发布闲置 / 消息 / 收藏 / 公告 已统一收进右侧悬浮工具条，顶栏不再重复 -->
          <router-link v-if="store.userInfo?.role === 2" to="/review" class="review-entry" @click="mobileMenuOpen=false">🛡️ 审核</router-link>
          <!-- 用户菜单：鼠标悬浮展开（闲鱼式：头像卡 + 买/卖/收藏三行 + 退出/保存登录） -->
          <el-dropdown ref="userMenuRef" trigger="hover" popper-class="user-dropdown" :hide-time="120" @visible-change="onMenuVisible">
            <div class="user-avatar-btn">
              <el-avatar :size="34" :src="store.userInfo?.avatarUrl || ''" style="background:linear-gradient(135deg,var(--c2c-primary),var(--c2c-primary-light))">{{ store.userInfo?.nickname?.charAt(0) || 'U' }}</el-avatar>
            </div>
            <template #dropdown>
              <div class="ud">
                <div class="ud-card" @click="pick(() => goProfileView())" title="进入个人中心">
                  <el-avatar :size="56" :src="store.userInfo?.avatarUrl || ''" class="ud-avatar">{{ store.userInfo?.nickname?.charAt(0) || 'U' }}</el-avatar>
                  <div class="ud-user">
                    <strong>{{ store.userInfo?.nickname }}</strong>
                    <span>信誉 {{ store.userInfo?.reputationScore || '5.0' }}<i></i>{{ counts.sellOrders }} 单卖出</span>
                  </div>
                  <span class="ud-card-home">个人主页</span>
                  <el-icon class="ud-card-arrow"><ArrowRight /></el-icon>
                </div>
                <div class="ud-rows">
                  <a class="ud-row" @click="pick(() => goProfileView('order', 'buy'))">
                    <span class="ud-row-label">我买到的</span>
                    <span class="ud-row-val"><em>{{ counts.buy }}</em><el-icon><ArrowRight /></el-icon></span>
                  </a>
                  <a class="ud-row" @click="pick(() => goProfileView('order', 'sell'))">
                    <span class="ud-row-label">我卖出的</span>
                    <span class="ud-row-val"><em>{{ counts.sellOrders }}</em><el-icon><ArrowRight /></el-icon></span>
                  </a>
                  <a class="ud-row" @click="pick(() => goProfileView('favorite'))">
                    <span class="ud-row-label">我的收藏</span>
                    <span class="ud-row-val"><em>{{ counts.fav }}</em><el-icon><ArrowRight /></el-icon></span>
                  </a>
                </div>
                <!-- 次要入口（个人中心 / 地址 / 意向）已全部在个人主页左侧菜单里，这里不再重复 -->
                <div class="ud-links" v-if="store.userInfo?.role === 1 || store.userInfo?.role === 2">
                  <a v-if="store.userInfo?.role === 2" @click="pick(() => goProfileView('review'))"><el-icon><Checked /></el-icon>审核工作台</a>
                  <a v-if="store.userInfo?.role === 1" @click="pick(goAdmin)"><el-icon><Monitor /></el-icon>管理后台</a>
                </div>
                <div class="ud-foot">
                  <button class="ud-logout" type="button" @click="pick(handleLogout)"><el-icon><SwitchButton /></el-icon>退出登录</button>
                  <label class="ud-remember">保存登录信息<el-switch v-model="remember" size="small" @change="onRememberChange" /></label>
                </div>
              </div>
            </template>
          </el-dropdown>
        </template>
        <template v-else>
          <!-- 公告对游客开放：未登录也能从顶栏查看 -->
          <button type="button" class="nav-item" @click="openQuickDrawer('announcement')">
            <el-icon :size="22"><Bell /></el-icon>
            <span>公告</span>
          </button>
          <el-button type="primary" size="large" round @click="store.openLoginDialog()">登录 / 注册</el-button>
        </template>
      </div>

      <!-- 手机端：未登录显示登录按钮；登录后显示消息入口（带未读角标） -->
      <div class="mobile-auth" v-if="!store.isLoggedIn()">
        <el-button type="primary" size="small" round @click="store.openLoginDialog()">登录</el-button>
      </div>
      <router-link v-else to="/chat" class="mobile-auth mobile-msg-btn" aria-label="消息">
        <el-badge :value="unread" :hidden="!unread" :max="99"><el-icon :size="24"><ChatDotRound /></el-icon></el-badge>
      </router-link>
    </div>

    <!-- 手机端菜单：左侧抽出的窄面板 + 半透明遮罩（点遮罩关闭），不再整屏铺满 -->
    <transition name="slide">
      <div v-if="mobileMenuOpen" class="mobile-menu-mask" @click="mobileMenuOpen=false">
      <div class="mobile-menu" @click.stop>
        <div class="mobile-search">
          <input v-model="keyword" type="text" placeholder="搜索商品…" @keyup.enter="goSearch;mobileMenuOpen=false" />
        </div>
        <router-link to="/" class="mobile-nav-item" @click="mobileMenuOpen=false">🏠 首页</router-link>
        <router-link to="/search" class="mobile-nav-item" @click="mobileMenuOpen=false">🔍 搜索</router-link>
        <!-- 工具条在手机端隐藏，这里补齐公告 / 反馈 / 客服入口 -->
        <div class="mobile-nav-item" @click="mobileMenuOpen=false; openQuickDrawer('announcement')">📢 平台公告</div>
        <div class="mobile-nav-item" @click="mobileMenuOpen=false; openQuickDrawer('suggestion')">📝 意见反馈</div>
        <div class="mobile-nav-item" @click="mobileMenuOpen=false; openService()">🎧 在线客服</div>
        <div class="mobile-nav-item mobile-theme-row" @click="toggleTheme">
          <span>{{ isDark ? '☀️ 浅色模式' : '🌙 深色模式' }}</span>
          <theme-toggle />
        </div>
        <template v-if="store.isLoggedIn()">
          <router-link to="/publish" class="mobile-nav-item" @click="mobileMenuOpen=false">➕ 发布商品</router-link>
          <router-link to="/chat" class="mobile-nav-item" @click="mobileMenuOpen=false">💬 消息<el-badge v-if="unread" :value="unread" style="margin-left:6px" /></router-link>
          <router-link to="/favorite" class="mobile-nav-item" @click="mobileMenuOpen=false">⭐ 收藏</router-link>
          <router-link to="/profile" class="mobile-nav-item" @click="mobileMenuOpen=false">👤 个人中心</router-link>
          <router-link to="/order/list" class="mobile-nav-item" @click="mobileMenuOpen=false">📋 我的订单</router-link>
          <router-link to="/intent" class="mobile-nav-item" @click="mobileMenuOpen=false">🎯 我的意向</router-link>
          <router-link to="/my/report" class="mobile-nav-item" @click="mobileMenuOpen=false">⚑ 我的举报</router-link>
          <router-link to="/my/appeal" class="mobile-nav-item" @click="mobileMenuOpen=false">🔁 我的整改申诉</router-link>
          <router-link v-if="store.userInfo?.role === 2" to="/review" class="mobile-nav-item" @click="mobileMenuOpen=false">🛡️ 审核工作台</router-link>
          <router-link to="/address" class="mobile-nav-item" @click="mobileMenuOpen=false">📍 收货地址</router-link>
          <div class="mobile-nav-item" @click="handleLogout">🚪 退出登录</div>
        </template>
      </div>
      </div>
    </transition>
  </header>
</template>

<script setup>
import { ref, watch, onMounted, onUnmounted, nextTick } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { useUserStore } from '@/stores/userStore'
import { useCouponStore } from '@/stores/couponStore'
import { getUnreadCount } from '@/api/im'
import { useTheme } from '@/composables/useTheme'
import ThemeToggle from './ThemeToggle.vue'
import { openQuickDrawer } from '@/composables/useQuickDrawer'
const openService = () => window.dispatchEvent(new CustomEvent('c2c-open-widget'))
import { getBuyerOrders, getSellerOrders } from '@/api/order'
import { getFavorites } from '@/api/favorite'
import { isRememberLogin, setRememberLogin, migrateAuth } from '@/utils/auth'

const router = useRouter()
const route = useRoute()
const store = useUserStore()
const couponStore = useCouponStore()
const { isDark, toggleTheme } = useTheme()
const keyword = ref('')
const unread = ref(0)
const mobileMenuOpen = ref(false)

const goSearch = () => { if (keyword.value.trim()) { router.push({ name: 'Search', query: { keyword: keyword.value.trim() } }); mobileMenuOpen.value = false } }

// 顶栏搜索：首页 / 搜索页常驻；其它页面折叠成图标，点击展开并聚焦（Esc 收起）
const SEARCH_ALWAYS = ['Home', 'Search']
const searchExpanded = ref(SEARCH_ALWAYS.includes(route.name))
const searchInputRef = ref(null)
const expandSearch = async () => { searchExpanded.value = true; await nextTick(); searchInputRef.value?.focus?.() }
watch(() => route.name, (n) => { searchExpanded.value = SEARCH_ALWAYS.includes(n) })

// 用户菜单：买/卖/收藏数量在菜单首次展开时懒加载（不随首屏请求）
const counts = ref({ buy: 0, sellOrders: 0, fav: 0, sell: 0 })
let countsLoaded = false
const loadCounts = async () => {
  if (countsLoaded) return
  countsLoaded = true
  const pick = (r) => Number(r?.total || 0)
  const [b, s, f] = await Promise.allSettled([
    getBuyerOrders({ page: 1, size: 1 }), getSellerOrders({ page: 1, size: 1 }), getFavorites({ page: 1, size: 1 })
  ])
  if (b.status === 'fulfilled') counts.value.buy = pick(b.value)
  if (s.status === 'fulfilled') counts.value.sellOrders = pick(s.value)
  if (f.status === 'fulfilled') counts.value.fav = pick(f.value)
}
const onMenuVisible = (visible) => { if (visible) loadCounts() }

// "保存登录信息"：开 → 关浏览器仍登录；关 → 关标签页即退出（登录态搬到 sessionStorage）
const remember = ref(isRememberLogin())
const onRememberChange = (v) => { setRememberLogin(v); migrateAuth() }
// 登录态变化（登录 / 退出）后清掉缓存的数量，下次悬浮重新拉
watch(() => store.token, () => { countsLoaded = false; counts.value = { buy: 0, sellOrders: 0, fav: 0, sell: 0 } })

// 自定义内容不会像 el-dropdown-item 那样自动收起，点击后手动关闭
const userMenuRef = ref(null)
const pick = (fn) => { userMenuRef.value?.handleClose?.(); fn() }
// 顶栏 / 头像菜单里的列表类入口：统一进入个人主页并在右侧内嵌对应面板（/profile?view=xxx）
const goProfileView = (view, tab) => {
  const q = { view }
  if (tab) q.tab = tab
  router.push({ path: '/profile', query: q })
  mobileMenuOpen.value = false
}
const handleLogout = async () => { await store.logout(); couponStore.invalidate(); countsLoaded = false; counts.value = { buy: 0, sellOrders: 0, fav: 0, sell: 0 }; router.push('/'); mobileMenuOpen.value = false }
// 管理后台入口：开发环境跳本地管理端(5174)，生产跳 /admin/
const goAdmin = () => {
  const url = import.meta.env.DEV ? 'http://localhost:5174/' : '/admin/'
  window.open(url, '_blank', 'noopener')
}

// 未读角标：不主动轮询/推送，仅在"登录后"和"页面切换时"刷新（按需同步）
const fetchUnread = async () => {
  if (!store.isLoggedIn()) return
  try { const r = await getUnreadCount(); unread.value = r.unreadTotal || 0 } catch (e) { /* */ }
}
// 客服悬浮窗/聊天页标记已读后广播此事件，角标同步清零（否则会停留在进入页面时的旧数字）
const onImRead = () => { fetchUnread() }
onMounted(() => { fetchUnread(); window.addEventListener('c2c-im-read', onImRead) })
onUnmounted(() => { window.removeEventListener('c2c-im-read', onImRead) })
watch(() => route.fullPath, () => { fetchUnread() })
</script>

<style scoped>
/* 顶栏：实色白底 + 细分割线（闲鱼式平铺） */
.app-header { position: fixed; top: 0; left: 0; right: 0; z-index: 1000; height: 60px; background: var(--c2c-surface); border-bottom: 1px solid var(--c2c-line-soft); }
html.dark .app-header { background: var(--c2c-surface); }
.header-inner { max-width: 1600px; margin: 0 auto; height: 100%; padding: 0 24px; display: flex; align-items: center; gap: 16px; }

/* Logo */
.logo { display: flex; align-items: center; gap: 4px; text-decoration: none; white-space: nowrap; flex-shrink: 0; }
/* Logo 右侧的「首页」项：复用 nav-item 样式，与右侧图标项保持一致 */
.home-item { flex-shrink: 0; margin-right: 4px; }
.home-item.active { color: var(--c2c-primary); }
.logo-icon { font-size: 24px; }
.logo-text { font-size: 20px; font-weight: 800; color: var(--c2c-text); letter-spacing: -0.5px; }
.logo-sub { font-size: 10px; color: var(--c2c-on-primary); background: var(--c2c-primary); padding: 1px 6px; border-radius: 6px; font-weight: 600; }

/* 搜索栏：圆角输入框 + 内嵌橙色搜索按钮 */
.search-bar { flex: 1; max-width: 560px; margin: 0 auto; }
.search-bar.compact { max-width: none; display: flex; justify-content: center; }
.search-compact-btn {
  width: 36px; height: 36px; border-radius: 50%; border: none; cursor: pointer;
  background: var(--c2c-bg-soft); color: var(--c2c-text-secondary);
  display: flex; align-items: center; justify-content: center; transition: background 0.15s, color 0.15s;
}
.search-compact-btn:hover { background: var(--c2c-primary-soft); color: var(--c2c-primary); }
.search-input-wrap {
  display: flex; align-items: center; gap: 8px;
  background: var(--c2c-bg-soft); border-radius: 20px; padding: 0 4px 0 16px; height: 40px;
  transition: all 0.2s ease; border: 2px solid transparent;
}
html.dark .search-input-wrap { background: var(--c2c-bg-soft); }
.search-input-wrap:focus-within { background: var(--c2c-surface); border-color: var(--c2c-primary); }
.search-icon { font-size: 16px; color: var(--c2c-text-muted); flex-shrink: 0; }
.search-input { flex: 1; min-width: 0; border: none; outline: none; background: transparent; font-size: 14px; color: var(--c2c-text); }
.search-input::placeholder { color: var(--c2c-text-muted); }
.search-input::-webkit-search-cancel-button { display: none; }
.search-clear { border: none; background: var(--c2c-border); cursor: pointer; width: 20px; height: 20px; border-radius: 50%; display: flex; align-items: center; justify-content: center; font-size: 10px; transition: all 0.2s; flex-shrink: 0; }
.search-clear:hover { background: var(--c2c-text-muted); color: var(--c2c-on-primary); }
.search-btn {
  flex-shrink: 0; height: 32px; padding: 0 18px; border: none; border-radius: 16px;
  background: var(--c2c-primary); color: var(--c2c-on-primary); font-size: 14px; font-weight: 600; cursor: pointer;
  transition: background 0.2s;
}
.search-btn:hover { background: var(--c2c-primary-dark); }

/* 桌面操作 */
.nav-actions { display: flex; align-items: center; gap: 10px; flex-shrink: 0; }
.btn-publish { display: flex; align-items: center; gap: 4px; background: var(--c2c-primary); color: var(--c2c-on-primary); padding: 8px 16px; border-radius: 20px; font-size: 14px; font-weight: 600; text-decoration: none; transition: all 0.2s; }
.btn-publish:hover { background: var(--c2c-primary-dark); color: var(--c2c-on-primary); }
.review-entry {
  display: flex; align-items: center; padding: 4px 12px; border-radius: 16px;
  background: var(--c2c-primary-soft); color: var(--c2c-primary); font-size: 13px; font-weight: 700;
  text-decoration: none; transition: all 0.25s; white-space: nowrap;
}
.review-entry:hover { background: var(--c2c-primary); color: var(--c2c-on-primary); }
/* 图标 + 小字标签（闲鱼式导航项） */
.nav-item {
  display: flex; flex-direction: column; align-items: center; gap: 1px;
  min-width: 44px; padding: 4px 6px; border-radius: 8px;
  color: var(--c2c-text-secondary); text-decoration: none; font-size: 11px;
  background: none; border: none; cursor: pointer; font-family: inherit;
  transition: color 0.2s;
}
.nav-item:hover { color: var(--c2c-primary); }
.nav-icon-btn { width: 34px; height: 34px; display: flex; align-items: center; justify-content: center; border-radius: 50%; color: var(--c2c-text-secondary); transition: all 0.2s; text-decoration: none; background: none; border: none; cursor: pointer; }
.nav-icon-btn:hover { background: var(--c2c-bg-soft); color: var(--c2c-primary); }
.header-theme-toggle { margin: 0 2px; }
.user-avatar-btn { cursor: pointer; padding: 1px; border-radius: 50%; transition: all 0.2s; }
.user-avatar-btn:hover { box-shadow: 0 0 0 3px var(--c2c-primary-border); }

/* 汉堡按钮 / 手机端 */
.hamburger-btn { display: none; border: none; background: none; cursor: pointer; padding: 6px; color: var(--c2c-text); }
.mobile-auth { display: none; margin-left: auto; flex-shrink: 0; }
.mobile-msg-btn { color: var(--c2c-text); display: none; align-items: center; }

/* 手机菜单 */
.mobile-menu-mask { position: fixed; inset: 0; z-index: 998; background: rgba(0, 0, 0, 0.35); }
.mobile-menu { display: none; position: absolute; top: 62px; left: 8px; bottom: auto; width: 76%; max-width: 300px; max-height: calc(100vh - 72px); background: var(--glass-bg-strong); padding: 6px 12px 12px; overflow-y: auto; border-radius: 16px; box-shadow: 0 10px 30px rgba(0, 0, 0, 0.18); }
.mobile-search { margin-bottom: 12px; display: none; }
.mobile-nav-item { display: block; padding: 14px 8px; font-size: 16px; color: var(--c2c-text); text-decoration: none; border-bottom: 1px solid var(--c2c-line-soft); cursor: pointer; transition: all 0.2s; }
.mobile-nav-item:hover { color: var(--c2c-primary); background: var(--c2c-primary-soft); padding-left: 14px; }
.mobile-theme-row { display: flex; align-items: center; justify-content: space-between; gap: 12px; }
.mobile-theme-row:hover { padding-left: 8px; }
.slide-enter-active, .slide-leave-active { transition: opacity 0.2s ease; }
.slide-enter-active .mobile-menu, .slide-leave-active .mobile-menu { transition: transform 0.22s ease; }
.slide-enter-from, .slide-leave-to { opacity: 0; }
.slide-enter-from .mobile-menu, .slide-leave-to .mobile-menu { transform: translateX(-16px); }

/* 响应式 */
@media (max-width: 768px) {
  .hidden-mobile { display: none !important; }
  .hamburger-btn { display: block; }
  .mobile-auth { display: flex; }
  .mobile-msg-btn { display: flex; }
  .mobile-menu { display: block; }
  .logo-icon { font-size: 22px; }
  .logo-text { display: none; }
  .logo-sub { display: none; }
  .header-inner { padding: 0 10px; gap: 8px; height: 56px; }
  .app-header { height: 56px; }
  .mobile-menu { top: 62px; }
  .search-input-wrap { height: 36px; padding-left: 12px; }
  .search-input { font-size: 13px; }
  .search-btn { height: 28px; padding: 0 12px; font-size: 13px; }
}
@media (min-width: 769px) {
  .mobile-menu { display: none !important; }
}
</style>

<!-- 用户下拉浮层挂在 body 上，需要全局样式（不受 scoped 限制） -->
<style>
/* 用户下拉浮层挂在 body 上，需要全局样式（不受 scoped 限制）。结构按闲鱼：浅灰底 / 头像卡 / 白色三行入口 / 底部退出+保存登录 */
.user-dropdown {
  width: 300px; border-radius: 16px !important; padding: 14px 12px 10px;
  background: var(--c2c-bg-soft) !important; border: 1px solid var(--c2c-line-soft);
  box-shadow: 0 8px 28px rgba(31, 38, 51, 0.12) !important;
}
html.dark .user-dropdown { background: var(--c2c-bg-soft) !important; }
.user-dropdown .el-dropdown-menu { padding: 0; border: none; background: transparent; }
.ud-card { display: flex; align-items: center; gap: 12px; padding: 4px 4px 12px; cursor: pointer; border-radius: 12px; }
.ud-card-arrow { color: var(--c2c-text-muted); font-size: 14px; flex-shrink: 0; }
.ud-card-home {
  margin-left: auto; font-size: 12px; color: var(--c2c-text-muted);
  padding: 3px 8px; border-radius: 999px; background: var(--c2c-surface);
  transition: color 0.15s, background 0.15s;
}
.ud-card:hover .ud-card-home { color: var(--c2c-primary); background: var(--c2c-primary-soft); }
.ud-card:hover .ud-card-arrow { color: var(--c2c-primary); }
.ud-avatar { font-size: 22px; background: linear-gradient(135deg, var(--c2c-primary), var(--c2c-primary-light)); flex-shrink: 0; }
.ud-user { display: flex; flex-direction: column; gap: 4px; min-width: 0; }
.ud-user strong { font-size: 16px; color: var(--c2c-text); white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
.ud-user span { display: flex; align-items: center; gap: 8px; font-size: 12px; color: var(--c2c-text-muted); }
.ud-user i { width: 1px; height: 12px; background: var(--c2c-border); }
.ud-rows { display: flex; flex-direction: column; gap: 8px; }
.ud-row {
  display: flex; align-items: center; justify-content: space-between; gap: 8px;
  padding: 13px 16px; border-radius: 14px; background: var(--c2c-surface); cursor: pointer;
  color: var(--c2c-text); font-size: 15px; transition: background 0.15s;
}
.ud-row:hover { background: var(--c2c-primary-soft); }
.ud-row-label { font-weight: 400; }
.ud-row-val { display: flex; align-items: center; gap: 6px; color: var(--c2c-text-muted); font-size: 14px; }
.ud-row-val em { font-style: normal; font-size: 14px; font-weight: 400; min-width: 14px; text-align: right; }
.ud-row-val .el-icon { font-size: 13px; }
.ud-links { display: flex; flex-wrap: wrap; gap: 6px; padding: 10px 2px 8px; }.ud-links a {
  display: inline-flex; align-items: center; gap: 4px; padding: 5px 10px; border-radius: 999px;
  font-size: 12px; color: var(--c2c-text-secondary); background: var(--c2c-surface); cursor: pointer;
  transition: background 0.15s, color 0.15s;
}
.ud-links a .el-icon { font-size: 13px; }
.ud-links a:hover { background: var(--c2c-primary-soft); color: var(--c2c-primary); }
.ud-foot {
  display: flex; align-items: center; justify-content: space-between;
  padding: 10px 4px 4px;
}
.ud-logout {
  display: inline-flex; align-items: center; gap: 6px; padding: 6px 0; border: none; background: transparent; cursor: pointer;
  font-size: 14px; color: var(--c2c-text); transition: color 0.15s;
}
.ud-logout .el-icon { font-size: 15px; color: var(--c2c-text-secondary); }
.ud-logout:hover, .ud-logout:hover .el-icon { color: var(--c2c-primary); }
.ud-remember { display: flex; align-items: center; gap: 8px; font-size: 14px; color: var(--c2c-text); cursor: pointer; }
</style>
