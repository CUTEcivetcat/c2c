<template>
  <div class="page-container" v-if="product">
    <page-back-bar title="商品详情" />
    <div class="detail-grid">
      <!-- 左侧图片 -->
      <div class="detail-gallery">
        <div class="main-image-wrap">
          <product-cover :src="activeImage" :title="product?.title" class="main-image" fit="contain" />
          <span class="img-badge" v-if="product.conditionText">{{ product.conditionText }}</span>
        </div>
        <div class="thumb-list" v-if="product.images?.length > 1">
          <div v-for="(img, i) in product.images" :key="i"
            :class="['thumb', { active: activeImage === img.url }]"
            @click="activeImage = img.url">
            <product-cover :src="img.url" :title="product?.title" />
          </div>
        </div>
      </div>

      <!-- 右侧信息 -->
      <div class="detail-info">
        <h1 class="detail-title">{{ product.title }}</h1>
        <div class="detail-price-row">
          <span class="detail-price">{{ product.price }}</span>
          <span class="detail-unit">元</span>
          <span class="detail-original" v-if="product.originalPrice && product.originalPrice > product.price">
            原价 ¥{{ product.originalPrice }}
          </span>
          <span class="discount-tag" v-if="product.originalPrice && product.originalPrice > product.price">
            {{ Math.round((1 - product.price / product.originalPrice) * 100) }}% OFF
          </span>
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
              <button v-if="!c.owned" class="tag-claim" :disabled="claiming === c.couponId" @click.prevent="claimOne(c)">
                {{ claiming === c.couponId ? '领取中' : '领取' }}
              </button>
              <em v-else class="tag-state">已持有</em>
            </div>
          </div>
          <router-link v-if="store.isLoggedIn()" to="/coupon/my" class="banner-more">我的券 ›</router-link>
        </div>

        <!-- 标签行：成色 / 包邮 / 地区（闲鱼式标签） -->
        <div class="detail-tags">
          <span class="dtag hot" v-if="product.freightType === 1">包邮</span>
          <span class="dtag" v-if="product.conditionText">{{ product.conditionText }}</span>
          <span class="dtag" v-if="product.location">{{ product.location }}</span>
        </div>

        <!-- 卖家卡片（放在操作按钮上方，先看人再决定买） -->
        <div class="seller-card">
          <router-link :to="`/user/${product.sellerId}`" class="seller-link">
            <el-avatar :size="44" style="background:linear-gradient(135deg,var(--c2c-primary),var(--c2c-primary-light));font-size:18px">
              {{ product.sellerName?.charAt(0) || '?' }}
            </el-avatar>
            <div class="seller-info">
              <strong>{{ product.sellerName || '匿名用户' }}</strong>
              <div class="seller-rep">
                <el-rate :model-value="Number(product.sellerReputation || 5)" disabled size="small" />
                <span>{{ product.sellerReputation || '5.0' }}</span>
              </div>
            </div>
            <span class="seller-enter">进入主页 ›</span>
          </router-link>
        </div>

        <!-- 属性 -->
        <div class="detail-attrs">
          <div class="attr-item">
            <span class="attr-label">运费</span>
            <span class="attr-val" :style="{color: product.freightType === 1 ? 'var(--c2c-accent)' : 'var(--c2c-text-secondary)'}">
              {{ product.freightText }}
              <span v-if="product.freightAmount > 0">(¥{{ product.freightAmount }})</span>
            </span>
          </div>
          <div class="attr-item">
            <span class="attr-label">成色</span>
            <span class="attr-val">{{ product.conditionText }}</span>
          </div>
          <div class="attr-item">
            <span class="attr-label">所在地</span>
            <span class="attr-val">{{ product.location || '未填写' }}</span>
          </div>
          <div class="attr-item">
            <span class="attr-label">浏览</span>
            <span class="attr-val">{{ product.viewCount }} 次 · {{ product.favoriteCount || 0 }} 人收藏</span>
          </div>
        </div>

        <!-- 操作按钮 -->
        <div class="detail-actions" v-if="product.sellerId !== store.userInfo?.id">
          <button class="action-buy" @click="buyNow">立即购买</button>
          <button class="action-chat" @click="contactSeller">
            <el-icon><ChatDotRound /></el-icon> 联系卖家
          </button>
          <button class="action-chat" @click="showIntentDialog = true">
            <el-icon><Pointer /></el-icon> 我想要
          </button>
          <button class="action-fav" :class="{ favorited: isFav }" @click="toggleFav">
            <el-icon :size="20"><StarFilled v-if="isFav"/><Star v-else/></el-icon>
          </button>
        </div>
        <div class="detail-actions" v-else>
          <el-tag type="warning" size="large">这是你发布的商品</el-tag>
          <router-link :to="`/publish?edit=${product.id}`" style="margin-left:12px">
            <el-button size="large">编辑商品</el-button>
          </router-link>
        </div>

        <!-- 举报入口（非本人商品） -->
        <div class="report-entry" v-if="product.sellerId !== store.userInfo?.id">
          <button type="button" class="report-link" @click="showReportDialog = true">
            <span class="report-flag">⚑</span>举报该商品
          </button>
        </div>

        <!-- 违规下架整改卡片（本人商品） -->
        <div class="banned-card" v-if="product.sellerId === store.userInfo?.id && product.status === 5">
          <div class="banned-tip">
            <strong>⚠️ 您的商品已被违规下架</strong>
            <p v-if="product.reviewReason" class="banned-reason">原因：{{ product.reviewReason }}</p>
            <p>请按原因整改后提交申诉，审核通过后重新上架。</p>
          </div>
          <el-button type="danger" size="small" @click="showAppealDialog = true">整改申诉</el-button>
        </div>
      </div>
    </div>

    <!-- 描述 -->
    <div class="detail-section">
      <h2 class="section-title">商品描述</h2>
      <div class="desc-content" v-if="product.description">
        <p>{{ product.description }}</p>
      </div>
      <div class="desc-content empty" v-else>
        <p>卖家很懒，什么都没写…</p>
      </div>
    </div>

    <!-- 评论 -->
    <div class="detail-section">
      <h2 class="section-title">商品评价（{{ commentTotal }}）</h2>
      <div class="comment-box">
        <div class="comment-input" v-if="store.isLoggedIn()">
          <el-input v-model="commentText" type="textarea" :rows="2" maxlength="500" placeholder="说说你的看法…" />
          <div class="comment-input-actions">
            <el-button type="primary" :loading="commentSubmitting" @click="submitComment">发表评论</el-button>
          </div>
        </div>
        <div v-else class="comment-login-tip">
          <router-link to="/login">登录后参与评论</router-link>
        </div>

        <div class="comment-list" v-if="comments.length">
          <!-- 一级评论 + 其回复紧随（displayComments 已按 父→子 拍平，子评论缩进展示） -->
          <div v-for="c in displayComments" :key="c.id" class="comment-item" :class="{ 'is-reply': !!c.parentId }">
            <el-avatar :size="36" style="background:linear-gradient(135deg,var(--c2c-primary),var(--c2c-primary-light));flex-shrink:0">
              {{ c.nickname?.charAt(0) || '?' }}
            </el-avatar>
            <div class="comment-body">
              <div class="comment-meta">
                <strong>{{ c.nickname || '匿名用户' }}</strong>
                <span v-if="c.parentId" class="reply-to">回复 @{{ parentNameOf(c) }}</span>
                <span class="comment-time">{{ fmtTime(c.createdAt) }}</span>
                <div class="comment-ops">
                  <el-button link type="primary" size="small" @click="replyTo = c.id">回复</el-button>
                  <el-button v-if="store.userInfo?.id === c.userId" link type="danger" size="small" @click="removeComment(c.id)">删除</el-button>
                </div>
              </div>
              <div class="comment-content">{{ c.content }}</div>
              <div v-if="replyTo === c.id" class="comment-reply">
                <el-input v-model="replyText" type="textarea" :rows="2" maxlength="500" :placeholder="`回复 ${c.nickname || '匿名用户'}…`" />
                <div class="comment-reply-actions">
                  <el-button size="small" @click="replyTo = null">取消</el-button>
                  <el-button size="small" type="primary" :loading="commentSubmitting" @click="submitReply(c.id)">回复</el-button>
                </div>
              </div>
            </div>
          </div>
        </div>
        <div v-else-if="!loadingComments" class="comment-empty">还没有评论，来说两句吧</div>
      </div>
    </div>

    <!-- 猜你喜欢（同分类在售商品） -->
    <div class="detail-section" v-if="similar.length">
      <h2 class="section-title">猜你喜欢</h2>
      <div class="product-grid">
        <product-card v-for="p in similar" :key="p.id" :product="p" />
      </div>
    </div>

    <!-- 我想要弹窗 -->
    <el-dialog v-model="showIntentDialog" title="我想买" width="420px">
      <p style="font-size:14px;color:var(--c2c-text-secondary);margin:0 0 16px">对「<strong>{{ product.title }}</strong>」表达购买意向，卖家会收到并回复你。</p>
      <el-form label-position="top">
        <el-form-item label="期望价格（元，可选）">
          <el-input-number v-model="intentForm.expectedPrice" :min="0" :precision="2" :controls="false" placeholder="留空表示按标价" style="width:100%" />
        </el-form-item>
        <el-form-item label="想说的话（可选）">
          <el-input v-model="intentForm.message" type="textarea" :rows="3" maxlength="500" placeholder="例如：可以小刀吗？什么时候能发货？" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showIntentDialog = false">取消</el-button>
        <el-button type="primary" :loading="intentSubmitting" @click="submitIntent">发送意向</el-button>
      </template>
    </el-dialog>

    <!-- 举报弹窗 -->
    <el-dialog v-model="showReportDialog" title="举报该商品" width="440px">
      <p style="font-size:13px;color:var(--c2c-text-muted);margin:0 0 16px">举报后由审核员/管理员审核处理，我们会保护举报人信息。</p>
      <el-form label-position="top">
        <el-form-item label="举报类型">
          <el-select v-model="reportForm.reportType" style="width:100%">
            <el-option :value="1" label="违禁品" />
            <el-option :value="2" label="假冒伪劣" />
            <el-option :value="3" label="描述不符" />
            <el-option :value="4" label="欺诈" />
            <el-option :value="5" label="侵权" />
            <el-option :value="6" label="其他" />
          </el-select>
        </el-form-item>
        <el-form-item label="举报理由">
          <el-input v-model="reportForm.reason" type="textarea" :rows="4" maxlength="500" placeholder="请具体说明违规情况，便于审核…" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showReportDialog = false">取消</el-button>
        <el-button type="danger" :loading="reportSubmitting" @click="submitReport">提交举报</el-button>
      </template>
    </el-dialog>

    <!-- 整改申诉弹窗 -->
    <el-dialog v-model="showAppealDialog" title="整改申诉" width="440px">
      <p style="font-size:13px;color:var(--c2c-text-muted);margin:0 0 16px">说明你的整改情况，审核通过后商品恢复上架。同一商品最多申诉 3 次。</p>
      <el-form label-position="top">
        <el-form-item label="整改说明">
          <el-input v-model="appealForm.appealReason" type="textarea" :rows="4" maxlength="1000" placeholder="说明整改措施，例如：已更换违规图片 / 已删除夸大描述…" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showAppealDialog = false">取消</el-button>
        <el-button type="primary" :loading="appealSubmitting" @click="submitAppeal">提交申诉</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useUserStore } from '@/stores/userStore'
