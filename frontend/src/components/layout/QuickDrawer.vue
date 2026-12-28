<template>
  <!-- 二级列表页快捷抽屉：右侧滑出，点"展开"进入整页 -->
  <el-drawer v-model="quickDrawer.visible" direction="rtl" :size="meta.width || '480px'" :with-header="false" :lock-scroll="true"
    :modal-class="'quick-drawer-mask'" class="quick-drawer" append-to-body>
    <div class="qd-head">
      <div class="qd-title">
        <el-icon :size="18"><component :is="icon" /></el-icon>
        <span>{{ meta.title }}</span>
      </div>
      <div class="qd-actions">
        <button class="qd-expand" type="button" title="展开为整页" @click="expand">
          <el-icon :size="16"><FullScreen /></el-icon><span>展开</span>
        </button>
        <button class="qd-close" type="button" title="关闭" @click="quickDrawer.visible = false">
          <el-icon :size="16"><Close /></el-icon>
        </button>
      </div>
    </div>
    <div class="qd-body" data-scroll-isolate @mouseenter="cancelHoverClose" @mouseleave="scheduleHoverClose" @click="quickDrawer.sticky = true">
      <component v-if="quickDrawer.visible && comp" :is="comp" v-bind="quickDrawer.props" />
    </div>
  </el-drawer>
</template>

<script setup>
/**
 * 全局快捷抽屉（挂在 App.vue）
 * 由 useQuickDrawer 的状态驱动；页面组件原样复用，只隐藏其返回栏并压缩内边距。
 *
 * @author wzh
 */
import { computed, defineAsyncComponent, inject, provide, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { quickDrawer, QUICK_DRAWER_REGISTRY, closeQuickDrawer, scheduleHoverClose, cancelHoverClose } from '@/composables/useQuickDrawer'

const router = useRouter()
const route = useRoute()
// 嵌入的页面通过 inject 感知"在抽屉里"，自行隐藏返回栏（返回栏的 router.back() 会让整页退出）
provide('c2c-embedded', true)
// 页面路由一旦变化（展开、抽屉内点击卡片跳转、浏览器后退），立即关闭抽屉，避免"页面退出了抽屉还挂着"
watch(() => route.fullPath, () => { if (quickDrawer.visible) closeQuickDrawer() })
const meta = computed(() => QUICK_DRAWER_REGISTRY[quickDrawer.key] || { title: '', path: '/' })
const comp = computed(() => meta.value.component ? defineAsyncComponent(meta.value.component) : null)
const ICONS = {
  chat: 'ChatDotRound', favorite: 'Star', order: 'Tickets', announcement: 'Bell',
  intent: 'Pointer', browseHistory: 'Clock', report: 'Flag', appeal: 'RefreshLeft'
}
const icon = computed(() => ICONS[quickDrawer.key] || 'Menu')

// 可在个人主页内嵌展示的页面：「展开」不再跳老整页，而是进入个人主页并定位到对应面板
const PROFILE_VIEWS = ['chat', 'favorite', 'order', 'intent', 'browseHistory', 'report', 'appeal', 'wallet', 'profileEdit', 'address', 'coupon', 'review']
const expand = () => {
  const key = quickDrawer.key
  closeQuickDrawer()
  if (PROFILE_VIEWS.includes(key)) {
    const q = { view: key }
    if (quickDrawer.props?.tab) q.tab = quickDrawer.props.tab
    router.push({ path: '/profile', query: q })
    return
  }
  router.push(meta.value.path)
}
</script>

<style>
.quick-drawer.el-drawer { background: var(--c2c-bg); }
.quick-drawer .el-drawer__body { padding: 0; display: flex; flex-direction: column; }
/* 手机上抽屉宽度（480/720px）超出屏幕，改为整屏 */
@media (max-width: 600px) { .quick-drawer.el-drawer { width: 100% !important; } }
html.dark .quick-drawer.el-drawer { background: var(--c2c-bg); }
.quick-drawer-mask { background: rgba(0, 0, 0, 0.25); }
.qd-head {
  flex-shrink: 0; height: 52px; padding: 0 16px; background: var(--c2c-surface);
  border-bottom: 1px solid rgba(0, 0, 0, 0.06);
  display: flex; align-items: center; justify-content: space-between;
}
html.dark .qd-head { background: var(--c2c-surface); }
.qd-title { display: flex; align-items: center; gap: 8px; font-size: 15px; font-weight: 600; color: var(--c2c-text); }
.qd-title .el-icon { color: var(--c2c-primary); }
.qd-actions { display: flex; align-items: center; gap: 6px; }
.qd-expand, .qd-close {
  border: none; background: transparent; cursor: pointer; color: var(--c2c-text-secondary);
  display: flex; align-items: center; gap: 4px; font-size: 13px; padding: 6px 8px; border-radius: 8px;
}
.qd-expand:hover { background: var(--c2c-primary-soft); color: var(--c2c-primary); }
.qd-close:hover { background: rgba(0, 0, 0, 0.05); }
.qd-body { flex: 1; overflow: auto; overscroll-behavior: contain; }
/* 嵌入的页面：去掉返回栏和整页边距，网格收成两列 */
.qd-body .page-back-bar { display: none !important; }
.qd-body .page-container { max-width: none; margin: 0; padding: 12px 14px 20px; }
.qd-body .product-grid { grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 10px; }
.qd-body .search-page { padding: 0; }
/* 消息列表在抽屉里：去掉卡片阴影、紧凑行高 */
.qd-body .conv-card { border-radius: 12px; margin-bottom: 8px; box-shadow: none !important; }
.qd-body .assistant-entry { padding: 10px 12px; margin-bottom: 8px; }
/* 发布页在抽屉里：右侧预览改为上下堆叠 */
.qd-body .publish-layout { flex-direction: column; }
.qd-body .publish-right { width: 100%; position: static; }
</style>
