<template>
  <div class="page-container search-page">
    <!-- 搜索框（闲鱼式：大输入框 + 橙色搜索按钮 + 联想下拉） -->
    <div class="search-box">
      <div class="search-input-wrap">
        <el-icon class="search-icon"><Search /></el-icon>
        <input v-model="filters.keyword" type="search" placeholder="搜索你想要的二手好物…" class="search-input"
          aria-label="搜索商品" @keyup.enter="doSearch" @input="onInput" />
        <button v-if="filters.keyword" class="search-clear" @click="clearKeyword" type="button" aria-label="清空"><el-icon><Close /></el-icon></button>
        <button class="search-btn" type="button" @click="doSearch">搜索</button>
      </div>
      <div v-if="suggestions.length" class="suggest-list">
        <div v-for="s in suggestions" :key="s" class="suggest-item" @click="pickSuggestion(s)">
          <el-icon><Search /></el-icon><span>{{ s }}</span>
        </div>
      </div>
    </div>

    <!-- 搜索历史 + 热门词（无关键词时显示） -->
    <div v-if="!filters.keyword" class="tag-area">
      <div class="tag-row" v-if="history.length">
        <span class="tag-label">搜索历史</span>
        <span v-for="h in history" :key="h" class="hist-tag" @click="quickSearch(h)">{{ h }}</span>
        <el-button size="small" text type="danger" @click="clearHistory">清空</el-button>
      </div>
      <div class="tag-row">
        <span class="tag-label">热门搜索</span>
        <span v-for="(h, i) in hotWords" :key="h" :class="['hist-tag', { hot: i < 3 }]" @click="quickSearch(h)">{{ h }}</span>
      </div>
    </div>

    <!-- 筛选栏：分类 / 成色 横向胶囊，排序走标签栏 -->
    <div class="filter-bar">
      <div class="filter-group">
        <span class="filter-label">分类</span>
        <button :class="['filter-chip', { active: filters.categoryId === null }]" @click="setCategory(null)">全部</button>
        <button v-for="c in cats" :key="c.id" :class="['filter-chip', { active: filters.categoryId === c.id }]" @click="setCategory(c.id)">{{ c.name }}</button>
      </div>
      <div class="filter-group">
        <span class="filter-label">成色</span>
        <button :class="['filter-chip', { active: !filters.condition }]" @click="setCondition(null)">不限</button>
        <button v-for="c in conditions" :key="c.value" :class="['filter-chip', { active: filters.condition === c.value }]" @click="setCondition(c.value)">{{ c.label }}</button>
      </div>
    </div>

    <!-- 排序标签栏 + 结果计数 -->
    <div class="feed-bar">
      <div class="feed-tabs" role="tablist">
        <button v-for="t in sortTabs" :key="t.value" role="tab" :aria-selected="filters.sort === t.value"
          :class="['feed-tab', { active: filters.sort === t.value }]" @click="setSort(t.value)">{{ t.label }}</button>
      </div>
      <span class="feed-count" v-if="filters.keyword">"{{ filters.keyword }}" 共 <strong>{{ total }}</strong> 件</span>
    </div>

    <skeleton-card v-if="loading" :count="8" />
    <div v-else-if="products.length" class="product-grid">
      <product-card
        v-for="(p, index) in products"
        :key="p.id"
        :product="p"
        reveal
        :reveal-delay="(index % 6) * 35"
      />
    </div>
    <el-empty v-if="!loading && !products.length" description="没有找到相关商品，换个关键词试试～" />
    <div class="pagination-wrap" v-if="total > PAGE_SIZE">
      <el-pagination background layout="prev,pager,next" :total="total" :page-size="PAGE_SIZE" v-model:current-page="page" @change="search" />
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted, onUnmounted, onActivated, onDeactivated, onBeforeUnmount, nextTick } from 'vue'
import { useRoute } from 'vue-router'
import { getCategories, searchProducts } from '@/api/product'

const route = useRoute()
defineOptions({ name: 'ProductSearchView' })
const cats = ref([])
const products = ref([])
const page = ref(1)
const total = ref(0)
const loading = ref(false)
const filters = ref({ keyword: route.query.keyword || '', categoryId: null, condition: null, sort: 'created_at' })
const conditions = [{ value: 1, label: '全新' }, { value: 2, label: '几乎全新' }, { value: 3, label: '轻微使用' }]
const sortTabs = [
  { value: 'created_at', label: '最新发布' },
  { value: 'hot', label: '人气' },
  { value: 'price_asc', label: '价格从低到高' },
  { value: 'price_desc', label: '价格从高到低' }
]

