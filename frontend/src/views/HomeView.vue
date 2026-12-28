<template>
  <div class="page-container home-page">
    <div class="home-layout">
    <!-- 左侧分类栏（闲鱼式：桌面端竖排在左；手机端横向滚动置顶） -->
    <aside class="home-side">
      <button :class="['cat-side-item', { active: selectedCat === null }]" @click="selectCat(null)">
        <span class="cat-side-name">全部</span>
        <span class="cat-side-label">全部</span>
      </button>
      <button
        v-for="cat in categories"
        :key="cat.id"
        :class="['cat-side-item', { active: selectedCat === cat.id }]"
        @click="selectCat(selectedCat === cat.id ? null : cat.id)"
      >
        <span class="cat-side-name">{{ cat.name }}</span>
        <span class="cat-side-label">{{ cat.name }}</span>
      </button>
    </aside>

    <div class="home-main">

    <!-- 品牌横幅 + 公告轮播（仅全部商品时显示） -->
    <div class="hero-banner" v-if="!selectedCat && products.length > 0">
      <div class="hero-content">
        <h1>发现好物，分享闲置</h1>
        <p>每个人都可以在这里买卖二手，让闲置流转起来</p>
        <router-link to="/publish" class="hero-btn" v-if="store.isLoggedIn()">
          <el-icon><Plus /></el-icon> 发布你的第一件商品
        </router-link>
      </div>
      <div class="hero-announce" v-if="scrollList.length">
        <div class="ha-head">
          <span class="ha-title-label">📢 平台公告</span>
          <router-link to="/announcement" class="ha-more">查看全部 ›</router-link>
        </div>
        <el-carousel height="100px" direction="vertical" :interval="3000" indicator-position="none" loop>
          <el-carousel-item v-for="a in scrollList" :key="a.id" @click="$router.push('/announcement')">
            <div class="ha-slide">
              <span class="ha-label">{{ annType(a) }}</span>
              <div class="ha-text-wrap">
                <div class="ha-title">{{ a.title }}</div>
                <div class="ha-desc" v-if="a.content">{{ a.content.slice(0, 48) }}{{ a.content.length > 48 ? '…' : '' }}</div>
              </div>
            </div>
          </el-carousel-item>
        </el-carousel>
      </div>
    </div>

    <!-- 优惠券活动栏（游客可见可领券；领取需登录，弹窗完成） -->
    <div class="coupon-banner" v-if="bannerCoupons.length">
      <div class="banner-head">
        <el-icon><Ticket /></el-icon>
        <span class="coupon-title">优惠活动</span>
      </div>
      <div class="banner-tags">
        <div v-for="c in bannerCoupons" :key="c.key" class="banner-tag" :class="{ owned: c.owned }">
          <div class="tag-main">
            <strong>{{ couponFaceText(c) }}</strong>
            <span class="tag-threshold">{{ couponThresholdText(c) }}</span>
            <span class="tag-cat">{{ couponCategoryText(c) }}</span>
          </div>
          <button v-if="!c.owned" class="tag-claim" :disabled="claiming === c.couponId" @click="claimOne(c)">
            {{ claiming === c.couponId ? '领取中' : '领取' }}
          </button>
          <em v-else class="tag-state">已持有</em>
        </div>
      </div>
      <router-link v-if="store.isLoggedIn()" to="/coupon/my" class="banner-more">我的券 ›</router-link>
    </div>

    <!-- 信息流标签栏（闲鱼式：左侧文字标签 + 橙色下划线，右侧计数） -->
    <div class="feed-bar" v-if="products.length > 0">
      <div class="feed-tabs" role="tablist">
        <button v-for="t in feedTabs" :key="t.key" role="tab" :aria-selected="sort === t.key"
          :class="['feed-tab', { active: sort === t.key }]" @click="sort = t.key; page = 1; loadProducts()">
          {{ t.label }}
        </button>
      </div>
      <span class="feed-count">共 <strong>{{ total }}</strong> 件</span>
    </div>

    <!-- 商品瀑布（高密度白卡） -->
    <div class="product-grid" v-if="products.length > 0">
      <product-card
        v-for="(p, index) in products"
        :key="p.id"
        :product="p"
        :condition-map="conditionMap"
        reveal
        :reveal-delay="(index % 6) * 35"
      />
    </div>

    <!-- 空状态 -->
    <div class="empty-state fade-in" v-if="!loading && products.length === 0">
      <el-icon :size="64" color="var(--c2c-border)"><FolderOpened /></el-icon>
      <h3>{{ selectedCat ? '该分类暂无商品' : '暂无商品' }}</h3>
      <p>快来发布第一件商品吧</p>
      <router-link to="/publish" v-if="store.isLoggedIn()">
        <el-button type="primary" size="large" round>发布商品</el-button>
      </router-link>
    </div>

    <!-- 加载骨架 -->
    <skeleton-card v-if="loading" :count="8" />

    <!-- 分页 -->
    <div class="pagination-wrap" v-if="total > PAGE_SIZE">
      <el-pagination
        background layout="prev, pager, next" :total="total"
        :page-size="PAGE_SIZE" v-model:current-page="page" @change="loadProducts"
      />
    </div>
    </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onActivated, onDeactivated, onBeforeUnmount, nextTick } from 'vue'
