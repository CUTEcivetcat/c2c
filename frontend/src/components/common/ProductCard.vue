<template>
  <!-- 闲鱼式商品卡片：方图 / 两行标题 / 标签 / 大号价格 / 卖家行 -->
  <article
    ref="cardRef"
    :class="['pc', { 'reveal-pending': revealPending, 'reveal-visible': revealVisible }]"
    :style="revealStyle"
    @click="$router.push(`/product/${product.id}`)"
  >
    <div class="pc-img-wrap">
      <product-cover :src="cover" :title="product.title" class="pc-img" />
      <span class="pc-cond" v-if="conditionText">{{ conditionText }}</span>
      <button class="pc-fav" v-if="store.isLoggedIn()" :class="{ on: fav }" @click.stop="toggleFav" :aria-label="fav ? '取消收藏' : '收藏'">
        <el-icon :size="16"><StarFilled v-if="fav" /><Star v-else /></el-icon>
      </button>
    </div>
    <div class="pc-body">
      <h3 class="pc-title">{{ product.title }}</h3>
      <div class="pc-tags">
        <span class="pc-tag hot" v-if="product.freightType === 1">包邮</span>
        <span class="pc-tag" v-if="conditionText">{{ conditionText }}</span>
      </div>
      <div class="pc-price">
        <span class="pc-cur">¥</span><span class="pc-int">{{ priceParts.int }}</span><span class="pc-dec" v-if="priceParts.dec">{{ priceParts.dec }}</span>
        <s class="pc-orig" v-if="product.originalPrice && product.originalPrice > product.price">¥{{ product.originalPrice }}</s>
      </div>
      <div class="pc-foot">
        <div class="pc-seller">
          <el-avatar :size="18" class="pc-avatar">{{ product.sellerName?.charAt(0) || '?' }}</el-avatar>
          <span class="pc-seller-name">{{ product.sellerName || '匿名' }}</span>
          <span class="pc-loc" v-if="product.location">{{ product.location }}</span>
        </div>
        <span class="pc-views">{{ product.viewCount || 0 }}人看过</span>
      </div>
    </div>
  </article>
</template>

<script setup>
/**
 * 通用商品卡片（首页 / 搜索页共用）
 * props:
 *   product      - 商品 VO（列表接口返回结构）
 *   conditionMap - 成色码表，默认 1 全新 / 2 几乎全新 / 3 轻微使用 / 4 明显使用
 * 收藏状态由组件内部维护，同时回写 product._fav 供父组件读取。
 */
import { ref, computed, onMounted, onBeforeUnmount } from 'vue'
import { useUserStore } from '@/stores/userStore'
import { addFavorite, removeFavorite } from '@/api/favorite'

const props = defineProps({
  product: { type: Object, required: true },
  conditionMap: { type: Object, default: () => ({ 1: '全新', 2: '几乎全新', 3: '轻微使用', 4: '明显使用' }) },
  reveal: { type: Boolean, default: false },
  revealDelay: { type: Number, default: 0 }
})
const store = useUserStore()
const cardRef = ref(null)
const revealPending = ref(props.reveal)
const revealVisible = ref(!props.reveal)
const revealStyle = computed(() => (
  props.reveal
    ? { '--reveal-delay': `${Math.max(0, props.revealDelay)}ms` }
    : undefined
))
let revealObserver = null

const cover = computed(() => props.product.images?.[0]?.thumbUrl || props.product.images?.[0]?.url || '')
const conditionText = computed(() => props.conditionMap[props.product.condition] || props.product.conditionText || '')
// 价格拆成整数 / 小数两段：整数大号，小数小号（.00 不显示）
const priceParts = computed(() => {
  const [int, dec] = Number(props.product.price ?? 0).toFixed(2).split('.')
  return { int, dec: dec === '00' ? '' : '.' + dec }
})

onMounted(() => {
  if (!props.reveal || !cardRef.value) return

  const prefersReducedMotion = window.matchMedia?.('(prefers-reduced-motion: reduce)').matches
  if (prefersReducedMotion || !('IntersectionObserver' in window)) {
    revealPending.value = false
    revealVisible.value = true
    return
  }

  revealObserver = new IntersectionObserver((entries) => {
    if (!entries.some(entry => entry.isIntersecting)) return
    revealVisible.value = true
    window.setTimeout(() => { revealPending.value = false }, Math.max(0, props.revealDelay) + 260)
    revealObserver?.disconnect()
    revealObserver = null
  }, { threshold: 0.1, rootMargin: '0px 0px -24px 0px' })
  revealObserver.observe(cardRef.value)
})

