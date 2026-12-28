<template>
  <!-- 手机端底部导航（闲鱼式：首页 / 发布(中央凸起) / 消息 / 我的），仅 ≤768px 显示 -->
  <nav class="tab-bar" aria-label="底部导航">
    <router-link to="/" class="tab-item" :class="{ active: route.path === '/' }" aria-label="首页">
      <el-icon :size="22"><HomeFilled /></el-icon>
      <span>首页</span>
    </router-link>
    <router-link to="/publish" class="tab-item tab-publish" :class="{ active: route.path === '/publish' }" aria-label="发布">
      <span class="tab-publish-btn"><el-icon :size="22"><Plus /></el-icon></span>
      <span>发布</span>
    </router-link>
    <router-link to="/chat" class="tab-item" :class="{ active: route.path.startsWith('/chat') }" aria-label="消息">
      <el-badge :value="unread" :hidden="!unread" :max="99"><el-icon :size="22"><ChatDotRound /></el-icon></el-badge>
      <span>消息</span>
    </router-link>
    <router-link to="/profile" class="tab-item" :class="{ active: route.path === '/profile' }" aria-label="我的">
      <el-icon :size="22"><User /></el-icon>
      <span>我的</span>
    </router-link>
  </nav>
</template>

<script setup>
import { ref, watch, onMounted, onUnmounted } from 'vue'
import { useRoute } from 'vue-router'
import { useUserStore } from '@/stores/userStore'
import { getUnreadCount } from '@/api/im'

const route = useRoute()
const store = useUserStore()
const unread = ref(0)
const fetchUnread = async () => {
  if (!store.isLoggedIn()) { unread.value = 0; return }
  try { unread.value = (await getUnreadCount()).unreadTotal || 0 } catch (e) { /* */ }
}
// 与顶栏共用 c2c-im-read 事件：任一处标记已读，两处角标一起清零
const onImRead = () => fetchUnread()
onMounted(() => { fetchUnread(); window.addEventListener('c2c-im-read', onImRead) })
onUnmounted(() => window.removeEventListener('c2c-im-read', onImRead))
watch(() => route.fullPath, fetchUnread)
</script>

<style scoped>
.tab-bar {
  position: fixed; left: 0; right: 0; bottom: 0; z-index: 1000;
  height: 56px; background: var(--c2c-surface); border-top: 1px solid var(--c2c-line-soft);
  display: flex; justify-content: space-around; align-items: stretch;
  padding-bottom: env(safe-area-inset-bottom);
}
html.dark .tab-bar { background: var(--c2c-surface); }
.tab-item {
  flex: 1; display: flex; flex-direction: column; align-items: center; justify-content: center; gap: 2px;
  color: var(--c2c-text-muted); text-decoration: none; font-size: 11px; position: relative;
}
.tab-item.active { color: var(--c2c-primary); font-weight: 600; }
.tab-item.active::before { content: ''; position: absolute; top: 0; left: 50%; transform: translateX(-50%); width: 24px; height: 3px; border-radius: 0 0 3px 3px; background: var(--c2c-primary); }
.tab-publish-btn {
  position: absolute; top: -16px; left: 50%; transform: translateX(-50%);
  width: 48px; height: 48px; border-radius: 50%;
  background: linear-gradient(135deg, var(--c2c-primary), var(--c2c-primary-light));
  color: var(--c2c-on-primary); display: flex; align-items: center; justify-content: center;
  box-shadow: 0 6px 16px var(--c2c-primary-border);
}
.tab-publish span:last-child { margin-top: 22px; }
</style>