import { useUserStore } from '@/stores/userStore'
import { useCouponStore } from '@/stores/couponStore'
import { getCategories, searchProducts } from '@/api/product'
import { getAnnouncementLatest } from '@/api/announcement'
import { claimCoupon } from '@/api/coupon'
import { COUPON_TYPE_BALANCE, couponFaceText, couponThresholdText, couponCategoryText, balanceArrivedNotify } from '@/utils/coupon'
import { ElMessage } from 'element-plus'

const store = useUserStore()
const couponStore = useCouponStore()
defineOptions({ name: 'HomeView' })
const categories = ref([])
const selectedCat = ref(null)
const products = ref([])
const page = ref(1)
const total = ref(0)
const sort = ref('created_at')
const loading = ref(false)
const announcements = ref([])
// 首页券活动栏：已持有未用券 + 可领券（登录后拉取，无券不展示）
const ownedCoupons = ref([])
const claimableCoupons = ref([])
const claiming = ref(null)
const bannerCoupons = computed(() => [...ownedCoupons.value, ...claimableCoupons.value].slice(0, 4))
const conditionMap = { 1: '全新', 2: '几乎全新', 3: '轻微使用', 4: '明显使用' }
// 与固定响应式列数配套：24 可被 6 / 4 / 3 / 2 整除，非末页不会留下残缺行
const PAGE_SIZE = 24
// 信息流标签：与后端 sort 参数一一对应
const feedTabs = [
  { key: 'created_at', label: '最新发布' },
  { key: 'hot', label: '人气' },
  { key: 'price_asc', label: '价格从低到高' },
  { key: 'price_desc', label: '价格从高到低' }
]

const annType = (a) => ({ 1: '公告', 2: '平台公约', 3: '通知' }[a?.type] || '公告')
// 参与滚动的公告（scroll=1 或未设置），默认滚动显示
const scrollList = computed(() => (announcements.value || []).filter(a => a.scroll !== 0))

const loadProducts = async () => {
  loading.value = true
  try {
    const res = await searchProducts({
      categoryId: selectedCat.value,
      page: page.value,
      size: PAGE_SIZE,
      sort: sort.value
    })
    products.value = res.records || []
    total.value = res.total || 0
  } catch (e) { products.value = [] }
  loading.value = false
}

const selectCat = (id) => {
  selectedCat.value = id
  page.value = 1
  loadProducts()
}

// 券活动栏：我的未用券优先，其次可领未领券；首页不按分类过滤；游客也可看可领券；失败内部消化
const loadCouponBanner = async () => {
  try {
    const mineP = store.isLoggedIn() ? couponStore.fetchMine().catch(() => []) : Promise.resolve([])
    const [mine, avail] = await Promise.all([
      mineP,
      couponStore.fetchAvailable().catch(() => [])
    ])
    ownedCoupons.value = (mine || []).map(c => ({ ...c, key: 'own-' + c.userCouponId, owned: true }))
    claimableCoupons.value = (avail || [])
      .filter(c => !c.claimed && c.remaining > 0)
      .map(c => ({ ...c, key: 'avail-' + c.couponId, owned: false }))
  } catch (e) { /* 拦截器已提示 */ }
}