import { useCouponStore } from '@/stores/couponStore'
import { getProductDetail, getComments, addComment, deleteComment, createIntent, searchProducts } from '@/api/product'
import { recordBrowse } from '@/utils/browseHistory'
import { addFavorite, removeFavorite, checkFavorite } from '@/api/favorite'
import { getOrCreateConversation } from '@/api/im'
import { createReport, createAppeal } from '@/api/review'
import { claimCoupon } from '@/api/coupon'
import { COUPON_TYPE_BALANCE, couponFaceText, couponThresholdText, couponCategoryText, balanceArrivedNotify } from '@/utils/coupon'
import { ElMessage } from 'element-plus'

const route = useRoute()
const router = useRouter()
const store = useUserStore()
const couponStore = useCouponStore()
const product = ref(null)
const activeImage = ref('')
const isFav = ref(false)

// 券活动栏：已持有未用券 + 可领券（登录后拉取，无券不展示）
const ownedCoupons = ref([])
const claimableCoupons = ref([])
const claiming = ref(null)
const bannerCoupons = computed(() => [...ownedCoupons.value, ...claimableCoupons.value].slice(0, 4))

// 评论
const comments = ref([])
// 评论展示序：一级评论 + 其回复紧随（按时间正序），不再平铺
const displayComments = computed(() => {
  const list = comments.value || []
  const childrenOf = new Map()
  list.filter(c => c.parentId).forEach(c => {
    const arr = childrenOf.get(c.parentId) || []
    arr.push(c)
    childrenOf.set(c.parentId, arr)
  })
  const result = []
  list.filter(c => !c.parentId).forEach(top => {
    result.push(top)
    const kids = (childrenOf.get(top.id) || [])
      .slice()
      .sort((a, b) => new Date(a.createdAt) - new Date(b.createdAt))
    result.push(...kids)
  })
  // 兜底：父评论不在当前页（被删/翻页）的回复，平铺到尾部
  result.push(...list.filter(c => c.parentId && !list.some(t => t.id === c.parentId)))
  return result
})
// 回复的父级昵称（父不在当前列表时降级文案）
const listFindName = (id) => (comments.value || []).find(x => x.id === id)?.nickname
const parentNameOf = (c) => listFindName(c.parentId) || '层主'
const commentTotal = ref(0)
const loadingComments = ref(false)
const commentSubmitting = ref(false)
const commentText = ref('')
const replyTo = ref(null)
const replyText = ref('')

