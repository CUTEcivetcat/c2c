<template>
  <!-- 全局右侧悬浮工具条（闲鱼式，仅桌面端）：悬浮或点击都可打开侧边抽屉 -->
  <aside class="side-toolbar">
    <a class="st-item st-sell" @click="openDrawer('publish')" title="发布闲置">
      <span class="st-sell-circle">卖</span><span class="st-text">卖闲置</span>
    </a>

    <a class="st-item" @click="openDrawer('chat')">
      <el-badge :value="unread" :hidden="!unread" :max="99"><el-icon :size="20"><ChatDotRound /></el-icon></el-badge>
      <span class="st-text">消息</span>
    </a>

    <!-- 搜索：点图标，输入框贴着该图标从右向左展开 -->
    <a class="st-item" ref="searchItemRef" @click="toggleSearch">
      <el-icon :size="20"><Search /></el-icon><span class="st-text">搜索</span>
    </a>

    <a class="st-item" @click="openDrawer('favorite')">
      <el-icon :size="20"><Star /></el-icon><span class="st-text">收藏</span>
    </a>
    <a class="st-item" @click="openDrawer('order')">
      <el-icon :size="20"><Tickets /></el-icon><span class="st-text">订单</span>
    </a>
    <a class="st-item" @click="openDrawer('announcement')">
      <el-icon :size="20"><Bell /></el-icon><span class="st-text">公告</span>
    </a>

    <div class="st-divider"></div>
    <a class="st-item" @click="openDrawer('suggestion')">
      <el-icon :size="20"><EditPen /></el-icon><span class="st-text">反馈</span>
    </a>
    <a class="st-item" @click="openService">
      <el-icon :size="20"><Service /></el-icon><span class="st-text">客服</span>
    </a>

    <!-- 更多：个人中心 / 地址 / 意向 / 退出登录 / 保存登录信息 -->
    <el-popover placement="left-end" trigger="click" popper-class="st-more-pop" :width="220">
      <template #reference>
        <a class="st-item"><el-icon :size="20"><More /></el-icon><span class="st-text">更多</span></a>
      </template>
      <div class="st-more">
        <a @click="go('/profile')"><el-icon><User /></el-icon>个人中心</a>
        <a @click="openDrawer('intent')"><el-icon><Pointer /></el-icon>我的意向</a>
        <a @click="go('/address')"><el-icon><Location /></el-icon>收货地址</a>
        <a v-if="store.userInfo?.role === 2" @click="go('/review')"><el-icon><Checked /></el-icon>审核工作台</a>
        <a v-if="store.userInfo?.role === 1" @click="goAdmin"><el-icon><Monitor /></el-icon>管理后台</a>
        <template v-if="store.isLoggedIn()">
          <div class="st-more-divider"></div>
          <label class="st-remember">保存登录信息<el-switch v-model="remember" size="small" @change="onRememberChange" /></label>
          <a class="st-logout" @click="logout"><el-icon><SwitchButton /></el-icon>退出登录</a>
        </template>
        <a v-else class="st-login" @click="store.openLoginDialog()"><el-icon><User /></el-icon>登录 / 注册</a>
      </div>
    </el-popover>

    <!-- 搜索输入框：Teleport 到 body（工具条自身有 transform，fixed 定位会被它"截住"），贴着"搜索"图标垂直居中 -->
    <Teleport to="body">
      <transition name="st-pop">
        <div v-if="searchOpen" class="st-search-pop" :style="searchPopStyle">
          <input ref="searchInputRef" v-model="searchKw" type="search" placeholder="搜索你想要的二手好物…"
            @keyup.enter="goSearch" @keydown.esc="searchOpen = false" />
          <button type="button" class="st-search-go" @click="goSearch">搜索</button>
        </div>
      </transition>
    </Teleport>
  </aside>
</template>

<script setup>
/**
 * 全局右侧工具条（挂在 App.vue，桌面端显示）
 * - 带抽屉的项：悬浮 250ms 打开（非常驻，移开即关），点击打开常驻
 * - 搜索：点击后从右向左展开输入框
 *
 * @author wzh
 */
import { ref, onMounted, onUnmounted, nextTick, watch } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { useUserStore } from '@/stores/userStore'
import { getUnreadCount } from '@/api/im'
import { openQuickDrawer } from '@/composables/useQuickDrawer'
import { isRememberLogin, setRememberLogin, migrateAuth } from '@/utils/auth'

const router = useRouter()
const route = useRoute()
const store = useUserStore()

const unread = ref(0)
const fetchUnread = async () => {
  if (!store.isLoggedIn()) { unread.value = 0; return }
  try { unread.value = (await getUnreadCount()).unreadTotal || 0 } catch (e) { /* */ }
}
const onImRead = () => fetchUnread()
onMounted(() => { fetchUnread(); window.addEventListener('c2c-im-read', onImRead) })
onUnmounted(() => window.removeEventListener('c2c-im-read', onImRead))
watch(() => route.fullPath, fetchUnread)

// ---------- 抽屉项：点击打开并常驻（不再支持悬浮展开） ----------
const openDrawer = (key, props) => openQuickDrawer(key, props || {}, { sticky: true })

