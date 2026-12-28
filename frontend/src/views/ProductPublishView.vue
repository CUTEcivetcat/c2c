<template>
  <div class="page-container publish-page fade-in-up">
    <h2 class="page-title">{{ isEdit ? '编辑商品' : '发布商品' }}</h2>
    <div class="publish-layout">
      <!-- 左侧：表单 -->
      <div class="publish-left">
        <div class="publish-card">
          <el-form :model="form" label-position="top" size="large">
            <el-form-item label="商品标题">
              <el-input v-model="form.title" placeholder="例如：高等数学 第七版 同济大学 9成新" maxlength="200" show-word-limit />
            </el-form-item>
            <el-form-item label="商品描述">
              <el-input v-model="form.description" type="textarea" :rows="5" placeholder="描述商品的使用情况、购买时间、有无笔记…" maxlength="2000" show-word-limit />
            </el-form-item>
            <el-row :gutter="20">
              <el-col :span="8"><el-form-item label="售价 (元)"><el-input v-model.number="form.price" placeholder="0.00" /></el-form-item></el-col>
              <el-col :span="8"><el-form-item label="原价 (元)"><el-input v-model.number="form.originalPrice" placeholder="选填" /></el-form-item></el-col>
              <el-col :span="8"><el-form-item label="分类">
                <el-select v-model="form.categoryId" placeholder="选择分类" style="width:100%">
                  <el-option-group v-for="group in catGroups" :key="group.name" :label="group.name">
                    <el-option v-for="c in group.children" :key="c.id" :label="c.name" :value="c.id" />
                  </el-option-group>
                </el-select>
              </el-form-item></el-col>
            </el-row>
            <el-row :gutter="20">
              <el-col :span="8"><el-form-item label="成色"><el-select v-model="form.condition" style="width:100%"><el-option :value="1" label="全新"/><el-option :value="2" label="几乎全新"/><el-option :value="3" label="轻微使用"/><el-option :value="4" label="明显使用"/></el-select></el-form-item></el-col>
              <el-col :span="8"><el-form-item label="运费"><el-select v-model="form.freightType" style="width:100%"><el-option :value="1" label="包邮"/><el-option :value="2" label="买家自付"/></el-select></el-form-item></el-col>
              <el-col :span="8"><el-form-item label="所在校区/城市"><el-input v-model="form.location" placeholder="如：南校区 / 深圳" /></el-form-item></el-col>
            </el-row>
            <el-form-item label="商品图片（第一张为封面）">
              <div style="display:flex;gap:8px;flex-wrap:wrap;margin-bottom:8px">
                <div v-for="(img, i) in existingImages" :key="'old-'+i" class="img-preview-item">
                  <product-cover :src="img.url" :title="form.title" /><el-icon class="img-del" @click="removeExisting(i)"><CircleClose /></el-icon>
                  <span v-if="i===0" class="img-cover-tag">封面</span>
                </div>
              </div>
              <el-upload action="/api/v1/upload/image" :headers="uploadHeaders" list-type="picture-card" :on-success="onUploadSuccess" :on-remove="onRemove" :file-list="uploadFiles">
                <el-icon><Plus /></el-icon>
              </el-upload>
              <p class="upload-tip">支持 jpg/png/webp，单张最大 10MB，最多 9 张{{ aiModelReady ? '；AI 将综合分析前 6 张图片' : '；未配置大模型，使用本地规则估价' }}</p>

              <!-- AI 智能填写：仅生成建议卡片，不在用户不知情时覆盖已填内容 -->
              <div v-if="images.length" class="ai-fill-bar">
                <el-tag v-if="!aiModelReady" type="info" size="small">规则模式</el-tag>
                <el-button type="primary" plain :loading="aiLoading" :disabled="aiLoading" @click="aiFill(false)">
                  {{ aiLoading ? (aiModelReady ? 'AI 分析中…' : '规则估价中…') : (aiModelReady ? '✨ AI 智能填写' : '一键规则估价') }}
                </el-button>
                <el-button v-if="images.length && aiModelReady" text size="small" :disabled="aiLoading" @click="aiFill(true)">跳过缓存重新分析</el-button>
                <span class="ai-fill-tip">{{ aiModelReady ? 'AI 结果仅作为建议展示，需点击「采用」才会填入表单' : '当前未配置/停用大模型，使用本地规则估价，结果仅供参考' }}</span>
              </div>

              <div v-if="aiSuggestion" class="ai-result-card">
                <div class="ai-card-head">
                  <span class="ai-source-tag" :class="'src-' + (aiSuggestion.source || 'rule')">{{ aiSourceLabel }}</span>
                  <span v-if="aiSuggestion.cached" class="ai-mini-tag">缓存结果</span>
                  <span v-if="aiSuggestion.adviceOnly" class="ai-warn-tag">仅供参考</span>
                  <span v-if="aiSuggestion.latencyMs != null" class="ai-latency">{{ aiSuggestion.latencyMs }}ms</span>
                </div>
                <div v-if="aiSuggestion.notice" class="ai-notice">{{ aiSuggestion.notice }}</div>

                <div class="ai-grid">
                  <div v-if="aiSuggestion.itemName" class="ai-field"><label>识别主体</label><span>{{ aiSuggestion.itemName }}</span></div>
                  <div class="ai-field"><label>品类</label><span>{{ aiSuggestion.categoryName || '未匹配' }}<em v-if="aiSuggestion.categoryId == null">（请手动选择）</em></span></div>
                  <div class="ai-field"><label>成色</label><span>{{ conditionLabel(aiSuggestion.condition) }}</span></div>
                  <div class="ai-field"><label>置信度</label><span>{{ confidenceText(aiSuggestion.confidence) }}</span></div>
                </div>

                <div v-if="aiSuggestion.visibleFlaws?.length" class="ai-tags">
                  <label>可见瑕疵</label>
                  <el-tag v-for="(f, i) in aiSuggestion.visibleFlaws" :key="'f' + i" size="small" type="warning">{{ f }}</el-tag>
                </div>
                <div v-if="aiSuggestion.accessories?.length" class="ai-tags">
                  <label>可见配件</label>
                  <el-tag v-for="(a, i) in aiSuggestion.accessories" :key="'a' + i" size="small" type="info">{{ a }}</el-tag>
                </div>

                <div v-if="aiSuggestion.title" class="ai-text-block">
                  <label>建议标题</label>
                  <div>{{ aiSuggestion.title }}</div>
                </div>
                <div v-if="aiSuggestion.description" class="ai-text-block">
                  <label>建议描述</label>
                  <div class="ai-desc">{{ aiSuggestion.description }}</div>
                </div>

                <div class="ai-price-box">
                  <template v-if="hasAiPrice">
                    <div class="ai-price-line">
                      <span>价格区间：<b>¥{{ fmt(aiSuggestion.priceMin) }} ~ ¥{{ fmt(aiSuggestion.priceMax) }}</b></span>
                      <span>建议价：<b>¥{{ fmt(aiSuggestion.priceSuggest) }}</b></span>
                    </div>
                    <div v-if="aiSuggestion.priceBasis" class="ai-basis">估价依据：{{ aiSuggestion.priceBasis }}</div>
                    <div class="ai-price-actions">
                      <el-radio-group v-model="aiPriceMode" size="small">
                        <el-radio-button v-if="aiSuggestion.priceSuggest != null" value="suggest">建议价</el-radio-button>
                        <el-radio-button v-if="aiSuggestion.priceMin != null" value="min">区间下限</el-radio-button>
                        <el-radio-button v-if="aiSuggestion.priceMax != null" value="max">区间上限</el-radio-button>
                        <el-radio-button value="custom">自定义</el-radio-button>
                      </el-radio-group>
                      <el-input-number v-if="aiPriceMode === 'custom'" v-model="aiCustomPrice" :min="0.01" :precision="2" size="small" style="width:130px" />
                      <el-button size="small" type="primary" plain :disabled="aiSelectedPrice == null" @click="applyAiPriceOnly">
                        采用价格{{ aiSelectedPrice != null ? ' ¥' + fmt(aiSelectedPrice) : '' }}
                      </el-button>
                    </div>
                  </template>
                  <div v-else class="ai-rule-tip">暂无可用价格参考，请手动填写售价</div>
                </div>

                <div class="ai-card-actions">
                  <el-button size="small" type="primary" @click="applyAiAll">采用全部建议</el-button>
                  <el-button size="small" plain @click="ignoreAi">忽略</el-button>
                  <el-button v-if="aiUndo" size="small" plain @click="undoAi">撤销 AI 填写</el-button>
                </div>
              </div>
            </el-form-item>
            <el-form-item>
              <el-button type="primary" size="large" @click="submit" :loading="loading" style="width:200px;height:48px;border-radius:14px;font-size:15px">
                {{ loading ? '提交中...' : (isEdit ? '保存修改' : '发布商品') }}
              </el-button>
              <el-button v-if="isEdit" size="large" style="margin-left:12px" @click="$router.back()">取消</el-button>
            </el-form-item>
          </el-form>
        </div>
      </div>

      <!-- 右侧：公告面板（show_on_publish=1 的公告） -->
      <div class="publish-right" v-if="publishAnn.length">
        <div class="right-panel">
          <h3 class="panel-title">📢 平台公告</h3>
          <div v-for="a in publishAnn" :key="a.id" class="ann-item">
            <div class="ann-item-head" @click="toggleAnn(a.id)">
              <el-tag size="small" :type="annTag(a.type)">{{ annText(a.type) }}</el-tag>
              <span class="ann-item-title">{{ a.title }}</span>
              <el-icon :class="{ rotated: expanded === a.id }"><ArrowDown /></el-icon>
            </div>
            <div v-if="expanded === a.id" class="ann-item-body">{{ a.content }}</div>
          </div>
          <router-link to="/announcement" class="panel-more">查看全部公告 →</router-link>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted, computed } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { getCategories, publishProduct, updateProduct, getProductDetail } from '@/api/product'