// 活动栏直接领取：未登录先弹登录窗，登录成功后刷新券栏；成功后移入已持有列表
const claimOne = async (c) => {
  if (!store.isLoggedIn()) {
    store.openLoginDialog(() => loadCouponBanner())
    return
  }
  claiming.value = c.couponId
  try {
    await claimCoupon(c.couponId)
    if (Number(c.type) === COUPON_TYPE_BALANCE) balanceArrivedNotify(c)
    else ElMessage.success('领取成功，可在「我的优惠券」查看')
    couponStore.invalidate()
    claimableCoupons.value = claimableCoupons.value.filter(x => x.couponId !== c.couponId)
    ownedCoupons.value.unshift({ ...c, key: 'own-' + c.couponId, owned: true })
  } catch (e) { /* 拦截器已提示 */ } finally {
    claiming.value = null
  }
}

// 从商品详情返回时恢复离开前的滚动位置（页面由 keep-alive 缓存，分页与数据不丢失）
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

onMounted(() => {
  // 首页各模块并行加载、互不阻塞：任一接口慢/失败不影响其他区域渲染
  getCategories().then(r => { categories.value = r || []; couponStore.hydrateCategoryTree(r) }).catch(() => { categories.value = [] })
  loadProducts()
  getAnnouncementLatest(6).then(r => { announcements.value = r || [] }).catch(() => {})
  loadCouponBanner()
})

</script>

<style scoped>
/* 左侧分类栏：浅底、贴左缘、垂直居中，直接显示分类名；悬浮时右侧弹出完整名称 */
.home-layout { display: block; }
.home-side {
  position: fixed; left: 0; top: 50%; transform: translateY(-50%); z-index: 800;
  width: 72px; background: var(--c2c-surface); border: 1px solid var(--c2c-line-soft); border-left: none;
  border-radius: 0 14px 14px 0; padding: 8px 0; display: flex; flex-direction: column; gap: 2px;
  box-shadow: 2px 2px 12px rgba(31, 38, 51, 0.06); overflow: visible;
}
html.dark .home-side { background: var(--c2c-surface); }
/* 内容区铺满视口：左侧贴着分类栏、右侧避开悬浮工具条，避免两侧出现大片空白 */
.home-page { max-width: none; padding-left: 96px; padding-right: 104px; }
.cat-side-item {
  position: relative; width: 100%; display: flex; align-items: center; justify-content: center;
  padding: 10px 4px; border: none; border-radius: 0; background: transparent;
  cursor: pointer; transition: background 0.15s; color: var(--c2c-text-secondary);
}
.cat-side-item:hover { background: var(--c2c-bg-soft); color: var(--c2c-text); }
.cat-side-item.active { background: var(--c2c-primary-soft); color: var(--c2c-primary); font-weight: 600; }
.cat-side-item.active::before { content: ''; position: absolute; left: 0; top: 12px; bottom: 12px; width: 3px; border-radius: 0 3px 3px 0; background: var(--c2c-primary); }
.cat-side-name { font-size: 13px; line-height: 1.35; text-align: center; word-break: break-all; max-width: 2em; }
/* 悬浮时在右侧弹出完整名称（带小箭头） */
.cat-side-label {
  position: absolute; left: calc(100% + 10px); top: 50%; transform: translateY(-50%) translateX(-4px);
  padding: 7px 12px; border-radius: 6px; background: rgba(31, 38, 51, 0.92); color: #fff;
  font-size: 13px; font-weight: 400; white-space: nowrap; pointer-events: none; opacity: 0;
  transition: opacity 0.15s, transform 0.15s; z-index: 5; box-shadow: 0 4px 14px rgba(0, 0, 0, 0.18);
}
.cat-side-label::before { content: ''; position: absolute; left: -5px; top: 50%; transform: translateY(-50%); border: 5px solid transparent; border-right-color: rgba(31, 38, 51, 0.92); border-left: none; }
.cat-side-item:hover .cat-side-label { opacity: 1; transform: translateY(-50%) translateX(0); }
.cat-side-item.active .cat-side-label { background: var(--c2c-primary); }
.cat-side-item.active .cat-side-label::before { border-right-color: var(--c2c-primary); }
.home-main { min-width: 0; }

