<template>
  <div class="page-container profile-page">
    <div class="pf-layout">
      <!-- 左侧菜单（闲鱼「我的闲鱼」） -->
      <aside class="pf-side">
        <button :class="['side-item', { active: !sidePane }]" @click="sidePane = null">
          <el-icon><User /></el-icon><span>我的集市</span>
        </button>
        <a class="side-item" :class="{ active: sidePane?.key === 'chat' }" @click="openSide('chat')">
          <el-icon><ChatDotRound /></el-icon><span>我的消息</span>
        </a>
        <div class="side-group">
          <button class="side-item side-toggle" @click="openTrade = !openTrade" :aria-expanded="openTrade">
            <el-icon><Tickets /></el-icon><span>我的交易</span>
            <el-icon class="side-caret" :class="{ open: openTrade }"><ArrowRight /></el-icon>
          </button>
          <div v-show="openTrade" class="side-sub">
            <a :class="{ active: !sidePane && tab === 'goods' }" @click="sidePane = null; tab = 'goods'">我发布的</a>
            <a :class="{ active: sidePane?.key === 'order' && sidePane.props?.tab === 'sell' }" @click="openSide('order', { tab: 'sell' })">我卖出的</a>
            <a :class="{ active: sidePane?.key === 'order' && sidePane.props?.tab === 'buy' }" @click="openSide('order', { tab: 'buy' })">我买到的</a>
          </div>
        </div>
        <a class="side-item" :class="{ active: sidePane?.key === 'favorite' }" @click="openSide('favorite')">
          <el-icon><Star /></el-icon><span>我的收藏</span>
        </a>
        <a class="side-item" :class="{ active: sidePane?.key === 'wallet' }" @click="openSide('wallet')">
          <el-icon><Wallet /></el-icon><span>我的钱包</span>
        </a>
        <div class="side-group">
          <button class="side-item side-toggle" @click="openAccount = !openAccount" :aria-expanded="openAccount">
            <el-icon><Setting /></el-icon><span>账户设置</span>
            <el-icon class="side-caret" :class="{ open: openAccount }"><ArrowRight /></el-icon>
          </button>
          <div v-show="openAccount" class="side-sub">
            <a :class="{ active: sidePane?.key === 'profileEdit' }" @click="openSide('profileEdit')">个人资料</a>
            <a :class="{ active: sidePane?.key === 'address' }" @click="openSide('address')">收货地址</a>
            <a :class="{ active: sidePane?.key === 'coupon' }" @click="openSide('coupon')">优惠券</a>
          </div>
        </div>
        <div class="side-more">
          <a class="side-item" :class="{ active: sidePane?.key === 'intent' }" @click="openSide('intent')"><el-icon><Pointer /></el-icon><span>我的意向</span></a>
          <a class="side-item" :class="{ active: sidePane?.key === 'browseHistory' }" @click="openSide('browseHistory')"><el-icon><Clock /></el-icon><span>浏览历史</span></a>
          <a class="side-item" :class="{ active: sidePane?.key === 'report' }" @click="openSide('report')"><el-icon><Flag /></el-icon><span>我的举报</span></a>
          <a class="side-item" :class="{ active: sidePane?.key === 'appeal' }" @click="openSide('appeal')"><el-icon><RefreshLeft /></el-icon><span>整改申诉</span></a>
          <a v-if="store.userInfo?.role === 2" class="side-item" :class="{ active: sidePane?.key === 'review' }" @click="openSide('review')"><el-icon><Checked /></el-icon><span>审核工作台</span></a>
        </div>
      </aside>

      <!-- 右侧主页 -->
      <section class="pf-main">
        <!-- 头像区：右侧装饰底纹 + 头像 / 昵称 / 数据 + 编辑资料 -->
        <header class="pf-head">
          <div class="pf-deco" aria-hidden="true">
            <span class="deco-blob b1"></span><span class="deco-blob b2"></span><span class="deco-blob b3"></span>
            <span class="deco-emoji">🌾</span><span class="deco-emoji e2">🛍️</span>
          </div>
          <div class="pf-id">
            <el-avatar :size="84" :src="store.userInfo?.avatarUrl || undefined" class="pf-avatar">{{ store.userInfo?.nickname?.charAt(0) || 'U' }}</el-avatar>
            <div class="pf-text">
              <div class="pf-name-row">
                <h2>{{ store.userInfo?.nickname || '未设置昵称' }}</h2>
                <span class="pf-badge">{{ badgeText }}</span>
              </div>
              <div class="pf-stats">
                <span>信誉 {{ store.userInfo?.reputationScore || '5.0' }}</span><i></i>
                <span>{{ total }} 件在售</span><i></i>
                <span>{{ eco ? eco.dealCount : 0 }} 次成交</span>
              </div>
              <p class="pf-bio" v-if="store.userInfo?.bio">{{ store.userInfo.bio }}</p>
            </div>
          </div>
          <router-link to="/profile/edit" class="pf-edit">编辑资料</router-link>
        </header>

        <!-- 左侧菜单点开的二级页：直接在本页右侧展开（不弹抽屉），标题栏可返回 -->
        <div v-if="sidePane" class="pf-embed">
          <div class="pf-embed-head">
            <button type="button" class="pf-embed-back" @click="sidePane = null" aria-label="返回个人主页"><el-icon><ArrowLeft /></el-icon></button>
            <span class="pf-embed-title">{{ sidePane.title }}</span>
            <router-link :to="sidePane.path" class="pf-embed-more">展开为整页<el-icon><ArrowRight /></el-icon></router-link>
          </div>
          <div class="pf-embed-body"><component :is="sidePane.comp" v-bind="sidePane.props || {}" /></div>
        </div>

        <!-- 标签：宝贝 / 信用及评价 -->
        <nav v-if="!sidePane" class="pf-tabs" role="tablist">
          <button role="tab" :aria-selected="tab === 'goods'" :class="['pf-tab', { active: tab === 'goods' }]" @click="tab = 'goods'">宝贝</button>
          <button role="tab" :aria-selected="tab === 'ratings'" :class="['pf-tab', { active: tab === 'ratings' }]" @click="switchRatings">
            信用及评价 <em v-if="ratingTotal">{{ ratingTotal }}</em>
          </button>
        </nav>

        <!-- 宝贝 -->
        <div v-show="!sidePane && tab === 'goods'" class="pf-pane">
          <div class="pane-head">
            <span class="pane-title">我发布的</span>
            <router-link to="/publish" class="pane-more">＋ 发布闲置</router-link>
          </div>
          <div v-loading="loading" class="goods-list">
            <div v-for="p in list" :key="p.id" class="goods-row">
              <router-link :to="`/product/${p.id}`" class="goods-cover-wrap">
                <product-cover :src="coverOf(p)" :title="p.title" class="goods-cover" />
              </router-link>
              <div class="goods-main">
                <router-link :to="`/product/${p.id}`" class="goods-title">{{ p.title }}</router-link>
                <div class="goods-meta">
                  <span class="goods-price">¥{{ p.price }}</span>
                  <el-tag size="small" :type="statusType(p.status)" effect="plain">{{ p.statusText }}</el-tag>
                  <span class="goods-views">{{ p.viewCount || 0 }} 浏览</span>
                </div>
                <div v-if="p.status === 5" class="banned-reason">
                  <span class="banned-label">整改原因：</span>{{ p.reviewReason || '商品违规下架，请整改后提交申诉' }}
                </div>
              </div>
              <div class="goods-ops">
                <el-button v-if="p.status === 1" size="small" plain @click="offShelf(p)">下架</el-button>
                <el-button v-else-if="p.status === 4" size="small" type="primary" plain @click="relist(p)">重新上架</el-button>
                <el-button v-else-if="p.status === 5" size="small" type="danger" plain @click="openAppeal(p)">整改申诉</el-button>
                <el-button v-else size="small" plain @click="view(p)">查看</el-button>
              </div>
            </div>
            <div v-if="!loading && !list.length" class="pane-empty">
              <div class="empty-emoji">🛍️</div>
              <p>还没有发布闲置</p>
              <router-link to="/publish"><el-button type="primary" round>去发布</el-button></router-link>
            </div>
          </div>
          <div v-if="total > 10" class="pager">
            <el-pagination layout="prev,pager,next" :total="total" :page-size="size" v-model:current-page="page" @change="load" />
          </div>

          <!-- 环保贡献 -->
          <div v-if="eco" class="eco-card">
            <div class="eco-head">
              <h3>我的环保贡献</h3>
              <span class="eco-slogan">每一次闲置流转，都在为地球减碳</span>
            </div>
            <div class="eco-grid">
              <div class="eco-item"><div class="eco-num">{{ eco.dealCount }}</div><div class="eco-label">成交笔数</div></div>
              <div class="eco-item"><div class="eco-num orange">¥{{ eco.saveMoney }}</div><div class="eco-label">累计省钱</div></div>
              <div class="eco-item"><div class="eco-num green">{{ eco.carbonReduceKg }}</div><div class="eco-label">减排量 (kg CO₂e)</div></div>
              <div class="eco-item"><div class="eco-num blue">{{ eco.treeEquivalent }}</div><div class="eco-label">相当于植树 (棵)</div></div>
            </div>
            <p class="eco-note">减排量为平台估算口径（按商品分类系数），数据来自真实成交</p>
          </div>
        </div>

        <!-- 信用及评价 -->
        <div v-show="!sidePane && tab === 'ratings'" class="pf-pane">
          <div v-loading="ratingLoading" class="rating-list">
            <div v-for="r in ratings" :key="r.id" class="rating-row">
              <el-avatar :size="40" class="rating-avatar">{{ r.role === 1 ? '买' : '卖' }}</el-avatar>
              <div class="rating-body">
                <div class="rating-meta">
                  <strong>{{ r.role === 1 ? '来自买家' : '来自卖家' }}</strong>
                  <el-rate :model-value="Number(r.score || 5)" disabled size="small" />
                  <span class="rating-time">{{ fmtTime(r.createdAt) }}</span>
                </div>
                <p class="rating-text" v-if="r.comment">{{ r.comment }}</p>
                <div class="rating-tags" v-if="r.tags">
                  <span v-for="t in String(r.tags).split(/[,，]/).filter(Boolean)" :key="t">{{ t }}</span>
                </div>
              </div>
            </div>
            <div v-if="!ratingLoading && !ratings.length" class="pane-empty">
              <div class="empty-emoji">⭐</div>
              <p>还没有收到评价</p>
            </div>
          </div>
          <div v-if="ratingTotal > 20" class="pager">
            <el-pagination layout="prev,pager,next" :total="ratingTotal" :page-size="20" v-model:current-page="ratingPage" @change="loadRatings" />
          </div>
        </div>
      </section>
    </div>

    <!-- 右侧悬浮工具条已改为全局组件 SideToolbar（挂在 App.vue），此处不再单独渲染 -->

    <!-- 整改申诉弹窗 -->
    <el-dialog v-model="appealDialog" title="整改申诉" width="440px">
      <p style="font-size:13px;color:var(--c2c-text-muted);margin:0 0 16px">说明你的整改情况，审核通过后商品恢复上架。同一商品最多申诉 3 次。</p>
      <el-form label-position="top">
        <el-form-item label="整改说明">
          <el-input v-model="appealReason" type="textarea" :rows="4" maxlength="1000" placeholder="说明整改措施，例如：已更换违规图片 / 已删除夸大描述…" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="appealDialog = false">取消</el-button>
        <el-button type="danger" :loading="appealing" @click="submitAppeal">提交申诉</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, defineAsyncComponent, provide } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { useUserStore } from '@/stores/userStore'