import { getAnnouncementPublish } from '@/api/announcement'
import { intelligentPublish, submitAiPublishFeedback, getAssistantStatus } from '@/api/ai'
import { getToken } from '@/utils/auth'
import { ElMessage } from 'element-plus'

const router = useRouter()
const route = useRoute()
const isEdit = computed(() => !!route.query.edit)
const productId = computed(() => route.query.edit)
const cats = ref([])
const loading = ref(false)
const images = ref([])
const existingImages = ref([])
const uploadFiles = ref([])
const form = ref({ title:'', description:'', categoryId:null, price:null, originalPrice:null, condition:2, freightType:1, location:'', images:[] })
const uploadHeaders = { Authorization: `Bearer ${getToken()}` }

// ============ AI 智能填写 ============
const aiLoading = ref(false)
const aiSuggestion = ref(null)
const aiUndo = ref(null)
const aiPriceMode = ref('suggest')
const aiCustomPrice = ref(null)
const aiRequestId = ref('')
const aiAccepted = ref(false)
const aiBaseline = ref(null)
// 是否已配置并可调用大模型；false 时入口如实标注为规则模式（FR-S04）
const aiModelReady = ref(true)

const conditionLabel = (c) => ({ 1: '全新', 2: '几乎全新', 3: '轻微使用', 4: '明显使用' }[c] || '几乎全新')
const confidenceText = (c) => c == null ? '—' : Math.round(Number(c) * 100) + '%'
const fmt = (v) => v == null ? '—' : Number(v).toFixed(2).replace(/\.00$/, '')
const aiSourceLabel = computed(() => {
  const s = aiSuggestion.value
  if (!s) return ''
  if (s.source === 'rule') return '规则模式'
  if (s.source === 'hybrid') return 'AI 识别 + 历史数据估价'
  return 'AI 识别'
})
const hasAiPrice = computed(() => {
  const s = aiSuggestion.value
  return !!s && (s.priceMin != null || s.priceMax != null || s.priceSuggest != null)
})
const aiSelectedPrice = computed(() => {
  const s = aiSuggestion.value
  if (!s) return null
  if (aiPriceMode.value === 'suggest') return s.priceSuggest ?? null
  if (aiPriceMode.value === 'min') return s.priceMin ?? null
  if (aiPriceMode.value === 'max') return s.priceMax ?? null
  return aiCustomPrice.value ?? null
})

