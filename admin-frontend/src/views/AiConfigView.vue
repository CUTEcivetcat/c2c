<template>
  <div>
    <h2 style="font-size:22px;margin-bottom:20px;color:var(--el-text-color-primary)">🤖 AI 接入配置</h2>

    <el-alert type="info" :closable="false" style="margin-bottom:16px"
              title="配置保存后即时生效（sys_config 运行时热更新），客服对话与多模态商品发布两条链路共用同一模型。Base URL 或 API Key 留空时，自动降级本地规则引擎，不发起真实调用。仅总管理员可见本页面。" />

    <el-row :gutter="20">
      <!-- 表单填写 -->
      <el-col :span="14">
        <el-card style="border-radius:14px" v-loading="loading">
          <template #header><span style="font-weight:700">模型接入</span></template>
          <div class="ai-switch-row">
            <span>AI 总开关：</span>
            <el-tag :type="aiEnabled ? 'success' : 'info'" size="small">{{ aiEnabled ? '已启用' : '已停用（规则模式）' }}</el-tag>
            <el-button size="small" plain :type="aiEnabled ? 'danger' : 'success'" :loading="togglingAi" @click="toggleAi">
              {{ aiEnabled ? '一键停用' : '一键恢复' }}
            </el-button>
            <span class="ai-switch-tip">停用后保留 Base URL / Key 配置，可随时恢复</span>
          </div>
          <el-form label-width="120px" style="max-width:620px">
            <el-form-item label="Base URL">
              <el-input v-model="form.baseUrl" placeholder="OpenAI 兼容接口地址，如 https://ark.cn-beijing.volces.com/api/v3" />
            </el-form-item>
            <el-form-item label="API Key">
              <el-input v-model="form.apiKey" type="password" show-password
                        :placeholder="hasKey ? '已配置（脱敏），留空则不修改' : '留空 = 规则引擎模式'" />
            </el-form-item>
            <el-form-item label="模型名">
              <el-input v-model="form.model" placeholder="需支持多模态 vision，如 doubao-1-5-vision-pro-250828" />
            </el-form-item>
            <el-form-item label="超时(毫秒)">
              <el-input-number v-model="form.timeout" :min="1000" :max="120000" :step="1000" />
            </el-form-item>
            <el-form-item>
              <el-button type="primary" :loading="saving" @click="saveForm">保存配置</el-button>
              <el-button plain @click="load">刷新</el-button>
              <el-button type="danger" plain :loading="stopping" @click="disableAi">清空接入配置</el-button>
            </el-form-item>
          </el-form>
        </el-card>
      </el-col>

      <!-- JSON 导入 / 导出 -->
      <el-col :span="10">
        <el-card style="border-radius:14px" v-loading="loading">
          <template #header><span style="font-weight:700">JSON 导入 / 导出</span></template>
          <p style="font-size:13px;color:#909399;margin:0 0 12px">
            可将配置复制为 JSON 备份；也可粘贴 JSON 后点「导入」回填到上方表单。
          </p>
          <el-input v-model="jsonText" type="textarea" :rows="10"
                    placeholder='{"baseUrl":"","apiKey":"","model":"doubao-1-5-vision-pro-250828","timeout":15000}' />
          <div style="margin-top:12px;display:flex;gap:10px">
            <el-button type="primary" plain @click="exportJson">导出当前配置</el-button>
            <el-button @click="importJson">导入 JSON</el-button>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <!-- 咨询次数限制（热更新） -->
    <el-card style="border-radius:14px;margin-top:20px" v-loading="loading">
      <template #header><span style="font-weight:700">咨询次数限制</span></template>
      <p style="font-size:13px;color:#909399;margin:0 0 12px">
        每个用户每日可咨询助手的次数，按天计数、次日自动重置。<b>0 = 不限次数</b>。
        另有内置频率保护：同一用户 60 秒内最多 15 条（不可配置）。
      </p>
      <el-form label-width="120px" style="max-width:620px">
        <el-form-item label="每日咨询上限">
          <el-input-number v-model="dailyLimit" :min="0" :max="100000" />
          <span style="margin-left:10px;font-size:12px;color:#b2bec3">{{ dailyLimit === 0 ? '不限次数' : `每用户每天 ${dailyLimit} 次` }}</span>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :loading="savingLimit" @click="saveLimit">保存</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <!-- 客服提示词（热更新） -->
    <el-card style="border-radius:14px;margin-top:20px" v-loading="loading">
      <template #header><span style="font-weight:700">客服提示词</span></template>
      <p style="font-size:13px;color:#909399;margin:0 0 12px">
        AI 客服的系统提示词（人设与回答规则），保存后下一轮对话即生效，无需重启。
        留空并保存 = 恢复代码内置默认提示词。FAQ 内容由「FAQ 管理」维护，会自动追加注入，无需写在这里。
      </p>
      <el-input v-model="systemPrompt" type="textarea" :rows="8" maxlength="500" show-word-limit
                placeholder="留空 = 使用内置默认提示词（平台助手人设 + 订单/托管/申诉规则 + 150 字内回答约束）" />
      <div style="margin-top:12px;display:flex;gap:10px">
        <el-button type="primary" :loading="savingPrompt" @click="savePrompt">保存提示词</el-button>
        <el-button plain :loading="savingPrompt" @click="resetPrompt">恢复内置默认（清空）</el-button>
      </div>
    </el-card>

    <!-- 辅助发布提示词（热更新） -->
    <el-card style="border-radius:14px;margin-top:20px" v-loading="loading">
      <template #header><span style="font-weight:700">辅助发布提示词</span></template>
      <p style="font-size:13px;color:#909399;margin:0 0 12px">
        多模态商品发布（AI 智能填写）的基础提示词，保存后下一次识别即生效，无需重启。
        系统会自动追加「JSON 输出格式约束」与「当前平台合法分类列表」，无需重复填写。
        留空并保存 = 恢复代码内置默认提示词。修改后缓存键中的提示词版本自动变化，旧缓存不再复用。
      </p>
      <el-input v-model="publishPrompt" type="textarea" :rows="10" maxlength="2000" show-word-limit
                placeholder="留空 = 使用内置默认提示词（多模态识别 + 不虚构信息 + 输出 JSON）" />
      <div style="margin-top:12px;display:flex;gap:10px">
        <el-button type="primary" :loading="savingPublishPrompt" @click="savePublishPrompt">保存提示词</el-button>
        <el-button plain :loading="savingPublishPrompt" @click="resetPublishPrompt">恢复内置默认（清空）</el-button>
      </div>
    </el-card>

    <!-- AI 发布限制（热更新） -->
    <el-card style="border-radius:14px;margin-top:20px" v-loading="loading">
      <template #header><span style="font-weight:700">AI 发布限制</span></template>
      <p style="font-size:13px;color:#909399;margin:0 0 12px">
        控制模型成本与请求规模：单用户每日模型调用上限（0 = 不限；缓存命中与规则模式不消耗额度）、单次最多图片数（1~6）、单张图片最大体积（MB）、最大像素数与长边压缩上限（超大图拦截，长边超限等比缩放后送模型）。
      </p>
      <el-form label-width="140px" style="max-width:620px">
        <el-form-item label="每日调用上限">
          <el-input-number v-model="publishDailyLimit" :min="0" :max="100000" />
          <span style="margin-left:10px;font-size:12px;color:#909399">{{ publishDailyLimit === 0 ? '不限次数' : `每用户每天 ${publishDailyLimit} 次` }}</span>
        </el-form-item>
        <el-form-item label="单次最多图片数">
          <el-input-number v-model="publishMaxImages" :min="1" :max="6" />
        </el-form-item>
        <el-form-item label="单张图片上限(MB)">
          <el-input-number v-model="publishMaxImageMb" :min="1" :max="20" />
        </el-form-item>
        <el-form-item label="长边压缩上限(px)">
          <el-input-number v-model="publishMaxImageEdge" :min="0" :max="8192" :step="256" />
          <span style="margin-left:10px;font-size:12px;color:#909399">{{ publishMaxImageEdge === 0 ? '不压缩' : `超过 ${publishMaxImageEdge}px 等比缩放后送模型` }}</span>
        </el-form-item>
        <el-form-item label="最大像素数">
          <el-input-number v-model="publishMaxImagePixels" :min="1" :max="100000000" :step="1000000" />
          <span style="margin-left:10px;font-size:12px;color:#909399">超出拒绝上传识别（防超大图）</span>
        </el-form-item>
        <el-form-item label="结果缓存时长(小时)">
          <el-input-number v-model="publishCacheHours" :min="0" :max="168" />
          <span style="margin-left:10px;font-size:12px;color:#909399">{{ publishCacheHours === 0 ? '不缓存' : `缓存 ${publishCacheHours} 小时` }}</span>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :loading="savingPublishLimit" @click="savePublishLimit">保存限制</el-button>
        </el-form-item>
      </el-form>
    </el-card>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { adminApi } from '@/api/request'

