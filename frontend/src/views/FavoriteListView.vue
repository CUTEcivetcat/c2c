<template>
  <div class="page-container">
    <page-back-bar title="我的收藏" />

    <!-- 页内筛选：只搜收藏夹内部，不跳转全局搜索 -->
    <div class="fav-bar">
      <div class="fav-search">
        <el-icon><Search /></el-icon>
        <input v-model="kw" type="search" placeholder="在我的收藏里找找…" aria-label="在收藏中筛选" />
        <button v-if="kw" class="fav-clear" type="button" aria-label="清空" @click="kw = ''"><el-icon><Close /></el-icon></button>
      </div>
      <span class="fav-count">共 <strong>{{ items.length }}</strong> 件<span v-if="kw">，匹配 {{ shown.length }} 件</span></span>
    </div>

    <div class="product-grid">
      <product-card v-for="p in shown" :key="p.id" :product="p" @unfav="remove" />
      <el-empty v-if="!loading && !items.length" description="还没有收藏，去逛逛吧" style="grid-column:1/-1">
        <el-button type="primary" round @click="$router.push('/')">去逛逛</el-button>
      </el-empty>
      <el-empty v-else-if="!loading && !shown.length" description="收藏里没有匹配的商品" style="grid-column:1/-1" />
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { getFavorites, removeFavorite } from '@/api/favorite'
import { getProductDetail } from '@/api/product'

const items = ref([])
const loading = ref(true)
const kw = ref('')

// 收藏夹内部筛选：按标题 / 卖家 / 地区做本地匹配
const shown = computed(() => {
  const k = kw.value.trim().toLowerCase()
  if (!k) return items.value
  return items.value.filter(it => {
    const p = it.product || {}
    return [p.title, p.sellerName, p.location, p.description].some(v => String(v || '').toLowerCase().includes(k))
  })
})

onMounted(async () => {
  try {
    const res = await getFavorites({ page: 1, size: 50 })
    const recs = res.records || []
    const details = await Promise.all(recs.map(f => getProductDetail(f.productId).catch(() => null)))
    // 收藏页的卡片默认已收藏，_fav 交给 ProductCard 内部维护
    items.value = recs.map((f, i) => (details[i] ? { ...details[i], _fav: true } : null)).filter(Boolean)
  } finally {
    loading.value = false
  }
})

// 卡片上点 ★ 取消收藏后，从列表里移除
const remove = async (pid) => {
  try { await removeFavorite(pid) } catch (e) { /* 已取消则忽略 */ }
  items.value = items.value.filter(it => it.id !== pid)
}
</script>

<style scoped>
.fav-bar { display: flex; align-items: center; gap: 14px; margin: 8px 0 14px; flex-wrap: wrap; }
.fav-search {
  flex: 1; min-width: 240px; max-width: 420px; height: 40px; padding: 0 12px;
  display: flex; align-items: center; gap: 8px; background: var(--c2c-surface);
  border: 1px solid var(--c2c-line-soft); border-radius: 20px; color: var(--c2c-text-muted);
}
html.dark .fav-search { background: var(--c2c-surface); }
.fav-search input { flex: 1; min-width: 0; border: none; outline: none; background: transparent; font-size: 14px; color: var(--c2c-text); }
.fav-search input::-webkit-search-cancel-button { display: none; }
.fav-clear { border: none; background: var(--c2c-border); cursor: pointer; width: 18px; height: 18px; border-radius: 50%; display: flex; align-items: center; justify-content: center; font-size: 10px; }
.fav-count { font-size: 13px; color: var(--c2c-text-muted); }
.fav-count strong { color: var(--c2c-primary); }
</style>