// 调用 AI：只展示建议卡片，不自动修改表单，避免静默覆盖用户已填内容
const aiFill = async (forceRefresh = false) => {
  const urls = images.value.slice(0, 6)
  if (!urls.length) { ElMessage.warning('请先上传商品图片'); return }
  aiLoading.value = true
  try {
    const res = await intelligentPublish({
      imageUrls: urls,
      categoryId: form.value.categoryId || null,
      forceRefresh: !!forceRefresh
    })
    if (!res) return
    if (res.source === 'rule' && ['model_not_configured', 'ai_disabled'].includes(res.fallbackReason)) {
      aiModelReady.value = false
    }
    aiSuggestion.value = res
    aiRequestId.value = res.requestId || ''
    aiAccepted.value = false
    aiBaseline.value = null
    aiPriceMode.value = res.priceSuggest != null ? 'suggest' : (res.priceMin != null ? 'min' : 'custom')
    aiCustomPrice.value = res.priceSuggest ?? res.priceMin ?? null
  } catch (e) { /* 拦截器已提示，不阻塞手动填写 */ } finally {
    aiLoading.value = false
  }
}

const snapshotForm = () => ({
  title: form.value.title,
  description: form.value.description,
  categoryId: form.value.categoryId,
  condition: form.value.condition,
  price: form.value.price
})