// 我想要
const showIntentDialog = ref(false)
const intentSubmitting = ref(false)
const intentForm = ref({ message: '', expectedPrice: null })

// 举报
const showReportDialog = ref(false)
const reportSubmitting = ref(false)
const reportForm = ref({ reportType: 1, reason: '' })

// 整改申诉
const showAppealDialog = ref(false)
const appealSubmitting = ref(false)
const appealForm = ref({ appealReason: '' })

onMounted(async () => {
  // 记录浏览历史
  recordBrowse(route.params.id)
  product.value = await getProductDetail(route.params.id)
  activeImage.value = product.value.images?.[0]?.url || ''
  if (store.isLoggedIn()) {
    try { const r = await checkFavorite(route.params.id); isFav.value = r.isFavorited } catch (e) { /* */ }
  }
  loadCouponBanner()
  loadComments()
  loadSimilar()
})

// 券活动栏：我的未用券优先，其次可领未领券；按当前商品分类祖先链过滤；游客也可看可领券；失败内部消化，不阻塞详情
const loadCouponBanner = async () => {
  try {
    const categoryId = product.value?.categoryId
    await couponStore.ensureCategories()
    const mineP = store.isLoggedIn() ? couponStore.fetchMine().catch(() => []) : Promise.resolve([])
    const [mine, avail] = await Promise.all([
      mineP,
      couponStore.fetchAvailable(categoryId).catch(() => [])
    ])
    ownedCoupons.value = (mine || []).filter(c => couponStore.isApplicable(c.categoryId, categoryId))
      .map(c => ({ ...c, key: 'own-' + c.userCouponId, owned: true }))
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

// 猜你喜欢：同分类在售商品，排除当前
const similar = ref([])
const loadSimilar = async () => {
  if (!product.value?.categoryId) return
  try {
    const res = await searchProducts({ categoryId: product.value.categoryId, sort: 'hot', page: 1, size: 8 })
    similar.value = (res.records || []).filter(p => Number(p.id) !== Number(route.params.id)).slice(0, 8)
  } catch (e) { /* */ }
}

const loadComments = async () => {
  loadingComments.value = true
  try {
    const r = await getComments(route.params.id, { page: 1, size: 50 })
    comments.value = r.records || []
    commentTotal.value = r.total || 0
  } catch (e) { /* */ } finally {
    loadingComments.value = false
  }
}

const submitComment = async () => {
  if (!store.isLoggedIn()) return router.push('/login')
  if (!commentText.value.trim()) return ElMessage.warning('请输入评论内容')
  commentSubmitting.value = true
  try {
    await addComment({ productId: Number(route.params.id), content: commentText.value.trim() })
    commentText.value = ''
    ElMessage.success('评论成功')
    loadComments()
  } catch (e) { /* 拦截器已提示 */ } finally {
    commentSubmitting.value = false
  }
}

const submitReply = async (parentId) => {
  if (!store.isLoggedIn()) return router.push('/login')
  if (!replyText.value.trim()) return ElMessage.warning('请输入回复内容')
  commentSubmitting.value = true
  try {
    await addComment({ productId: Number(route.params.id), parentId, content: replyText.value.trim() })
    replyText.value = ''
    replyTo.value = null
    ElMessage.success('回复成功')
    loadComments()
  } catch (e) { /* 拦截器已提示 */ } finally {
    commentSubmitting.value = false
  }
}

const removeComment = async (id) => {
  try {
    await deleteComment(id)
    ElMessage.success('已删除')
    loadComments()
  } catch (e) { /* 拦截器已提示 */ }
}

const submitIntent = async () => {
  if (!store.isLoggedIn()) return router.push('/login')
  intentSubmitting.value = true
  try {
    await createIntent(route.params.id, {
      message: intentForm.value.message?.trim() || '',
      expectedPrice: intentForm.value.expectedPrice
    })
    ElMessage.success('意向已发送，卖家会看到')
    showIntentDialog.value = false
    intentForm.value = { message: '', expectedPrice: null }
  } catch (e) { /* 拦截器已提示 */ } finally {
    intentSubmitting.value = false
  }
}

const submitReport = async () => {
  if (!store.isLoggedIn()) return router.push('/login')
  if (!reportForm.value.reason.trim()) return ElMessage.warning('请填写举报理由')
  reportSubmitting.value = true
  try {
    await createReport({
      productId: Number(route.params.id),
      reportType: reportForm.value.reportType,
      reason: reportForm.value.reason.trim()
    })
    ElMessage.success('举报已提交，等待审核处理')
    showReportDialog.value = false
    reportForm.value = { reportType: 1, reason: '' }
  } catch (e) { /* 拦截器已提示 */ } finally {
    reportSubmitting.value = false
  }
}

const submitAppeal = async () => {
  if (!store.isLoggedIn()) return router.push('/login')
  if (!appealForm.value.appealReason.trim()) return ElMessage.warning('请填写整改说明')
  appealSubmitting.value = true
  try {
    await createAppeal({
      productId: Number(route.params.id),
      appealReason: appealForm.value.appealReason.trim()
    })
    ElMessage.success('申诉已提交，等待审核')
    showAppealDialog.value = false
    appealForm.value = { appealReason: '' }
  } catch (e) { /* 拦截器已提示 */ } finally {
    appealSubmitting.value = false
  }
}

const fmtTime = (s) => s ? String(s).replace('T', ' ').slice(0, 16) : ''

const toggleFav = async () => {
  if (!store.isLoggedIn()) return router.push('/login')
  isFav.value ? await removeFavorite(route.params.id) : await addFavorite(route.params.id)
  isFav.value = !isFav.value
}

const buyNow = () => {
  if (!store.isLoggedIn()) return router.push('/login')
  // 进入确认下单页（选择地址 → 创建订单）
  router.push({ name: 'OrderCheckout', query: { productId: route.params.id } })
}

const contactSeller = async () => {
  if (!store.isLoggedIn()) return router.push('/login')
  const conv = await getOrCreateConversation({ targetUserId: product.value.sellerId, productId: product.value.id })
  router.push(`/chat/${conv.id}`)
}
</script>

<style scoped>
/* 主体：白卡内左图右文（闲鱼式） */
.detail-grid {
  display: grid; grid-template-columns: minmax(0, 5fr) minmax(0, 6fr); gap: 36px;
  background: var(--c2c-surface); border-radius: 14px; padding: 24px;
  margin-bottom: 16px;
}
html.dark .detail-grid { background: var(--c2c-surface); }
@media (max-width: 768px) {
  .detail-grid { grid-template-columns: 1fr; gap: 20px; padding: 16px 12px; }
  .detail-gallery { position: static; }
  .main-image-wrap { aspect-ratio: 4/3; border-radius: 12px; }
  .detail-title { font-size: 17px; }
  .detail-price { font-size: 28px; }
  .detail-attrs { grid-template-columns: 1fr 1fr; }
  .detail-actions { flex-wrap: wrap; }
  .action-buy { flex: 1 1 100%; }
  .action-chat { flex: 1; }
}
@media (max-width: 480px) {
  .detail-grid { gap: 14px; padding: 12px; }
  .main-image-wrap { aspect-ratio: 1/1; border-radius: 10px; }
  .detail-title { font-size: 16px; }
  .detail-price { font-size: 24px; }
  .detail-original { font-size: 12px; }
  .detail-attrs { grid-template-columns: 1fr; gap: 8px; padding: 12px 14px; }
  .detail-actions { gap: 8px; }
  .coupon-banner { flex-wrap: wrap; gap: 8px; padding: 10px 12px; }
  .banner-more { width: 100%; text-align: right; }
  .action-buy, .action-chat { height: 44px; font-size: 14px; border-radius: 12px; }
  .action-fav { width: 44px; height: 44px; }
  .thumb { width: 50px; height: 50px; }
  .section-title { font-size: 16px; }
  .desc-content { padding: 16px; font-size: 14px; }
  .seller-card { padding: 12px 14px; }
}

/* 图片画廊 */
.detail-gallery { position: sticky; top: 84px; align-self: start; }
.main-image-wrap {
  position: relative; border-radius: 12px; overflow: hidden;
  background: var(--c2c-bg-soft); aspect-ratio: 1;
}
.main-image { width: 100%; height: 100%; object-fit: contain; }
.img-badge {
  position: absolute; top: 12px; left: 12px;
  background: rgba(0,0,0,0.5); color: #fff;
  padding: 4px 12px; border-radius: 6px; font-size: 12px;
}
.thumb-list { display: flex; gap: 8px; margin-top: 10px; }
.thumb {
  width: 64px; height: 64px; border-radius: 10px; overflow: hidden;
  cursor: pointer; border: 2px solid transparent;
  transition: all 0.2s; opacity: 0.6;
}
.thumb:hover { opacity: 0.9; }
.thumb.active { border-color: var(--c2c-primary); opacity: 1; }
.thumb img { width: 100%; height: 100%; object-fit: cover; }

/* 详情信息 */
.detail-info { min-width: 0; }
.detail-title { font-size: 20px; font-weight: 600; color: var(--c2c-text); line-height: 1.45; margin-bottom: 12px; }
.detail-price-row { display: flex; align-items: baseline; gap: 8px; margin-bottom: 10px; flex-wrap: wrap; }
.detail-price { font-size: 34px; font-weight: 800; color: var(--c2c-price); font-family: "SF Pro Display", sans-serif; letter-spacing: -0.5px; }
.detail-price::before { content: '¥'; font-size: 18px; font-weight: 600; margin-right: 1px; }
.detail-unit { font-size: 14px; color: var(--c2c-price); }
.detail-original { font-size: 13px; color: var(--c2c-text-muted); text-decoration: line-through; margin-left: 4px; }
.discount-tag {
  font-size: 12px; font-weight: 700; color: #fff;
  background: var(--c2c-danger); padding: 2px 8px; border-radius: 4px;
}
/* 标签行 */
.detail-tags { display: flex; gap: 6px; flex-wrap: wrap; margin-bottom: 16px; }
.dtag { font-size: 12px; line-height: 1; padding: 4px 8px; border-radius: 4px; color: var(--c2c-text-secondary); background: var(--c2c-bg-soft); }
.dtag.hot { color: var(--c2c-primary); background: var(--c2c-primary-soft); }

/* 优惠券活动栏 */
.coupon-banner {
  display: flex; align-items: center; gap: 12px;
  background: linear-gradient(135deg, var(--c2c-primary-soft), var(--c2c-surface));
  border: 1px solid var(--c2c-primary-border); border-radius: 14px;
  padding: 12px 16px; margin-bottom: 20px;
}
.banner-head { display: flex; align-items: center; gap: 6px; flex-shrink: 0; }
.banner-head .el-icon { color: var(--c2c-primary); }
.coupon-title { font-size: 14px; font-weight: 700; color: var(--c2c-text); }
.banner-tags { display: flex; gap: 8px; flex-wrap: wrap; flex: 1; }
.banner-tag {
  display: inline-flex; align-items: center; gap: 8px;
  background: var(--c2c-surface); border: 1px solid var(--c2c-primary-border);
  border-radius: 10px; padding: 6px 10px; font-size: 12px;
}
.tag-main { display: inline-flex; align-items: baseline; gap: 6px; flex-wrap: wrap; }
.banner-tag strong { color: var(--c2c-price); font-size: 15px; }
.tag-threshold { color: var(--c2c-text-secondary); }
.tag-cat { color: var(--c2c-text-muted); }
.tag-state { font-style: normal; color: var(--c2c-primary); font-weight: 600; }
.tag-claim {
  flex-shrink: 0; border: none; cursor: pointer;
  background: var(--c2c-primary); color: var(--c2c-on-primary);
  font-size: 12px; font-weight: 600; border-radius: 8px; padding: 3px 10px;
}
.tag-claim:disabled { opacity: 0.6; cursor: default; }
.banner-tag.owned { border-color: var(--c2c-line-soft); }
.banner-more { flex-shrink: 0; font-size: 13px; color: var(--c2c-primary); text-decoration: none; font-weight: 600; }

/* 属性 */
.detail-attrs {
  background: var(--c2c-bg-soft); border-radius: 10px; padding: 12px 16px;
  display: grid; grid-template-columns: 1fr 1fr; gap: 10px;
  margin-bottom: 18px;
}
.attr-item { display: flex; flex-direction: column; gap: 2px; }
.attr-label { font-size: 12px; color: var(--c2c-text-muted); }
.attr-val { font-size: 14px; font-weight: 500; color: var(--c2c-text); }

/* 操作按钮 */
.detail-actions { display: flex; gap: 10px; margin-bottom: 14px; }
.action-buy {
  flex: 1; height: 48px; border: none;
  background: linear-gradient(135deg, var(--c2c-primary), var(--c2c-primary-light));
  color: var(--c2c-on-primary); font-size: 16px; font-weight: 700;
  border-radius: 24px; cursor: pointer;
  transition: all 0.2s;
}
.action-buy:hover { filter: brightness(0.95); }
.action-chat {
  height: 48px; border: 2px solid var(--c2c-primary); background: var(--c2c-primary-soft);
  color: var(--c2c-primary); font-size: 14px; font-weight: 600;
  padding: 0 18px; border-radius: 24px; cursor: pointer;
  display: flex; align-items: center; gap: 6px;
  transition: background 0.15s, color 0.15s;
}
.action-chat:hover { background: var(--c2c-primary); color: var(--c2c-on-primary); }
.action-fav {
  width: 48px; height: 48px; border: 2px solid var(--c2c-border);
  background: var(--c2c-surface); border-radius: 24px; cursor: pointer;
  display: flex; align-items: center; justify-content: center;
  transition: all 0.2s; color: var(--c2c-text-muted);
}
.action-fav:hover { border-color: var(--c2c-primary); background: var(--c2c-primary-soft); }
.action-fav.favorited { border-color: var(--c2c-primary); color: var(--c2c-primary); background: var(--c2c-primary-soft); }

/* 举报入口：低调的次要操作，悬停才显出警示色，避免抢主按钮视觉 */
.report-entry { margin: -4px 0 16px; display: flex; justify-content: flex-end; }
.report-link {
  display: inline-flex; align-items: center; gap: 5px;
  padding: 5px 10px; border: 1px solid transparent; border-radius: 8px;
  background: transparent; color: var(--c2c-text-muted);
  font-size: 12px; line-height: 1.4; font-family: inherit; cursor: pointer;
  transition: color 0.18s, background 0.18s, border-color 0.18s;
}
.report-flag { font-size: 12px; line-height: 1; }
.report-link:hover {
  color: var(--c2c-danger);
  background: rgba(229, 72, 77, 0.10);
  border-color: rgba(229, 72, 77, 0.24);
}
.report-link:focus-visible { outline: 2px solid var(--c2c-primary); outline-offset: 2px; }
.banned-card {
  display: flex; align-items: center; justify-content: space-between; gap: 12px;
  background: var(--c2c-primary-softer); border: 1px solid var(--c2c-primary-border); border-radius: 12px;
  padding: 14px 18px; margin-bottom: 18px;
}
.banned-tip strong { color: var(--c2c-danger); font-size: 14px; display: block; margin-bottom: 4px; }
.banned-tip p { margin: 0; font-size: 13px; color: var(--c2c-text-secondary); line-height: 1.6; }
.banned-tip .banned-reason { color: var(--c2c-danger); font-weight: 600; }

/* 卖家卡片：浅灰底横条，右侧"进入主页" */
.seller-card {
  background: var(--c2c-bg-soft); border-radius: 10px;
  padding: 12px 16px; margin-bottom: 18px;
}
.seller-link { display: flex; align-items: center; gap: 12px; text-decoration: none; }
.seller-info { flex: 1; min-width: 0; }
.seller-info strong { font-size: 15px; color: var(--c2c-text); display: block; }
.seller-rep { display: flex; align-items: center; gap: 6px; margin-top: 2px; }
.seller-rep span { font-size: 13px; color: var(--c2c-primary); font-weight: 600; }
.seller-enter { flex-shrink: 0; font-size: 13px; color: var(--c2c-primary); font-weight: 600; }

/* 描述 / 评论：分区白卡 */
.detail-section { margin-bottom: 16px; }
.section-title {
  font-size: 17px; font-weight: 700; color: var(--c2c-text);
  margin-bottom: 12px; display: flex; align-items: center; gap: 8px;
}
.section-title::before { content: ''; width: 4px; height: 16px; border-radius: 2px; background: var(--c2c-primary); }
.desc-content {
  background: var(--c2c-surface); border-radius: 14px; padding: 20px 24px;
  font-size: 15px; line-height: 1.8;
  color: var(--c2c-text-secondary); white-space: pre-wrap;
}
html.dark .desc-content, html.dark .comment-box { background: var(--c2c-surface); }
.desc-content.empty { color: var(--c2c-text-muted); text-align: center; padding: 40px; }

/* 评论区 */
.comment-box { background: var(--c2c-surface); border-radius: 14px; padding: 20px 24px; }
.comment-input { margin-bottom: 20px; }
.comment-input-actions { text-align: right; margin-top: 10px; }
.comment-login-tip { text-align: center; padding: 24px; color: var(--c2c-text-muted); font-size: 14px; }
.comment-login-tip a { color: var(--c2c-primary); font-weight: 600; }
.comment-list { display: flex; flex-direction: column; gap: 20px; }
.comment-item { display: flex; gap: 12px; }
/* 子评论（回复）：缩进 + 浅底，挂在父评论下方 */
.comment-item.is-reply {
  margin-left: 48px;
  padding: 10px 12px;
  background: var(--c2c-bg-soft);
  border-radius: 12px;
}
.comment-item.is-reply .reply-to {
  font-size: 12px;
  color: var(--c2c-primary, var(--c2c-primary));
  margin-left: 6px;
}
.comment-body { flex: 1; min-width: 0; }
.comment-meta { display: flex; align-items: center; gap: 8px; flex-wrap: wrap; }
.comment-meta strong { font-size: 14px; color: var(--c2c-text); }
.comment-time { font-size: 12px; color: var(--c2c-text-muted); }
.comment-ops { margin-left: auto; }
.comment-content { font-size: 14px; color: var(--c2c-text); line-height: 1.7; margin-top: 4px; word-break: break-word; }
.comment-reply { margin-top: 10px; padding-top: 12px; border-top: 1px dashed var(--c2c-line-soft); }
.comment-reply-actions { text-align: right; margin-top: 8px; }
.comment-empty { text-align: center; color: var(--c2c-text-muted); padding: 32px; font-size: 14px; }

/* 猜你喜欢：复用通用商品卡片（.product-grid） */
@media (max-width: 480px) {
  .comment-box { padding: 16px; }
}
</style>