import { getMyPublished, offShelfProduct, updateStatus } from '@/api/product'
import { createAppeal } from '@/api/review'
import { getMyEcoStats } from '@/api/eco'
import { getUserRatings } from '@/api/rating'
import { QUICK_DRAWER_REGISTRY } from '@/composables/useQuickDrawer'
import { ElMessage, ElMessageBox } from 'element-plus'

const store = useUserStore()
const router = useRouter()
const route = useRoute()

// 左侧菜单展开态（交易默认展开，设置默认收起）
const openTrade = ref(true)
const openAccount = ref(false)
const tab = ref('goods')

// 左侧菜单的二级页直接在本页右侧展开（而不是弹抽屉），标题栏可返回或"展开为整页"
provide('c2c-embedded', true) // 嵌入的列表页据此隐藏自带的返回栏
const sidePane = ref(null)
const openSide = (key, props) => {
  const meta = QUICK_DRAWER_REGISTRY[key]
  if (!meta) return
  sidePane.value = { key, title: meta.title, path: meta.path, comp: defineAsyncComponent(meta.component), props }
  tab.value = 'goods'
  // 子项所属分组自动展开，避免高亮项藏在折叠里
  if (key === 'order') openTrade.value = true
  if (['profileEdit', 'address', 'coupon'].includes(key)) openAccount.value = true
}