const KEY = {
  BASE_URL: 'ai.base-url',
  API_KEY: 'ai.api-key',
  ENABLED: 'ai.enabled',
  MODEL: 'ai.model',
  TIMEOUT: 'ai.timeout',
  SYSTEM_PROMPT: 'ai.system-prompt',
  PUBLISH_PROMPT: 'ai.publish-prompt',
  DAILY_LIMIT: 'sys.ai-assistant.daily-limit',
  PUBLISH_DAILY_LIMIT: 'sys.ai-publish.daily-limit',
  PUBLISH_MAX_IMAGES: 'sys.ai-publish.max-images',
  PUBLISH_MAX_IMAGE_MB: 'sys.ai-publish.max-image-mb',
  PUBLISH_CACHE_HOURS: 'sys.ai-publish.cache-hours',
  PUBLISH_MAX_IMAGE_PIXELS: 'sys.ai-publish.max-image-pixels',
  PUBLISH_MAX_IMAGE_EDGE: 'sys.ai-publish.max-image-edge'
}

const loading = ref(false)
const saving = ref(false)
const stopping = ref(false)
const savingPrompt = ref(false)
const savingLimit = ref(false)
const togglingAi = ref(false)
const savingPublishPrompt = ref(false)
const savingPublishLimit = ref(false)
const aiEnabled = ref(true)
const dailyLimit = ref(30)
const publishPrompt = ref('')
const publishDailyLimit = ref(50)
const publishMaxImages = ref(6)
const publishMaxImageMb = ref(10)
const publishCacheHours = ref(24)
const publishMaxImagePixels = ref(25000000)
const publishMaxImageEdge = ref(2048)
const hasKey = ref(false)
const jsonText = ref('')
const systemPrompt = ref('')