/* 品牌横幅 + 公告轮播（平铺白卡） */
.hero-banner {
  display: flex; align-items: center; gap: 28px;
  background: linear-gradient(135deg, var(--c2c-primary-softer) 0%, var(--c2c-surface) 70%);
  border-radius: 14px; padding: 28px 32px; margin-bottom: 12px;
  border: 1px solid var(--c2c-line-soft);
}
.hero-content { flex: 1; min-width: 0; }
.hero-content h1 { font-size: 26px; font-weight: 800; color: var(--c2c-text); margin-bottom: 6px; }
.hero-content p { font-size: 14px; color: var(--c2c-text-secondary); margin-bottom: 16px; }
.hero-btn {
  display: inline-flex; align-items: center; gap: 6px;
  background: var(--c2c-primary); color: var(--c2c-on-primary); padding: 10px 24px;
  border-radius: 22px; font-size: 14px; font-weight: 600;
  text-decoration: none; transition: background 0.15s;
}
.hero-btn:hover { background: var(--c2c-primary-dark); color: var(--c2c-on-primary); }

/* hero 右侧公告轮播 */
.hero-announce {
  flex: 1.6; min-width: 0; background: var(--c2c-bg);
  border-radius: 12px; padding: 12px 18px;
}
.ha-head { display: flex; align-items: center; justify-content: space-between; margin-bottom: 4px; }
.ha-title-label { font-size: 13px; font-weight: 700; color: var(--c2c-text); }
.ha-more { font-size: 12px; color: var(--c2c-primary); text-decoration: none; font-weight: 600; }
.ha-slide { display: flex; align-items: center; gap: 10px; height: 100%; cursor: pointer; }
.ha-label {
  flex-shrink: 0; font-size: 11px; color: var(--c2c-primary-dark); font-weight: 700;
  background: var(--c2c-primary-soft); padding: 2px 10px; border-radius: 6px;
}
.ha-text-wrap { min-width: 0; }
.ha-title { font-size: 14px; font-weight: 600; color: var(--c2c-text); white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
.ha-desc { font-size: 12px; color: var(--c2c-text-muted); white-space: nowrap; overflow: hidden; text-overflow: ellipsis; margin-top: 2px; }

/* 优惠券活动栏 */
.coupon-banner {
  display: flex; align-items: center; gap: 12px;
  background: var(--c2c-surface); border: 1px solid var(--c2c-line-soft); border-radius: 12px;
  padding: 10px 14px; margin-bottom: 12px;
}
.banner-head { display: flex; align-items: center; gap: 6px; flex-shrink: 0; }
.banner-head .el-icon { color: var(--c2c-primary); }
.coupon-title { font-size: 14px; font-weight: 700; color: var(--c2c-text); }
.banner-tags { display: flex; gap: 8px; flex-wrap: wrap; flex: 1; }
.banner-tag {
  display: inline-flex; align-items: center; gap: 8px;
  background: var(--c2c-primary-softer); border: 1px solid var(--c2c-primary-border);
  border-radius: 8px; padding: 5px 10px; font-size: 12px;
}
.tag-main { display: inline-flex; align-items: baseline; gap: 6px; flex-wrap: wrap; }
.banner-tag strong { color: var(--c2c-price); font-size: 15px; }
.tag-threshold { color: var(--c2c-text-secondary); }
.tag-cat { color: var(--c2c-text-muted); }
.tag-state { font-style: normal; color: var(--c2c-primary); font-weight: 600; }
.tag-claim {
  flex-shrink: 0; border: none; cursor: pointer;
  background: var(--c2c-primary); color: var(--c2c-on-primary);
  font-size: 12px; font-weight: 600; border-radius: 6px; padding: 3px 10px;
}
.tag-claim:disabled { opacity: 0.6; cursor: default; }
.banner-tag.owned { border-color: var(--c2c-line-soft); background: var(--c2c-surface); }
.banner-more { flex-shrink: 0; font-size: 13px; color: var(--c2c-primary); text-decoration: none; font-weight: 600; }

/* 信息流标签栏 */
.feed-bar {
  display: flex; align-items: center; justify-content: space-between;
  margin-bottom: 12px; border-bottom: 1px solid var(--c2c-line-soft);
}
.feed-tabs { display: flex; gap: 4px; overflow-x: auto; scrollbar-width: none; }
.feed-tabs::-webkit-scrollbar { display: none; }
.feed-tab {
  position: relative; padding: 10px 14px 12px; border: none; background: transparent;
  font-size: 14px; font-weight: 500; color: var(--c2c-text-secondary); cursor: pointer;
  white-space: nowrap; transition: color 0.2s;
}
.feed-tab:hover { color: var(--c2c-text); }
.feed-tab.active { color: var(--c2c-primary); font-weight: 700; }
.feed-tab.active::after {
  content: ''; position: absolute; left: 14px; right: 14px; bottom: -1px; height: 3px;
  background: var(--c2c-primary); border-radius: 2px;
}
.feed-count { font-size: 12px; color: var(--c2c-text-muted); flex-shrink: 0; padding-left: 12px; }
.feed-count strong { color: var(--c2c-text); }

/* 空状态 */
.empty-state {
  text-align: center; padding: 80px 20px;
  display: flex; flex-direction: column; align-items: center; gap: 12px;
}
.empty-state h3 { font-size: 18px; color: var(--c2c-text-secondary); }
.empty-state p { font-size: 14px; color: var(--c2c-text-muted); margin-bottom: 8px; }

.pagination-wrap { display: flex; justify-content: center; margin-top: 32px; }

html.dark .hero-banner { background: linear-gradient(135deg, var(--c2c-primary-soft) 0%, var(--c2c-surface) 70%); }
html.dark .cat-side-item:hover, html.dark .cat-side-item.active { background: var(--c2c-bg-soft); }
html.dark .coupon-banner { background: var(--c2c-surface); }

/* 平板及以下：分类栏改为顶部横向滚动条（图标 + 名称） */
@media (max-width: 900px) {
  .home-page { padding-left: 24px; padding-right: 104px; }
  .home-side {
    position: static; top: auto; bottom: auto; transform: none; width: auto; background: var(--c2c-surface); border: 1px solid var(--c2c-line-soft); border-radius: 14px;
    flex-direction: row; padding: 8px; margin-bottom: 12px; overflow-x: auto; overflow-y: hidden; scrollbar-width: none; box-shadow: none;
  }
  html.dark .home-side { background: var(--c2c-surface); }
  .home-side::-webkit-scrollbar { display: none; }
  .cat-side-item { width: auto; flex: 0 0 auto; padding: 8px 12px; border-radius: 10px; }
  .cat-side-item.active::before { display: none; }
  .cat-side-name { max-width: none; white-space: nowrap; font-size: 13px; }
  /* 手机端名称已直接显示，悬浮标签隐藏 */
  .cat-side-label { display: none; }
  .hero-banner { flex-direction: column; align-items: stretch; gap: 14px; padding: 18px; }
  .hero-content h1 { font-size: 20px; }
  .coupon-banner { flex-wrap: wrap; gap: 8px; padding: 10px 12px; }
  .banner-more { width: 100%; text-align: right; }
  .feed-tab { padding: 9px 10px 11px; font-size: 13px; }
}
@media (max-width: 480px) {
  .hero-content h1 { font-size: 18px; }
  .hero-content p { font-size: 12px; }
  .hero-btn { padding: 8px 18px; font-size: 13px; }
  .feed-count { display: none; }
}
/* 手机端右侧工具条隐藏，内容不再为其留白 */
@media (max-width: 768px) {
  .home-page { padding-right: 24px; }
}
</style>
