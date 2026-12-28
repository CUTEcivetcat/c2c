<template>
  <div>
    <!-- 确认下单（从商品页点「立即购买」进入，route.query.productId 存在） -->
    <div v-if="checkoutProduct" class="page-container order-detail fade-in-up" style="max-width:960px">
      <page-back-bar title="确认订单" />

      <div class="info-card">
        <div style="display:flex;gap:16px;align-items:flex-start">
          <product-cover :src="checkoutProduct.images?.[0]?.url" :title="checkoutProduct.title" class="checkout-img" />
          <div style="flex:1">
            <div class="checkout-title">{{ checkoutProduct.title }}</div>
            <div class="price-highlight" style="margin:8px 0">¥{{ checkoutProduct.price }}</div>
            <div style="font-size:13px;color:var(--c2c-text-muted)">{{ checkoutProduct.conditionText }}</div>
          </div>
        </div>
      </div>

      <div class="info-card">
        <div class="section-title">选择收货地址</div>
        <div v-if="addresses.length">
          <div v-for="a in addresses" :key="a.id"
               class="address-option" :class="{ active: selectedAddressId === a.id }"
               @click="selectedAddressId = a.id">
            <div class="address-line">
              <strong>{{ a.receiverName }}</strong>&nbsp;<span>{{ a.phone }}</span>
              <el-tag v-if="a.isDefault === 1" type="success" size="small" style="margin-left:8px">默认</el-tag>
            </div>
            <div class="address-line sub">{{ a.province }}{{ a.city }}{{ a.district }} {{ a.detail }}</div>
          </div>
        </div>
        <div v-else style="padding:8px 0;font-size:13px;color:#909399">
          还没有收货地址，<router-link to="/address" style="color:var(--c2c-primary)">去添加 →</router-link>
        </div>
      </div>

      <!-- 选择优惠券 -->
      <div class="info-card" v-if="myCoupons.length">
        <div class="section-title">优惠券</div>
        <div class="coupon-option" :class="{ active: selectedCouponId === null }" @click="selectNoCoupon">
          <span class="coupon-option-label">不使用优惠券</span>
        </div>
        <div v-for="c in myCoupons" :key="c.userCouponId"
             class="coupon-option" :class="{ active: selectedCouponId === c.userCouponId }"
             @click="selectCoupon(c)">
          <div class="coupon-option-main">
            <span class="coupon-face-mini">{{ couponFaceText(c) }}</span>
            <span class="coupon-option-name">{{ c.name }}</span>
            <span class="coupon-option-threshold">{{ couponThresholdText(c) }}</span>
            <span class="coupon-option-cat">{{ couponCategoryText(c) }}</span>
          </div>
          <el-icon v-if="selectedCouponId === c.userCouponId" class="check-icon"><Check /></el-icon>
        </div>
      </div>

      <!-- 金额汇总 -->
      <div class="info-card">
        <div class="info-row"><span class="info-label">商品金额</span><span class="info-value">¥{{ checkoutProduct.price }}</span></div>
        <div class="info-row"><span class="info-label">运费</span><span class="info-value">¥{{ checkoutProduct.freightAmount || 0 }}</span></div>
        <div class="info-row" v-if="discountAmount > 0">
          <span class="info-label">优惠券抵扣</span><span class="info-value" style="color:var(--c2c-primary)">-¥{{ discountAmount }}</span>
        </div>
        <div class="info-row"><span class="info-label">应付</span><span class="price-highlight">¥{{ payableAmount }}</span></div>
      </div>

      <div class="action-bar">
        <button class="btn-primary" :disabled="creating" @click="submitOrder">{{ creating ? '提交中…' : '确认下单' }}</button>
      </div>
    </div>

    <!-- 订单详情 -->
    <div v-else-if="order" class="page-container order-detail fade-in-up" style="max-width:960px">
      <page-back-bar title="订单详情" />

      <!-- 步骤条 -->
      <div class="steps-card">
        <el-steps :active="activeStep" align-center finish-status="success">
          <el-step title="待支付" />
          <el-step title="已支付" />
          <el-step title="已发货" />
          <el-step title="已收货" />
          <el-step title="已完成" />
        </el-steps>
      </div>

      <!-- 订单信息 -->
      <div class="info-card">
        <div class="info-row"><span class="info-label">订单号</span><span class="info-value">{{ order.orderNo }}</span></div>
        <div class="info-row"><span class="info-label">商品</span><span class="info-value">{{ order.productTitle }}</span></div>
        <div class="info-row"><span class="info-label">金额</span><span class="info-value price-highlight">¥{{ order.totalAmount }}</span></div>
        <div class="info-row"><span class="info-label">状态</span><el-tag :class="statusClass" size="large" effect="light">{{ statusMap[order.status] }}</el-tag></div>
        <div class="info-row" v-if="order.shipCompany"><span class="info-label">快递</span><span class="info-value">{{ order.shipCompany }} · {{ order.shipNo }}<el-tag v-if="order.shipType === 1" size="small" type="info" style="margin-left:8px">系统自动发货</el-tag></span></div>
        <div class="info-row" v-if="order.status === 1 && order.autoShipAt"><span class="info-label">发货时限</span><span class="info-value" style="font-weight:500;color:var(--c2c-text-muted);font-size:13px">{{ isSeller ? `请在 ${fmtTime(order.autoShipAt)} 前发货，超时系统将自动发货` : `卖家未及时发货时，系统将在 ${fmtTime(order.autoShipAt)} 自动发货` }}</span></div>
      </div>

      <!-- 物流轨迹（发货后展示） -->
      <div class="info-card" v-if="order.status >= 2 && trace.length">
        <div class="section-title">物流跟踪<span style="margin-left:10px;font-size:12px;color:var(--c2c-text-muted);font-weight:400">{{ order.shipCompany }} {{ order.shipNo }}</span></div>
        <el-timeline style="padding-left:4px;margin-top:8px">
          <el-timeline-item v-for="(node, i) in trace" :key="i" :timestamp="node.time" placement="top"
                            :type="i === trace.length - 1 ? 'primary' : ''" :hollow="i !== trace.length - 1">
            <div style="font-size:14px;font-weight:600;color:var(--c2c-text)">{{ node.status }}</div>
            <div style="font-size:12px;color:var(--c2c-text-muted);margin-top:2px">{{ node.desc }}</div>
          </el-timeline-item>
        </el-timeline>
      </div>

      <!-- 操作 -->
      <div class="action-bar">
        <button v-if="order.status===0" class="btn-primary" @click="doPay">确认支付 ¥{{ order.totalAmount }}</button>
        <button v-if="order.status===1 && isSeller" class="btn-primary" @click="openShip">{{ order.autoShipAt ? '去发货（也可等系统自动发货）' : '去发货' }}</button>
        <button v-if="order.status===2 && !isSeller" class="btn-success" @click="doReceive">确认收货</button>
        <button v-if="order.status===4 && !buyerRated" class="btn-outline" @click="$router.push(`/rating/${order.id}`)">去评价</button>
        <button v-if="order.status===0" class="btn-danger-text" @click="doCancel">取消订单</button>
      </div>

      <!-- 发货弹窗 -->
      <el-dialog v-model="showShip" title="填写发货信息" width="400px" center>
        <el-input v-model="shipCompany" placeholder="快递公司（如：顺丰速运）" size="large" style="margin-bottom:12px" />
        <el-input v-model="shipNo" placeholder="快递单号" size="large" />
        <div style="display:flex;align-items:center;gap:10px;margin-top:12px">
          <el-button size="small" plain @click="fillWaybill">🎲 一键生成运单</el-button>
          <span style="font-size:12px;color:var(--c2c-text-muted)">留空则由模拟物流自动生成</span>
        </div>
        <template #footer><el-button type="primary" size="large" @click="doShip" style="width:100%;border-radius:12px">确认发货</el-button></template>
      </el-dialog>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted, computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useUserStore } from '@/stores/userStore'