// 信誉标签：按信誉分给口径
const badgeText = computed(() => {
  const s = Number(store.userInfo?.reputationScore || 5)
  return s >= 4.8 ? '信誉优秀' : s >= 4.5 ? '信誉良好' : '信誉一般'
})


// 环保贡献
const eco = ref(null)

// 我的商品
const list = ref([])
const total = ref(0)
const page = ref(1)
const size = ref(10)
const loading = ref(false)
const appealDialog = ref(false)
const appealReason = ref('')
const appealing = ref(false)
const appealTarget = ref(null)

const statusType = (s) => ({ 1: 'success', 2: 'warning', 3: 'info', 4: 'info', 5: 'danger' }[s] || 'info')
const coverOf = (p) => { const c = (p.images || []).find(i => i.isCover) || (p.images || [])[0]; return c?.thumbUrl || c?.url || '' }

const load = async () => {
  loading.value = true
  try {
    const res = await getMyPublished({ page: page.value, size: size.value })
    list.value = res.records || []
    total.value = res.total || 0
  } catch (e) { /* 拦截器已提示 */ } finally { loading.value = false }
}

// 信用及评价（role 1 = 买家评卖家，2 = 卖家评买家）
const ratings = ref([])
const ratingTotal = ref(0)
const ratingPage = ref(1)
const ratingLoading = ref(false)
const loadRatings = async () => {
  if (!store.userInfo?.id) return
  ratingLoading.value = true
  try {
    const res = await getUserRatings(store.userInfo.id, { page: ratingPage.value, size: 20 })
    ratings.value = res?.records || []
    ratingTotal.value = res?.total || 0
  } catch (e) { ratings.value = [] } finally { ratingLoading.value = false }
}
const switchRatings = () => {
  tab.value = 'ratings'
  if (!ratings.value.length) loadRatings()
}
const fmtTime = (t) => (t ? String(t).replace('T', ' ').slice(0, 16) : '')