// 搜索历史（localStorage）
const HISTORY_KEY = 'c2c_search_history'
const history = ref([])
const hotWords = ['教材', '手机', '电脑', '自行车', '耳机', '图书']
// 与固定响应式列数配套：24 可被 6 / 4 / 3 / 2 整除，非末页不会留下残缺行
const PAGE_SIZE = 24

const suggestions = ref([])
let suggestTimer = null

const loadHistory = () => {
  try { history.value = JSON.parse(localStorage.getItem(HISTORY_KEY) || '[]') } catch (e) { history.value = [] }
}
const saveHistory = (kw) => {
  if (!kw) return
  let list = history.value.filter(k => k !== kw)
  list.unshift(kw)
  if (list.length > 10) list = list.slice(0, 10)
  history.value = list
  localStorage.setItem(HISTORY_KEY, JSON.stringify(list))
}
const clearHistory = () => { history.value = []; localStorage.removeItem(HISTORY_KEY) }

const search = async () => {
  loading.value = true
  try {
    const res = await searchProducts({ ...filters.value, page: page.value, size: PAGE_SIZE })
    products.value = res.records || []
    total.value = res.total || 0
  } catch (e) { products.value = [] } finally { loading.value = false }
}

const doSearch = () => {
  saveHistory(filters.value.keyword.trim())
  suggestions.value = []
  page.value = 1
  search()
}
const quickSearch = (kw) => { filters.value.keyword = kw; doSearch() }
const clearKeyword = () => { filters.value.keyword = ''; suggestions.value = []; products.value = []; total.value = 0 }
// 任一筛选条件变化都回到第 1 页重新查询
const setCategory = (id) => { filters.value.categoryId = id; page.value = 1; search() }
const setCondition = (v) => { filters.value.condition = v; page.value = 1; search() }
const setSort = (v) => { filters.value.sort = v; page.value = 1; search() }

// 联想：防抖 300ms 调搜索接口取前 5 个标题
const onInput = () => {
  clearTimeout(suggestTimer)
  const kw = filters.value.keyword.trim()
  if (!kw) { suggestions.value = []; return }
  suggestTimer = setTimeout(async () => {
    try {
      const res = await searchProducts({ keyword: kw, page: 1, size: 5 })
      suggestions.value = (res.records || []).map(p => p.title).slice(0, 5)
    } catch (e) { suggestions.value = [] }
  }, 300)
}
const pickSuggestion = (s) => { filters.value.keyword = s; doSearch() }

// 从商品详情返回时恢复离开前的滚动位置（页面由 keep-alive 缓存，分页与筛选不丢失）
let savedScrollY = 0
let restoreFrame = 0
onDeactivated(() => { savedScrollY = window.scrollY })
onActivated(() => {
  if (restoreFrame) cancelAnimationFrame(restoreFrame)
  nextTick(() => {
    restoreFrame = requestAnimationFrame(() => {
      window.scrollTo(0, savedScrollY)
      restoreFrame = 0
    })
  })
})
onBeforeUnmount(() => { if (restoreFrame) cancelAnimationFrame(restoreFrame) })

onMounted(async () => {
  loadHistory()
  try { cats.value = await getCategories() || [] } catch (e) { cats.value = [] }
  if (filters.value.keyword) saveHistory(filters.value.keyword)
  search()
})
onUnmounted(() => clearTimeout(suggestTimer))
</script>