import { getOrderDetail, createOrder, payOrder, shipOrder, receiveOrder, cancelOrder, getOrderTrace, genWaybill } from '@/api/order'
import { getProductDetail } from '@/api/product'
import { getAddresses } from '@/api/user'
import { getMyCoupons, calcCoupon } from '@/api/coupon'
import { COUPON_TYPE_DISCOUNT, couponFaceText, couponThresholdText, couponCategoryText } from '@/utils/coupon'
import { ElMessage, ElMessageBox } from 'element-plus'

const route = useRoute()
const router = useRouter()
const store = useUserStore()

// ==================== 订单详情 ====================
const order = ref(null)
const showShip = ref(false)
const shipCompany = ref('')
const shipNo = ref('')
const statusMap = {0:'待支付',1:'已支付',2:'已发货',3:'已收货',4:'已完成',5:'已取消'}
const statusClass = computed(() => ({0:'status-pending',1:'status-paid',2:'status-shipped',3:'status-shipped',4:'status-completed',5:'status-cancelled'}[order.value?.status]))
const activeStep = computed(() => order.value?.status === 5 ? -1 : Math.min(order.value?.status || 0, 4))
const isSeller = computed(() => order.value?.sellerId === store.userInfo?.id)
const buyerRated = computed(() => !isSeller.value ? order.value?.buyerRated : order.value?.sellerRated)