const view = (p) => router.push(`/product/${p.id}`)

// 在售 → 下架
const offShelf = async (p) => {
  try {
    await ElMessageBox.confirm(`确认下架「${p.title}」？下架后买家将无法购买。`, '下架商品', { type: 'warning' })
  } catch (e) { return }
  try {
    await offShelfProduct(p.id)
    ElMessage.success('已下架')
    load()
  } catch (e) { /* 拦截器已提示 */ }
}

// 已下架 → 重新上架
const relist = async (p) => {
  try {
    await updateStatus(p.id, 1)
    ElMessage.success('已重新上架')
    load()
  } catch (e) { /* 拦截器已提示 */ }
}

// 违规下架 → 整改申诉
const openAppeal = (p) => {
  appealTarget.value = p
  appealReason.value = ''
  appealDialog.value = true
}
const submitAppeal = async () => {
  if (!appealReason.value.trim()) return ElMessage.warning('请填写整改说明')
  appealing.value = true
  try {
    await createAppeal({ productId: appealTarget.value.id, appealReason: appealReason.value.trim() })
    ElMessage.success('申诉已提交，等待审核')
    appealDialog.value = false
    load()
  } catch (e) { /* 拦截器已提示 */ } finally { appealing.value = false }
}

onMounted(async () => {
  await store.fetchProfile()
  load()
  getMyEcoStats().then(r => { eco.value = r || null }).catch(() => { eco.value = null })
  // 从顶栏 / 抽屉「展开」进入：/profile?view=favorite&tab=sell 直接定位到对应面板
  const v = route.query.view
  if (v && QUICK_DRAWER_REGISTRY[v]) openSide(v, route.query.tab ? { tab: route.query.tab } : undefined)
})
</script>

<style scoped>
.pf-layout { display: grid; grid-template-columns: 232px minmax(0, 1fr); gap: 12px; align-items: start; }

