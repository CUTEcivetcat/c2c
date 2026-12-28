<template>
  <button
    type="button"
    class="theme-toggle"
    :class="{ 'is-dark': isDark }"
    :aria-label="isDark ? '切换到亮色模式' : '切换到暗色模式'"
    :aria-pressed="isDark"
    :title="isDark ? '切换到亮色模式' : '切换到暗色模式'"
    @click="onToggle"
  >
    <span class="tt-track">
      <el-icon class="tt-icon is-sun"><Sunny /></el-icon>
      <el-icon class="tt-icon is-moon"><Moon /></el-icon>
      <span class="tt-thumb">
        <el-icon class="tt-thumb-icon">
          <Moon v-if="isDark" />
          <Sunny v-else />
        </el-icon>
      </span>
    </span>
  </button>
</template>

<script setup>
import { useTheme } from '@/composables/useTheme'

const { isDark, toggleTheme } = useTheme()

const onToggle = (event) => {
  // 阻止冒泡：移动端菜单行同样绑定了切换事件，避免点击开关触发两次
  event.stopPropagation()
  toggleTheme(event)
}
</script>

<style scoped>
.theme-toggle {
  flex-shrink: 0;
  padding: 0;
  border: 0;
  border-radius: 999px;
  background: transparent;
  line-height: 0;
  cursor: pointer;
  -webkit-tap-highlight-color: transparent;
}
.tt-track {
  position: relative;
  display: flex;
  align-items: center;
  justify-content: space-between;
  width: 62px;
  height: 32px;
  padding: 0 9px;
  border-radius: 999px;
  background: var(--c2c-bg-soft);
  border: 1px solid var(--c2c-border);
  box-shadow: inset 0 1px 2px rgba(0, 0, 0, 0.05);
  transition: background-color 0.35s ease, border-color 0.35s ease,
    box-shadow 0.35s ease, transform 0.18s ease;
}
.tt-icon {
  position: relative;
  z-index: 1;
  font-size: 13px;
  color: var(--c2c-text-muted);
  transition: opacity 0.25s ease, color 0.35s ease;
}
.theme-toggle:not(.is-dark) .tt-icon.is-sun,
.theme-toggle.is-dark .tt-icon.is-moon {
  opacity: 0;
}
.tt-thumb {
  position: absolute;
  left: 3px;
  top: 50%;
  z-index: 2;
  width: 24px;
  height: 24px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  background: var(--c2c-primary);
  color: var(--c2c-on-primary);
  transform: translateY(-50%) translateX(0);
  transition: transform 0.48s cubic-bezier(0.34, 1.45, 0.64, 1),
    background-color 0.35s ease, color 0.35s ease, box-shadow 0.3s ease;
  box-shadow: 0 2px 5px rgba(0, 0, 0, 0.18);
}
.theme-toggle.is-dark .tt-thumb {
  transform: translateY(-50%) translateX(30px);
}
.tt-thumb-icon {
  font-size: 13px;
}
.theme-toggle:hover .tt-track {
  border-color: var(--c2c-primary);
}
.theme-toggle:hover .tt-thumb {
  box-shadow: 0 3px 10px var(--c2c-primary-border);
}
.theme-toggle:active .tt-track {
  transform: scale(0.96);
}
.theme-toggle:focus-visible {
  outline: none;
}
.theme-toggle:focus-visible .tt-track {
  outline: 2px solid var(--c2c-primary);
  outline-offset: 2px;
}
</style>