const form = reactive({
  baseUrl: '',
  apiKey: '',
  model: '',
  timeout: 15000
})

const load = async () => {
  loading.value = true
  try {
    const list = await adminApi.getConfigs()
    const map = {}
    ;(list || []).forEach(c => { map[c.configKey] = c.configValue })
    form.baseUrl = map[KEY.BASE_URL] || ''
    hasKey.value = !!map[KEY.API_KEY] && map[KEY.API_KEY] !== ''
    form.apiKey = '' // 密码框不回显明文，留空表示不修改
    form.model = map[KEY.MODEL] || 'doubao-1-5-vision-pro-250828'
    form.timeout = parseInt(map[KEY.TIMEOUT] || '15000', 10)
    aiEnabled.value = (map[KEY.ENABLED] ?? 'true') !== 'false'
    systemPrompt.value = map[KEY.SYSTEM_PROMPT] || ''
    publishPrompt.value = map[KEY.PUBLISH_PROMPT] || ''
    dailyLimit.value = parseInt(map[KEY.DAILY_LIMIT] || '30', 10)
    publishDailyLimit.value = parseInt(map[KEY.PUBLISH_DAILY_LIMIT] || '50', 10)
    publishMaxImages.value = parseInt(map[KEY.PUBLISH_MAX_IMAGES] || '6', 10)
    publishMaxImageMb.value = parseInt(map[KEY.PUBLISH_MAX_IMAGE_MB] || '10', 10)
    publishCacheHours.value = parseInt(map[KEY.PUBLISH_CACHE_HOURS] || '24', 10)
    publishMaxImagePixels.value = parseInt(map[KEY.PUBLISH_MAX_IMAGE_PIXELS] || '25000000', 10)
    publishMaxImageEdge.value = parseInt(map[KEY.PUBLISH_MAX_IMAGE_EDGE] || '2048', 10)
    exportJson()
  } finally {
    loading.value = false
  }
}