const applyAiAll = () => {
  const s = aiSuggestion.value
  if (!s) return
  aiUndo.value = snapshotForm()
  if (s.title) form.value.title = s.title
  if (s.description) form.value.description = s.description
  if (s.categoryId != null) form.value.categoryId = s.categoryId
  if (s.condition) form.value.condition = s.condition
  if (aiSelectedPrice.value != null) form.value.price = aiSelectedPrice.value
  aiAccepted.value = true
  aiBaseline.value = snapshotForm()
  submitAiPublishFeedback({ requestId: aiRequestId.value, accepted: true, userEdited: false })
  ElMessage.success('已采用 AI 建议，可继续修改')
}

const applyAiPriceOnly = () => {
  if (aiSelectedPrice.value == null) return
  aiUndo.value = snapshotForm()
  form.value.price = aiSelectedPrice.value
  aiAccepted.value = true
  aiBaseline.value = snapshotForm()
  submitAiPublishFeedback({ requestId: aiRequestId.value, accepted: true, userEdited: false })
  ElMessage.success('已采用 AI 建议价，可自行调整')
}

const ignoreAi = () => {
  if (aiRequestId.value) {
    submitAiPublishFeedback({ requestId: aiRequestId.value, accepted: false, userEdited: false })
  }
  aiAccepted.value = false
  aiBaseline.value = null
  aiSuggestion.value = null
  aiUndo.value = null
}

const undoAi = () => {
  if (!aiUndo.value) return
  Object.assign(form.value, aiUndo.value)
  aiUndo.value = null
  aiAccepted.value = false
  aiBaseline.value = null
  ElMessage.info('已撤销 AI 填写')
}

const isFormEditedAfterApply = () => {
  if (!aiBaseline.value) return true
  return JSON.stringify(snapshotForm()) !== JSON.stringify(aiBaseline.value)
}

// 公告面板
const publishAnn = ref([])
const expanded = ref(null)
const toggleAnn = (id) => { expanded.value = expanded.value === id ? null : id }
const annText = (t) => ({ 1:'公告', 2:'平台公约', 3:'通知' }[t] || '公告')
const annTag = (t) => ({ 1:'', 2:'warning', 3:'info' }[t] || '')

// 后端返回树形结构（顶级分类含 children），直接使用，无需扁平化
const catGroups = computed(() =>
  (cats.value || []).map(c => ({ name: c.name, children: c.children || [] }))
)