onBeforeUnmount(() => {
  revealObserver?.disconnect()
  revealObserver = null
})

const emit = defineEmits(['unfav']) // 取消收藏后通知父组件（如收藏页需移除该卡片）
const fav = ref(!!props.product._fav)
const toggleFav = async () => {
  if (!store.isLoggedIn()) return
  try {
    if (fav.value) { await removeFavorite(props.product.id); fav.value = false; emit('unfav', props.product.id) }
    else { await addFavorite(props.product.id); fav.value = true }
    // 保持列表对象中的收藏状态同步，供父组件后续读取
    // eslint-disable-next-line vue/no-mutating-props
    props.product._fav = fav.value
  } catch (e) { /* 拦截器已提示 */ }
}
</script>

<style scoped>
.pc {
  background: #fff; border-radius: 12px; overflow: hidden;
  cursor: pointer;
  transition: box-shadow 0.2s ease, opacity 0.24s ease-out, transform 0.24s ease-out;
}
.pc.reveal-pending {
  opacity: 0;
  transform: translateY(8px);
}
.pc.reveal-pending.reveal-visible {
  opacity: 1;
  transform: translateY(0);
  transition-delay: var(--reveal-delay, 0ms);
}
html.dark .pc { background: var(--c2c-surface); }
.pc:hover { box-shadow: 0 4px 16px rgba(31, 38, 51, 0.10); }
.pc-img-wrap { position: relative; aspect-ratio: 1 / 1; background: var(--c2c-bg-soft); }
.pc-img { width: 100%; height: 100%; }
.pc-cond {
  position: absolute; top: 8px; left: 8px;
  background: rgba(0, 0, 0, 0.5); color: #fff;
  padding: 2px 8px; border-radius: 6px; font-size: 11px;
}
.pc-fav {
  position: absolute; top: 8px; right: 8px;
  width: 30px; height: 30px; border-radius: 50%; border: none;
  background: rgba(255, 255, 255, 0.9); color: var(--c2c-text-muted);
  display: flex; align-items: center; justify-content: center; cursor: pointer;
  transition: all 0.2s;
}
.pc-fav:hover { transform: scale(1.1); }
.pc-fav.on { color: var(--c2c-primary); background: #faeee8; }
.pc-body { padding: 10px 12px 12px; }
.pc-title {
  font-size: 14px; font-weight: 500; line-height: 1.45; color: var(--c2c-text);
  height: 2.9em; margin-bottom: 6px;
  display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden;
}
.pc-tags { display: flex; gap: 6px; margin-bottom: 6px; }
.pc-tags:empty { display: none; }
.pc-tag {
  font-size: 11px; line-height: 1; padding: 3px 6px; border-radius: 4px;
  color: var(--c2c-text-secondary); background: var(--c2c-bg-soft);
}
.pc-tag.hot { color: var(--c2c-primary); background: #faeee8; }
.pc-price { display: flex; align-items: baseline; color: var(--c2c-danger); margin-bottom: 8px; }
.pc-cur { font-size: 13px; font-weight: 600; }
.pc-int { font-size: 20px; font-weight: 800; letter-spacing: -0.3px; }
.pc-dec { font-size: 13px; font-weight: 600; }
.pc-orig { font-size: 12px; color: var(--c2c-text-muted); margin-left: 6px; }
.pc-foot { display: flex; justify-content: space-between; align-items: center; gap: 6px; font-size: 12px; color: var(--c2c-text-muted); }
.pc-seller { display: flex; align-items: center; gap: 5px; min-width: 0; }
.pc-avatar { background: var(--c2c-primary-light); color: #fff; font-size: 10px; flex-shrink: 0; }
.pc-seller-name { max-width: 72px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.pc-loc { overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.pc-views { flex-shrink: 0; }

@media (max-width: 480px) {
  .pc-body { padding: 8px 9px 10px; }
  .pc-title { font-size: 13px; }
  .pc-int { font-size: 17px; }
  .pc-foot { font-size: 11px; }
  .pc-views { display: none; }
}

@media (prefers-reduced-motion: reduce) {
  .pc,
  .pc.reveal-pending,
  .pc.reveal-pending.reveal-visible {
    opacity: 1;
    transform: none;
    transition: none;
  }
}
</style>