// 模拟物流轨迹
const trace = ref([])
const loadTrace = async () => {
  if (!order.value || order.value.status < 2) { trace.value = []; return }
  try { trace.value = (await getOrderTrace(order.value.id)) || [] } catch { trace.value = [] }
}
const fmtTime = (t) => t ? String(t).replace('T', ' ').slice(0, 16) : ''
const openShip = () => { shipCompany.value = ''; shipNo.value = ''; showShip.value = true }
const fillWaybill = async () => {
  const w = await genWaybill(); shipCompany.value = w.shipCompany; shipNo.value = w.shipNo
}

// ==================== 确认下单 ====================
const checkoutProduct = ref(null)
const addresses = ref([])
const selectedAddressId = ref(null)
const creating = ref(false)

// ==================== 优惠券 ====================
const myCoupons = ref([])
const selectedCouponId = ref(null)
const calcDiscount = ref(0)
const calcPayable = ref(null)

// 订单金额 = 商品价 + 运费（抵扣前）
const orderAmount = computed(() => {
  if (!checkoutProduct.value) return 0
  return Number(checkoutProduct.value.price) + Number(checkoutProduct.value.freightAmount || 0)
})
const discountAmount = computed(() => selectedCouponId.value ? Number(calcDiscount.value || 0) : 0)
const payableAmount = computed(() =>
  selectedCouponId.value ? Number(calcPayable.value ?? orderAmount.value) : orderAmount.value)

const loadCoupons = async () => {
  try {
    myCoupons.value = (await getMyCoupons(0)) || []
  } catch (e) { myCoupons.value = [] }
}

const selectNoCoupon = () => {
  selectedCouponId.value = null
  calcDiscount.value = 0
  calcPayable.value = null
}

const selectCoupon = async (c) => {
  // 再次点击已选券 → 取消使用
  if (selectedCouponId.value === c.userCouponId) {
    selectedCouponId.value = null
    calcDiscount.value = 0
    calcPayable.value = null
    return
  }
  try {
    const calc = await calcCoupon({ userCouponId: c.userCouponId, orderAmount: orderAmount.value, categoryId: checkoutProduct.value?.categoryId })
    selectedCouponId.value = c.userCouponId
    calcDiscount.value = Number(calc.discountAmount)
    calcPayable.value = Number(calc.payableAmount)
  } catch (e) {
    // 不满足门槛等：拦截器已提示，清空选择
    selectedCouponId.value = null
    calcDiscount.value = 0
    calcPayable.value = null
  }
}

onMounted(async () => {
  if (route.query.productId) {
    await initCheckout()
  } else if (route.params.id) {
    order.value = await getOrderDetail(route.params.id)
    loadTrace()
  } else {
    ElMessage.error('参数错误')
  }
})

const initCheckout = async () => {
  try {
    checkoutProduct.value = await getProductDetail(route.query.productId)
    addresses.value = await getAddresses()
    const def = addresses.value.find(a => a.isDefault === 1) || addresses.value[0]
    if (def) selectedAddressId.value = def.id
    loadCoupons()
  } catch (e) { /* 拦截器已提示 */ }
}

const submitOrder = async () => {
  if (!selectedAddressId.value) {
    ElMessage.warning('请先选择收货地址'); return
  }
  creating.value = true
  try {
    const body = { productId: Number(route.query.productId), addressId: selectedAddressId.value }
    if (selectedCouponId.value) body.userCouponId = selectedCouponId.value
    const res = await createOrder(body)
    const orderId = res.orderId
    // 切到订单详情视图，并更新 URL，之后刷新页面也能直接打开
    checkoutProduct.value = null
    router.replace(`/order/${orderId}`)
    order.value = await getOrderDetail(orderId)
    ElMessage.success('下单成功，请尽快支付')
  } catch (e) { /* 拦截器已提示 */ } finally {
    creating.value = false
  }
}

const doShip = async () => { await shipOrder(order.value.id, { shipCompany: shipCompany.value, shipNo: shipNo.value }); order.value = await getOrderDetail(order.value.id); showShip.value = false; ElMessage.success('发货成功'); loadTrace() }
const doReceive = async () => { await receiveOrder(order.value.id); order.value = await getOrderDetail(order.value.id); ElMessage.success('已确认收货'); loadTrace() }
const doPay = async () => { await payOrder(order.value.id); order.value = await getOrderDetail(order.value.id); ElMessage.success('支付成功') }
const doCancel = async () => {
  try { await ElMessageBox.confirm('确定取消订单？', '提示', { confirmButtonText: '确定', cancelButtonText: '返回' }) }
  catch { return }
  await cancelOrder(order.value.id, '用户取消'); order.value.status = 5; ElMessage.info('订单已取消')
}
</script>