const saveForm = async () => {
  saving.value = true
  try {
    const payload = [
      { key: KEY.BASE_URL, value: form.baseUrl.trim() },
      { key: KEY.MODEL, value: form.model.trim() },
      { key: KEY.TIMEOUT, value: String(form.timeout) }
    ]
    // API Key 留空视为不修改，避免掩码场景下把已有 Key 清空
    if (form.apiKey.trim()) {
      payload.push({ key: KEY.API_KEY, value: form.apiKey.trim() })
    }
    await Promise.all(payload.map(p => adminApi.updateConfig(p)))
    ElMessage.success('AI 接入配置已保存并即时生效')
    await load()
  } catch {
    /* 拦截器已统一提示 */
  } finally {
    saving.value = false
  }
}

// 保存每日咨询上限（0 = 不限次数，后端 limit<=0 直接放行）
const saveLimit = async () => {
  savingLimit.value = true
  try {
    await adminApi.updateConfig({ key: KEY.DAILY_LIMIT, value: String(dailyLimit.value) })
    ElMessage.success(dailyLimit.value === 0 ? '已保存：不限咨询次数' : '每日咨询上限已保存并即时生效')
  } catch {
    /* 拦截器已统一提示 */
  } finally {
    savingLimit.value = false
  }
}

// 保存客服提示词（空值 = 恢复内置默认，后端允许该键写空）
const savePrompt = async () => {
  savingPrompt.value = true
  try {
    await adminApi.updateConfig({ key: KEY.SYSTEM_PROMPT, value: systemPrompt.value.trim() })
    ElMessage.success(systemPrompt.value.trim() ? '提示词已保存，下一轮对话生效' : '已清空，恢复内置默认提示词')
    await load()
  } catch {
    /* 拦截器已统一提示 */
  } finally {
    savingPrompt.value = false
  }
}

const resetPrompt = async () => {
  try {
    await ElMessageBox.confirm('清空后将恢复代码内置默认提示词，确定？', '恢复默认提示词',
      { type: 'warning', confirmButtonText: '确定清空', cancelButtonText: '取消' })
  } catch { return }
  systemPrompt.value = ''
  await savePrompt()
}

// 一键停用 / 恢复 AI（保留接入配置，仅切换总开关）
const toggleAi = async () => {
  if (aiEnabled.value) {
    try {
      await ElMessageBox.confirm('停用后客服对话与 AI 辅助发布将立即降级为规则模式（Base URL / Key 配置保留，可随时恢复）。确定停用？',
        '停用 AI', { type: 'warning', confirmButtonText: '确定停用', cancelButtonText: '取消' })
    } catch { return }
  }
  togglingAi.value = true
  try {
    await adminApi.updateConfig({ key: KEY.ENABLED, value: aiEnabled.value ? 'false' : 'true' })
    ElMessage.success(aiEnabled.value ? 'AI 已停用，当前为规则模式' : 'AI 已恢复启用')
    await load()
  } catch {
    /* 拦截器已统一提示 */
  } finally {
    togglingAi.value = false
  }
}

// 保存辅助发布提示词
const savePublishPrompt = async () => {
  savingPublishPrompt.value = true
  try {
    await adminApi.updateConfig({ key: KEY.PUBLISH_PROMPT, value: publishPrompt.value.trim() })
    ElMessage.success(publishPrompt.value.trim() ? '辅助发布提示词已保存并即时生效' : '已清空，恢复内置默认提示词')
    await load()
  } catch {
    /* 拦截器已统一提示 */
  } finally {
    savingPublishPrompt.value = false
  }
}

const resetPublishPrompt = async () => {
  try {
    await ElMessageBox.confirm('清空后将恢复代码内置默认辅助发布提示词，确定？', '恢复默认提示词',
      { type: 'warning', confirmButtonText: '确定清空', cancelButtonText: '取消' })
  } catch { return }
  publishPrompt.value = ''
  await savePublishPrompt()
}