// ---------- 搜索 ----------
const searchOpen = ref(false)
const searchKw = ref('')
const searchInputRef = ref(null)
const searchItemRef = ref(null)
// 输入框位置：右侧贴着工具条（工具条宽 62 + 右边距 12 + 间距 10），纵向对齐"搜索"图标中心
const searchPopStyle = ref({})
const toggleSearch = async () => {
  searchOpen.value = !searchOpen.value
  if (!searchOpen.value) return
  await nextTick()
  const el = searchItemRef.value
  const r = el?.getBoundingClientRect?.() || el?.$el?.getBoundingClientRect?.()
  if (r) searchPopStyle.value = { top: (r.top + r.height / 2) + 'px', right: '84px' }
  searchInputRef.value?.focus?.()
}
const goSearch = () => {
  const kw = searchKw.value.trim()
  if (!kw) { searchInputRef.value?.focus?.(); return }
  router.push({ name: 'Search', query: { keyword: kw } })
  searchOpen.value = false
  searchKw.value = ''
}

// ---------- 跳转 / 客服 ----------
const go = (path) => router.push(path)
const goAdmin = () => window.open('/admin/', '_blank', 'noopener')
const openService = () => window.dispatchEvent(new CustomEvent('c2c-open-widget'))

// ---------- 保存登录信息 / 退出 ----------
const remember = ref(isRememberLogin())
const onRememberChange = (v) => { setRememberLogin(v); migrateAuth() }
const logout = async () => { await store.logout(); router.push('/') }
</script>

<style scoped>
.side-toolbar {
  position: fixed; right: 12px; top: 50%; transform: translateY(-50%); z-index: 900;
  width: 62px; padding: 6px 0; background: var(--c2c-surface); border-radius: 14px;
  border: 1px solid var(--c2c-line-soft); box-shadow: 0 4px 18px rgba(31, 38, 51, 0.08);
  display: flex; flex-direction: column; align-items: center;
}
html.dark .side-toolbar { background: var(--c2c-surface); }
.st-item {
  width: 100%; padding: 9px 0; display: flex; flex-direction: column; align-items: center; gap: 3px;
  color: var(--c2c-text-secondary); text-decoration: none; cursor: pointer; font-size: 11px;
  transition: background 0.15s, color 0.15s;
}
.st-item:hover { background: var(--c2c-primary-soft); color: var(--c2c-primary); }
.st-text { line-height: 1; }
.st-sell-circle {
  width: 30px; height: 30px; border-radius: 50%; background: var(--c2c-primary); color: var(--c2c-on-primary);
  font-size: 14px; font-weight: 700; display: flex; align-items: center; justify-content: center;
}
.st-divider { width: 36px; height: 1px; background: var(--c2c-line-soft); margin: 4px 0; }

/* 搜索输入框样式见文件末尾的全局 style（Teleport 到 body 后需全局匹配） */

/* 平板（768~900px）仍保留工具条，手机端才隐藏（入口由顶部菜单承担） */
@media (max-width: 768px) { .side-toolbar { display: none; } }
</style>

<style>
/* 搜索输入框被 Teleport 到 body，样式必须全局（scoped 选择器在部分构建下匹配不到传送后的节点） */
.st-search-pop {
  position: fixed; z-index: 950; transform: translateY(-50%);
  width: 300px; height: 42px; padding: 4px 4px 4px 14px; background: var(--c2c-surface);
  border: 1px solid var(--c2c-line-soft); border-radius: 21px; box-shadow: 0 6px 20px rgba(31, 38, 51, 0.12);
  display: flex; align-items: center; gap: 8px;
}
html.dark .st-search-pop { background: var(--c2c-surface); }
.st-search-pop input { flex: 1; min-width: 0; border: none; outline: none; background: transparent; font-size: 14px; color: var(--c2c-text); }
.st-search-pop input::-webkit-search-cancel-button { display: none; }
.st-search-go { flex-shrink: 0; height: 30px; padding: 0 16px; border: none; border-radius: 15px; background: var(--c2c-primary); color: var(--c2c-on-primary); font-size: 13px; font-weight: 600; cursor: pointer; }
.st-pop-enter-active, .st-pop-leave-active { transition: opacity 0.18s, transform 0.18s; }
.st-pop-enter-from, .st-pop-leave-to { opacity: 0; transform: translateY(-50%) translateX(12px); }
.st-pop-enter-to, .st-pop-leave-from { opacity: 1; transform: translateY(-50%) translateX(0); }

/* "更多"浮层挂在 body 上 */
.st-more-pop.el-popover { padding: 8px; border-radius: 14px; }
.st-more { display: flex; flex-direction: column; gap: 2px; }
.st-more a, .st-more label {
  display: flex; align-items: center; gap: 8px; padding: 9px 10px; border-radius: 10px;
  font-size: 13px; color: var(--c2c-text); cursor: pointer; line-height: 1.2;
}
.st-more a:hover { background: var(--c2c-primary-soft); color: var(--c2c-primary); }
.st-more .el-icon { color: var(--c2c-text-muted); }
.st-more-divider { height: 1px; background: var(--c2c-line-soft); margin: 6px 4px; }
.st-remember { justify-content: space-between !important; }
.st-logout { color: var(--c2c-text-secondary) !important; }
.st-login { color: var(--c2c-primary) !important; font-weight: 600; }
</style>