/* ===== 左侧菜单 ===== */
.pf-side {
  background: var(--c2c-surface); border-radius: 14px; padding: 10px;
  display: flex; flex-direction: column; gap: 2px;
  position: sticky; top: 72px;
}
html.dark .pf-side, html.dark .pf-main, html.dark .eco-card { background: var(--c2c-surface); }
.side-item {
  display: flex; align-items: center; gap: 10px; width: 100%;
  padding: 11px 14px; border-radius: 10px; border: none; background: transparent;
  font-size: 15px; font-weight: 500; color: var(--c2c-text); text-decoration: none;
  cursor: pointer; transition: background 0.15s, color 0.15s; text-align: left;
}
.side-item .el-icon { font-size: 18px; color: var(--c2c-text); }
.side-item:hover { background: var(--c2c-bg-soft); color: inherit; }
.side-item.active { background: var(--c2c-bg-soft); font-weight: 700; }
.side-toggle .side-caret { margin-left: auto; font-size: 12px; color: var(--c2c-text-muted); transition: transform 0.2s; }
.side-toggle .side-caret.open { transform: rotate(90deg); }
.side-sub { display: flex; flex-direction: column; padding: 2px 0 6px 42px; }
.side-sub a { padding: 8px 0; font-size: 14px; color: var(--c2c-text-secondary); text-decoration: none; cursor: pointer; }
.side-sub a:hover, .side-sub a.active { color: var(--c2c-primary); }
.side-group + .side-item, .side-group + .side-group, .side-more { margin-top: 6px; }
.side-more { padding-top: 8px; border-top: 1px solid var(--c2c-line-soft); display: flex; flex-direction: column; gap: 2px; }
.side-more .side-item { font-size: 14px; padding: 9px 14px; }