onMounted(async () => {
  try { cats.value = await getCategories() || [] } catch (e) { cats.value = [] }
  if (isEdit.value) {
    const product = await getProductDetail(productId.value)
    form.value = {
      title: product.title || '',
      description: product.description || '',
      categoryId: product.categoryId,
      price: product.price,
      originalPrice: product.originalPrice,
      condition: product.condition,
      freightType: product.freightType,
      location: product.location || '',
      images: (product.images || []).map(i => i.url)
    }
    existingImages.value = product.images || []
    images.value = (product.images || []).map(i => i.url)
  }
  // 加载发布页公告
  getAnnouncementPublish().then(r => { publishAnn.value = r || [] }).catch(() => {})
  // 查询模型配置状态：未配置/停用时入口标注规则模式，不把规则结果包装成大模型结果
  getAssistantStatus().then(s => {
    if (s) aiModelReady.value = !!s.modelConfigured
  }).catch(() => {})
})

const onUploadSuccess = (res) => { if (res.code===200) { images.value.push(res.data.url); form.value.images = images.value } }
const onRemove = (file) => { images.value = images.value.filter(u => u !== file.response?.data?.url); form.value.images = images.value }
const removeExisting = (i) => { existingImages.value.splice(i, 1); images.value = existingImages.value.map(im => im.url); form.value.images = images.value }

const submit = async () => {
  if (!form.value.title) { ElMessage.warning('请输入标题'); return }
  if (!form.value.price) { ElMessage.warning('请输入价格'); return }
  if (!form.value.categoryId) { ElMessage.warning('请选择分类'); return }
  loading.value = true
  try {
    if (isEdit.value) {
      await updateProduct(productId.value, form.value)
      ElMessage.success('修改成功')
    } else {
      await publishProduct(form.value)
      ElMessage.success('发布成功')
    }
    // 上报最终采用/修改情况（用于评测指标）
    if (aiRequestId.value) {
      await submitAiPublishFeedback({
        requestId: aiRequestId.value,
        accepted: aiAccepted.value,
        userEdited: aiAccepted.value ? isFormEditedAfterApply() : true,
        finalCategoryId: form.value.categoryId || null,
        finalCondition: form.value.condition || null,
        finalPrice: form.value.price || null
      })
    }
    router.push('/')
  } catch (e) { /* */ }
  loading.value = false
}
</script>

<style scoped>
.publish-layout { display: flex; gap: 20px; align-items: flex-start; }
.publish-left { flex: 1; min-width: 0; }
.publish-card { background: var(--c2c-surface); border-radius: 20px; padding: 32px; border: 1px solid var(--c2c-line-soft); }
.upload-tip { font-size: 12px; color: var(--c2c-text-muted); margin-top: 6px; }