// 保存 AI 发布限制（每日上限 / 图片数量 / 图片大小）
const savePublishLimit = async () => {
  savingPublishLimit.value = true
  try {
    await Promise.all([
      adminApi.updateConfig({ key: KEY.PUBLISH_DAILY_LIMIT, value: String(publishDailyLimit.value) }),
      adminApi.updateConfig({ key: KEY.PUBLISH_MAX_IMAGES, value: String(publishMaxImages.value) }),
      adminApi.updateConfig({ key: KEY.PUBLISH_MAX_IMAGE_MB, value: String(publishMaxImageMb.value) }),
      adminApi.updateConfig({ key: KEY.PUBLISH_CACHE_HOURS, value: String(publishCacheHours.value) }),
      adminApi.updateConfig({ key: KEY.PUBLISH_MAX_IMAGE_PIXELS, value: String(publishMaxImagePixels.value) }),
      adminApi.updateConfig({ key: KEY.PUBLISH_MAX_IMAGE_EDGE, value: String(publishMaxImageEdge.value) })
    ])
    ElMessage.success('AI 发布限制已保存并即时生效')
  } catch {
    /* 拦截器已统一提示 */
  } finally {
    savingPublishLimit.value = false
  }
}

// 停用 AI：清空 Base URL 与 API Key，回到本地规则引擎模式
const disableAi = async () => {
  try {
    await ElMessageBox.confirm('清空后将删除 Base URL 与 API Key 配置，客服对话与商品估价自动回到本地规则引擎模式。确定清空？',
      '清空接入配置', { type: 'warning', confirmButtonText: '确定清空', cancelButtonText: '取消' })
  } catch { return }
  stopping.value = true
  try {
    await adminApi.updateConfig({ key: KEY.BASE_URL, value: '' })
    await adminApi.updateConfig({ key: KEY.API_KEY, value: '' })
    ElMessage.success('已清空接入配置，回到规则引擎模式')
    await load()
  } catch {
    /* 拦截器已统一提示 */
  } finally {
    stopping.value = false
  }
}

const exportJson = () => {
  jsonText.value = JSON.stringify({
    baseUrl: form.baseUrl,
    // 导出始终脱敏：即使输入框刚输入了新 Key 但未保存，也不导出明文
    apiKey: (hasKey.value || form.apiKey.trim()) ? '******' : '',
    enabled: aiEnabled.value,
    model: form.model,
    timeout: form.timeout,
    systemPrompt: systemPrompt.value,
    publishPrompt: publishPrompt.value,
    publishDailyLimit: publishDailyLimit.value,
    publishMaxImages: publishMaxImages.value,
    publishMaxImageMb: publishMaxImageMb.value,
    publishCacheHours: publishCacheHours.value
  }, null, 2)
}

const importJson = () => {
  try {
    const obj = JSON.parse(jsonText.value)
    if (typeof obj !== 'object' || obj === null) {
      throw new Error('格式不是对象')
    }
    if (typeof obj.baseUrl === 'string') form.baseUrl = obj.baseUrl
    if (typeof obj.apiKey === 'string' && obj.apiKey && obj.apiKey !== '******') form.apiKey = obj.apiKey
    if (typeof obj.enabled === 'boolean') aiEnabled.value = obj.enabled
    if (typeof obj.model === 'string' && obj.model) form.model = obj.model
    if (obj.timeout != null) form.timeout = parseInt(obj.timeout, 10) || 15000
    if (typeof obj.systemPrompt === 'string') systemPrompt.value = obj.systemPrompt
    if (typeof obj.publishPrompt === 'string') publishPrompt.value = obj.publishPrompt
    if (obj.publishDailyLimit != null) publishDailyLimit.value = parseInt(obj.publishDailyLimit, 10) || 0
    if (obj.publishMaxImages != null) publishMaxImages.value = parseInt(obj.publishMaxImages, 10) || 6
    if (obj.publishMaxImageMb != null) publishMaxImageMb.value = parseInt(obj.publishMaxImageMb, 10) || 10
    if (obj.publishCacheHours != null) {
      const h = parseInt(obj.publishCacheHours, 10)
      if (!Number.isNaN(h)) publishCacheHours.value = h
    }
    ElMessage.success('JSON 已回填到表单，点击「保存配置」生效')
  } catch (e) {
    ElMessage.error('JSON 解析失败：' + e.message)
  }
}

onMounted(load)
</script>

<style scoped>
.ai-switch-row { display: flex; align-items: center; gap: 8px; flex-wrap: wrap; margin-bottom: 14px; font-size: 13px; color: #606266; }
.ai-switch-tip { font-size: 12px; color: #909399; }
</style>