/* ===== 右侧主页 ===== */
.pf-main { background: var(--c2c-surface); border-radius: 14px; min-width: 0; overflow: hidden; }
.pf-head {
  position: relative; display: flex; align-items: center; gap: 16px;
  padding: 36px 28px 28px; overflow: hidden;
  background: linear-gradient(90deg, var(--c2c-surface) 0%, var(--c2c-primary-softer) 60%, var(--c2c-primary-soft) 100%);
}
html.dark .pf-head { background: linear-gradient(90deg, var(--c2c-surface) 0%, var(--c2c-primary-soft) 100%); }
.pf-deco { position: absolute; right: 0; top: 0; bottom: 0; width: 46%; pointer-events: none; }
.deco-blob { position: absolute; border-radius: 50%; filter: blur(2px); opacity: 0.55; }
.deco-blob.b1 { width: 220px; height: 220px; right: -40px; top: -90px; background: var(--c2c-primary-border); }
.deco-blob.b2 { width: 160px; height: 160px; right: 180px; bottom: -70px; background: var(--c2c-primary-soft); }
.deco-blob.b3 { width: 60px; height: 60px; right: 220px; top: 20px; background: var(--c2c-primary-border); opacity: 0.5; }
.deco-emoji { position: absolute; right: 70px; top: 30px; font-size: 72px; transform: rotate(-8deg); opacity: 0.9; }
.deco-emoji.e2 { right: 210px; top: 90px; font-size: 44px; transform: rotate(10deg); opacity: 0.7; }
.pf-id { position: relative; display: flex; align-items: center; gap: 18px; min-width: 0; }
.pf-avatar { background: linear-gradient(135deg, var(--c2c-primary), var(--c2c-primary-light)); color: var(--c2c-on-primary); font-size: 34px; font-weight: 700; flex-shrink: 0; box-shadow: 0 0 0 4px var(--c2c-surface); }
.pf-text { min-width: 0; }
.pf-name-row { display: flex; align-items: center; gap: 10px; }
.pf-name-row h2 { font-size: 22px; font-weight: 700; color: var(--c2c-text); margin: 0; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.pf-badge { flex-shrink: 0; font-size: 12px; font-weight: 700; color: var(--c2c-on-primary); background: var(--c2c-primary); padding: 3px 8px; border-radius: 4px; }
.pf-stats { display: flex; align-items: center; gap: 10px; margin-top: 8px; font-size: 13px; color: var(--c2c-text-secondary); }
.pf-stats i { width: 1px; height: 12px; background: var(--c2c-border); }
.pf-bio { margin: 6px 0 0; font-size: 13px; color: var(--c2c-text-muted); overflow: hidden; text-overflow: ellipsis; white-space: nowrap; max-width: 520px; }
.pf-edit {
  position: relative; margin-left: auto; flex-shrink: 0;
  background: var(--c2c-primary); color: var(--c2c-on-primary); font-size: 14px; font-weight: 600;
  padding: 10px 20px; border-radius: 22px; text-decoration: none; transition: opacity 0.15s;
}
html.dark .pf-edit { background: var(--c2c-primary); color: var(--c2c-on-primary); }
.pf-edit:hover { opacity: 0.85; color: var(--c2c-on-primary); }

/* 标签栏 */
.pf-tabs { display: flex; gap: 28px; padding: 0 28px; border-bottom: 1px solid var(--c2c-line-soft); }
.pf-tab {
  position: relative; padding: 14px 2px 12px; border: none; background: transparent;
  font-size: 16px; font-weight: 500; color: var(--c2c-text-secondary); cursor: pointer; transition: color 0.15s;
}
.pf-tab:hover { color: var(--c2c-text); }
.pf-tab.active { color: var(--c2c-text); font-weight: 700; }
.pf-tab.active::after { content: ''; position: absolute; left: 50%; transform: translateX(-50%); bottom: -1px; width: 28px; height: 4px; border-radius: 3px; background: var(--c2c-primary); }
.pf-tab em { font-style: normal; font-size: 12px; color: var(--c2c-text-muted); margin-left: 2px; }

.pf-pane { padding: 16px 28px 24px; }
.pane-head { display: flex; justify-content: space-between; align-items: center; margin-bottom: 12px; }
.pane-title { font-size: 14px; font-weight: 600; color: var(--c2c-text); }
.pane-more { font-size: 13px; color: var(--c2c-primary); text-decoration: none; font-weight: 600; }
.pane-empty { text-align: center; padding: 48px 0 36px; color: var(--c2c-text-muted); font-size: 14px; display: flex; flex-direction: column; align-items: center; gap: 10px; }
.empty-emoji { font-size: 56px; opacity: 0.85; }

/* 宝贝行 */
.goods-list { display: flex; flex-direction: column; min-height: 120px; }
.goods-row {
  display: flex; align-items: center; gap: 14px; padding: 12px 0;
  border-bottom: 1px solid var(--c2c-line-soft);
}
.goods-row:last-child { border-bottom: none; }
.goods-cover-wrap { flex-shrink: 0; }
.goods-cover { width: 88px; height: 88px; border-radius: 8px; display: block; }
.goods-main { flex: 1; min-width: 0; }
.goods-title { display: block; font-size: 15px; font-weight: 500; color: var(--c2c-text); text-decoration: none; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.goods-title:hover { color: var(--c2c-primary); }
.goods-meta { display: flex; align-items: center; gap: 10px; margin-top: 8px; flex-wrap: wrap; }
.goods-price { font-size: 18px; font-weight: 800; color: var(--c2c-price); }
.goods-views { font-size: 12px; color: var(--c2c-text-muted); }
.banned-reason {
  margin-top: 6px; padding: 6px 10px; border-radius: 6px;
  background: #fdf0f0; font-size: 12px; line-height: 1.6; color: #c0392b;
}
.banned-label { font-weight: 700; }
.goods-ops { flex-shrink: 0; display: flex; gap: 6px; }
.pager { display: flex; justify-content: center; margin-top: 14px; }

/* 评价 */
.rating-list { display: flex; flex-direction: column; }
.rating-row { display: flex; gap: 12px; padding: 16px 0; border-bottom: 1px solid var(--c2c-line-soft); }
.rating-row:last-child { border-bottom: none; }
.rating-avatar { background: var(--c2c-primary-soft); color: var(--c2c-primary); font-weight: 700; flex-shrink: 0; }
.rating-body { flex: 1; min-width: 0; }
.rating-meta { display: flex; align-items: center; gap: 10px; flex-wrap: wrap; }
.rating-meta strong { font-size: 14px; color: var(--c2c-text); }
.rating-time { font-size: 12px; color: var(--c2c-text-muted); }
.rating-text { margin: 6px 0 0; font-size: 14px; line-height: 1.7; color: var(--c2c-text-secondary); }
.rating-tags { display: flex; gap: 6px; flex-wrap: wrap; margin-top: 8px; }
.rating-tags span { font-size: 12px; color: var(--c2c-primary); background: var(--c2c-primary-soft); padding: 2px 8px; border-radius: 4px; }

/* 环保贡献 */
.eco-card {
  background: linear-gradient(135deg, var(--c2c-primary-softer), var(--c2c-surface-soft));
  border: 1px solid var(--c2c-line-soft); border-radius: 12px;
  padding: 18px 20px; margin-top: 20px;
}
.eco-head { display: flex; align-items: center; justify-content: space-between; flex-wrap: wrap; gap: 6px; margin-bottom: 12px; }
.eco-head h3 { margin: 0; font-size: 15px; font-weight: 700; color: var(--c2c-text); }
.eco-slogan { font-size: 12px; color: var(--c2c-text-muted); }
.eco-grid { display: grid; grid-template-columns: repeat(4, 1fr); gap: 10px; }
.eco-item { background: var(--c2c-surface); border-radius: 10px; padding: 14px 8px; text-align: center; }
.eco-num { font-size: 22px; font-weight: 800; color: var(--c2c-text); }
.eco-num.orange, .eco-num.green, .eco-num.blue { color: var(--c2c-text); }
.eco-label { font-size: 12px; color: var(--c2c-text-secondary); margin-top: 4px; }
.eco-note { margin: 10px 0 0; font-size: 11px; color: var(--c2c-text-muted); }

/* 右侧悬浮工具条已抽成全局组件 SideToolbar.vue */

/* 本页内嵌二级列表（收藏 / 订单 / 意向…） */
.pf-embed { padding: 4px 0 20px; }
.pf-embed-head { display: flex; align-items: center; gap: 10px; padding: 10px 24px 8px; border-bottom: 1px solid var(--c2c-line-soft); }
.pf-embed-back { width: 30px; height: 30px; border: none; border-radius: 50%; background: var(--c2c-bg-soft); color: var(--c2c-text); cursor: pointer; display: flex; align-items: center; justify-content: center; }
.pf-embed-back:hover { background: var(--c2c-primary-soft); color: var(--c2c-primary); }
.pf-embed-title { font-size: 15px; font-weight: 600; color: var(--c2c-text); }
.pf-embed-more { margin-left: auto; display: flex; align-items: center; gap: 2px; font-size: 13px; color: var(--c2c-primary); text-decoration: none; }
.pf-embed-body .page-container { max-width: none !important; margin: 0; padding: 16px 24px 0; }
.side-item.active { background: var(--c2c-primary-soft); color: var(--c2c-primary); }

/* 响应式 */
@media (max-width: 900px) {
  .pf-layout { grid-template-columns: 1fr; }
  .pf-side { position: static; flex-direction: row; flex-wrap: nowrap; overflow-x: auto; padding: 8px; gap: 4px; }
  .side-item { width: auto; white-space: nowrap; padding: 8px 12px; font-size: 14px; }
  .side-group { display: none; }
  .side-more { margin: 0; padding: 0; border: none; flex-direction: row; }
  .side-more .side-item { padding: 8px 12px; }
  .pf-head { padding: 20px 16px; }
  .pf-edit { position: absolute; right: 16px; bottom: 14px; padding: 8px 16px; font-size: 13px; }
  .pf-deco { opacity: 0.5; }
  .pf-tabs { padding: 0 16px; }
  .pf-pane { padding: 12px 16px 20px; }
}
@media (max-width: 480px) {
  .pf-avatar { width: 64px !important; height: 64px !important; font-size: 26px; }
  .pf-name-row h2 { font-size: 18px; }
  .deco-emoji { display: none; }
  .pf-stats { font-size: 12px; gap: 8px; }
  .goods-cover { width: 72px; height: 72px; }
  .goods-ops { flex-direction: column; align-items: stretch; }
  .goods-ops .el-button { margin-left: 0; }
  .eco-grid { grid-template-columns: repeat(2, 1fr); }
}
</style>