/* AI 智能填写 */
.ai-fill-bar { display: flex; align-items: center; gap: 10px; margin-top: 10px; flex-wrap: wrap; }
.ai-fill-tip { font-size: 12px; color: var(--c2c-text-muted); }
.ai-result-card { margin-top: 10px; background: var(--c2c-surface); border: 1px dashed var(--c2c-border); border-radius: 12px; padding: 12px 14px; }
.ai-card-head { display: flex; align-items: center; gap: 8px; flex-wrap: wrap; margin-bottom: 8px; }
.ai-source-tag { font-size: 12px; font-weight: 600; padding: 2px 8px; border-radius: 999px; background: var(--c2c-primary-soft); color: var(--c2c-text-secondary); }
.ai-source-tag.src-rule { background: var(--c2c-primary-soft); color: var(--c2c-text-secondary); }
.ai-source-tag.src-hybrid { background: var(--c2c-primary-soft); color: var(--c2c-primary); }
.ai-mini-tag { font-size: 11px; padding: 1px 6px; border-radius: 4px; background: var(--c2c-bg-soft); color: var(--c2c-text-muted); }
.ai-warn-tag { font-size: 11px; padding: 1px 6px; border-radius: 4px; background: var(--c2c-primary-soft); color: var(--c2c-text-secondary); }
.ai-latency { font-size: 11px; color: var(--c2c-text-muted); margin-left: auto; }
.ai-notice { font-size: 12px; color: var(--c2c-text-secondary); background: var(--c2c-primary-softer); border-radius: 8px; padding: 6px 10px; margin-bottom: 8px; line-height: 1.6; }
.ai-grid { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 6px 16px; font-size: 13px; margin-bottom: 6px; }
.ai-field label { display: inline-block; color: var(--c2c-text-muted); margin-right: 6px; }
.ai-field em { font-style: normal; color: var(--c2c-primary); font-size: 12px; }
.ai-tags { display: flex; align-items: center; gap: 6px; flex-wrap: wrap; margin: 6px 0; font-size: 12px; }
.ai-tags label { color: var(--c2c-text-muted); }
.ai-text-block { margin: 6px 0; font-size: 13px; }
.ai-text-block label { display: block; color: var(--c2c-text-muted); font-size: 12px; margin-bottom: 2px; }
.ai-desc { white-space: pre-wrap; line-height: 1.7; }
.ai-price-box { margin-top: 8px; padding-top: 8px; border-top: 1px dashed var(--c2c-line-soft); }
.ai-price-line { display: flex; gap: 16px; flex-wrap: wrap; font-size: 13px; color: var(--c2c-text); }
.ai-price-line b { color: var(--c2c-primary); }
.ai-basis { font-size: 12px; color: var(--c2c-text-muted); margin-top: 4px; line-height: 1.6; }
.ai-price-actions { display: flex; align-items: center; gap: 8px; flex-wrap: wrap; margin-top: 8px; }
.ai-card-actions { display: flex; gap: 8px; margin-top: 10px; flex-wrap: wrap; }
.ai-rule-tip { font-size: 12px; color: var(--c2c-text-muted); margin-top: 4px; }
:deep(.el-form-item__label) { font-weight: 600; color: var(--c2c-text); }
.img-preview-item { position:relative; width:100px; height:100px; border-radius:8px; overflow:hidden; display:inline-block }
.img-preview-item img { width:100%; height:100%; object-fit:cover }
.img-del { position:absolute; top:2px; right:2px; color:var(--c2c-danger); cursor:pointer; background:var(--c2c-surface); border-radius:50% }
.img-cover-tag { position:absolute; bottom:2px; left:2px; background:rgba(0,0,0,0.5);color:#fff;font-size:10px;padding:1px 6px;border-radius:4px }

/* 右侧公告面板 */
.publish-right { width: 280px; flex-shrink: 0; position: sticky; top: 76px; }
.right-panel { background: var(--c2c-surface); border-radius: 16px; padding: 20px; border: 1px solid var(--c2c-line-soft); }
.panel-title { font-size: 15px; font-weight: 700; color: var(--c2c-text); margin-bottom: 12px; }
.ann-item { border-bottom: 1px solid var(--c2c-line-soft); padding: 8px 0; }
.ann-item:last-child { border-bottom: none; }
.ann-item-head { display: flex; align-items: center; gap: 6px; cursor: pointer; user-select: none; }
.ann-item-title { flex: 1; font-size: 13px; color: var(--c2c-text); font-weight: 600; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
.ann-item-head .el-icon { font-size: 12px; color: var(--c2c-text-muted); transition: transform 0.2s; }
.ann-item-head .el-icon.rotated { transform: rotate(180deg); }
.ann-item-body { margin-top: 8px; font-size: 12px; color: var(--c2c-text-secondary); line-height: 1.8; white-space: pre-wrap; word-break: break-word; background: var(--c2c-bg-soft); border-radius: 8px; padding: 10px 12px; max-height: 200px; overflow-y: auto; }
.panel-more { display: block; margin-top: 10px; font-size: 12px; color: var(--c2c-primary); text-align: center; text-decoration: none; }
.panel-more:hover { text-decoration: underline; }

@media (max-width: 768px) {
  .publish-layout { flex-direction: column; }
  .publish-right { width: 100%; position: static; }
  .ai-grid { grid-template-columns: 1fr; }
}
@media (max-width: 480px) { .publish-card { padding: 16px 12px; } }
</style>