<style scoped>
/* 搜索框 */
.search-box { position: relative; max-width: 720px; margin: 0 auto 16px; }
.search-input-wrap {
  display: flex; align-items: center; gap: 8px; height: 46px;
  background: var(--c2c-surface); border: 2px solid var(--c2c-primary); border-radius: 23px;
  padding: 0 5px 0 16px; transition: box-shadow 0.2s;
}
html.dark .search-input-wrap { background: var(--c2c-surface); }
.search-input-wrap:focus-within { box-shadow: 0 0 0 4px var(--c2c-primary-soft); }
.search-icon { color: var(--c2c-text-muted); }
.search-input { flex: 1; min-width: 0; border: none; outline: none; background: transparent; font-size: 15px; color: var(--c2c-text); }
.search-input::-webkit-search-cancel-button { display: none; }
.search-clear { border: none; background: var(--c2c-border); cursor: pointer; width: 20px; height: 20px; border-radius: 50%; display: flex; align-items: center; justify-content: center; font-size: 10px; flex-shrink: 0; }
.search-btn { flex-shrink: 0; height: 36px; padding: 0 26px; border: none; border-radius: 18px; background: var(--c2c-primary); color: var(--c2c-on-primary); font-size: 15px; font-weight: 600; cursor: pointer; }
.search-btn:hover { background: var(--c2c-primary-dark); }
.suggest-list {
  position: absolute; top: calc(100% + 6px); left: 0; right: 0; z-index: 100;
  background: var(--c2c-surface); border-radius: 12px; box-shadow: 0 8px 24px rgba(0,0,0,0.10); overflow: hidden;
  border: 1px solid var(--c2c-line-soft);
}
.suggest-item { display: flex; align-items: center; gap: 8px; padding: 10px 16px; cursor: pointer; font-size: 14px; color: var(--c2c-text); }
.suggest-item:hover { background: var(--c2c-primary-soft); color: var(--c2c-primary); }

/* 历史 / 热门 */
.tag-area { max-width: 720px; margin: 0 auto 16px; display: flex; flex-direction: column; gap: 8px; }
.tag-row { display: flex; align-items: center; gap: 8px; flex-wrap: wrap; }
.tag-label { font-size: 13px; color: var(--c2c-text-muted); flex-shrink: 0; }
.hist-tag {
  font-size: 13px; color: var(--c2c-text-secondary); background: var(--c2c-surface); padding: 4px 12px; border-radius: 14px; cursor: pointer;
  transition: all 0.2s;
}
.hist-tag:hover { color: var(--c2c-primary); background: var(--c2c-primary-soft); }
.hist-tag.hot { color: var(--c2c-primary); background: var(--c2c-primary-soft); font-weight: 600; }

/* 筛选栏 */
.filter-bar { background: var(--c2c-surface); border-radius: 12px; padding: 12px 16px; margin-bottom: 12px; display: flex; flex-direction: column; gap: 8px; }
html.dark .filter-bar { background: var(--c2c-surface); }
.filter-group { display: flex; align-items: center; gap: 6px; flex-wrap: wrap; }
.filter-label { font-size: 13px; color: var(--c2c-text-muted); flex-shrink: 0; min-width: 36px; }
.filter-chip {
  padding: 4px 12px; border-radius: 14px; border: 1px solid transparent; background: var(--c2c-bg-soft);
  font-size: 13px; color: var(--c2c-text-secondary); cursor: pointer; transition: all 0.2s; white-space: nowrap;
}
.filter-chip:hover { color: var(--c2c-primary); }
.filter-chip.active { background: var(--c2c-primary-soft); border-color: var(--c2c-primary); color: var(--c2c-primary); font-weight: 600; }

/* 排序标签栏 */
.feed-bar { display: flex; align-items: center; justify-content: space-between; margin-bottom: 12px; border-bottom: 1px solid var(--c2c-line-soft); }
.feed-tabs { display: flex; gap: 4px; overflow-x: auto; scrollbar-width: none; }
.feed-tabs::-webkit-scrollbar { display: none; }
.feed-tab {
  position: relative; padding: 10px 14px 12px; border: none; background: transparent;
  font-size: 14px; font-weight: 500; color: var(--c2c-text-secondary); cursor: pointer; white-space: nowrap;
}
.feed-tab:hover { color: var(--c2c-text); }
.feed-tab.active { color: var(--c2c-primary); font-weight: 700; }
.feed-tab.active::after { content: ''; position: absolute; left: 14px; right: 14px; bottom: -1px; height: 3px; background: var(--c2c-primary); border-radius: 2px; }
.feed-count { font-size: 12px; color: var(--c2c-text-muted); flex-shrink: 0; padding-left: 12px; max-width: 40%; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.feed-count strong { color: var(--c2c-text); }

.pagination-wrap { display: flex; justify-content: center; margin-top: 24px; }
@media (max-width: 768px) {
  .search-input-wrap { height: 40px; border-radius: 20px; }
  .search-btn { height: 30px; padding: 0 18px; font-size: 14px; }
  .feed-tab { padding: 9px 10px 11px; font-size: 13px; }
}
</style>