<style scoped>
.order-detail { animation: fadeInUp 0.4s ease-out; }
.steps-card { background: var(--c2c-surface); border-radius: 20px; padding: 28px 32px; border: 1px solid var(--c2c-line-soft); margin-bottom: 20px; }
.info-card { background: var(--c2c-surface); border-radius: 20px; padding: 24px; border: 1px solid var(--c2c-line-soft); margin-bottom: 20px; }
.info-row { display: flex; justify-content: space-between; align-items: center; padding: 10px 0; border-bottom: 1px solid var(--c2c-bg); }
.info-row:last-child { border-bottom: none; }
.info-label { font-size: 14px; color: var(--c2c-text-muted); }
.info-value { font-size: 15px; font-weight: 600; color: var(--c2c-text); }
.price-highlight { font-size: 20px; color: var(--c2c-price); }
.action-bar { display: flex; gap: 10px; flex-wrap: wrap; }
.btn-primary {
  flex: 1; height: 48px; border: none; background: linear-gradient(135deg,var(--c2c-primary),var(--c2c-primary-light));
  color: var(--c2c-on-primary); font-size: 15px; font-weight: 700; border-radius: 14px; cursor: pointer;
  transition: all 0.3s;
}
.btn-primary:hover { transform: translateY(-2px); box-shadow: 0 6px 20px var(--c2c-primary-border); }
.btn-primary:disabled { opacity: 0.6; cursor: not-allowed; }
.btn-success {
  flex: 1; height: 48px; border: none; background: var(--c2c-accent); color: var(--c2c-on-primary);
  font-size: 15px; font-weight: 700; border-radius: 14px; cursor: pointer;
}
.btn-outline {
  flex: 1; height: 48px; border: 2px solid var(--c2c-primary); background: var(--c2c-surface);
  color: var(--c2c-primary); font-size: 15px; font-weight: 700; border-radius: 14px; cursor: pointer;
}
.btn-danger-text {
  padding: 12px 20px; border: none; background: none; color: var(--c2c-danger);
  font-size: 14px; cursor: pointer; font-weight: 500;
}
/* 确认下单页 */
.checkout-img { width: 96px; height: 96px; object-fit: cover; border-radius: 12px; background: var(--c2c-bg) }
.checkout-title { font-size: 15px; font-weight: 600; color: var(--c2c-text) }
.section-title { font-size: 15px; font-weight: 600; color: var(--c2c-text); margin-bottom: 12px }
.address-option { border: 1px solid var(--c2c-line-soft); border-radius: 12px; padding: 12px 14px; margin-bottom: 10px; cursor: pointer; transition: all 0.2s }
.address-option:hover { border-color: var(--c2c-primary-light) }
.address-option.active { border-color: var(--c2c-primary); background: var(--c2c-primary-softer) }
.address-line { font-size: 14px; color: var(--c2c-text) }
.address-line.sub { font-size: 13px; color: var(--c2c-text-muted); margin-top: 4px }
/* 结算选券 */
.coupon-option { display: flex; align-items: center; gap: 10px; border: 1px solid var(--c2c-line-soft); border-radius: 12px; padding: 12px 14px; margin-bottom: 10px; cursor: pointer; transition: all 0.2s; }
.coupon-option:hover { border-color: var(--c2c-primary-light); }
.coupon-option.active { border-color: var(--c2c-primary); background: var(--c2c-primary-softer); }
.coupon-option-main { flex: 1; display: flex; align-items: center; gap: 10px; min-width: 0; }
.coupon-face-mini { font-weight: 800; color: var(--c2c-primary-dark); font-size: 15px; width: 64px; flex-shrink: 0; }
.coupon-option-name { font-size: 14px; font-weight: 600; color: var(--c2c-text); }
.coupon-option-threshold { font-size: 12px; color: var(--c2c-text-muted); }
.coupon-option-cat { font-size: 12px; color: var(--c2c-primary-dark); }
.coupon-option-label { font-size: 14px; color: var(--c2c-text-secondary); }
.check-icon { color: var(--c2c-primary); }
@media (max-width: 480px) { .steps-card { padding: 16px; } .info-card { padding: 14px; } .btn-primary, .btn-success, .btn-outline { height: 42px; font-size: 14px; } }
</style>
