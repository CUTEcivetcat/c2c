<template>
  <div class="skeleton-grid" :class="{ 'skeleton-list': list }">
    <div v-for="i in count" :key="i" class="sk-card">
      <div class="sk-img sk-animate"></div>
      <div class="sk-body">
        <div class="sk-line sk-animate" style="width: 80%"></div>
        <div class="sk-line sk-animate" style="width: 50%"></div>
        <div class="sk-line sk-animate" style="width: 30%"></div>
      </div>
    </div>
  </div>
</template>

<script setup>
defineProps({
  count: { type: Number, default: 8 },
  list: { type: Boolean, default: false }
})
</script>

<style scoped>
/* 与 .product-grid 同密度：auto-fill 210px、间距 12px，方图占位 */
.skeleton-grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(210px, 1fr)); gap: 12px; }
.skeleton-list { grid-template-columns: 1fr; }
.sk-card { background: var(--c2c-surface); border-radius: 12px; overflow: hidden; }
.sk-img { aspect-ratio: 1 / 1; background: var(--c2c-bg-soft); }
.sk-body { padding: 10px 12px 12px; display: flex; flex-direction: column; gap: 8px; }
.sk-line { height: 13px; border-radius: 6px; background: var(--c2c-bg-soft); }
.sk-animate {
  position: relative; overflow: hidden;
  background: linear-gradient(90deg, #ececee 25%, #dcdcdf 37%, #ececee 63%);
  background-size: 400% 100%;
  animation: shimmer 1.4s ease infinite;
}
@keyframes shimmer {
  0% { background-position: 100% 50%; }
  100% { background-position: 0 50%; }
}
html.dark .sk-animate {
  background: linear-gradient(90deg, #29292d 25%, #1e1e22 37%, #29292d 63%);
}
@media (max-width: 768px) { .skeleton-grid { grid-template-columns: repeat(2, 1fr); gap: 10px; } }
</style>