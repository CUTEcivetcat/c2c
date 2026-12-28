<template>
  <div>
    <div style="display:flex;align-items:center;justify-content:space-between;margin-bottom:20px;flex-wrap:wrap;gap:10px">
      <div>
        <h2 style="font-size:22px;color:var(--el-text-color-primary);margin:0">📋 AI 发布日志与评测</h2>
        <p style="font-size:12px;color:#909399;margin:6px 0 0">
          AI 辅助发布调用日志、降级与缓存情况、品类/成色/价格指标统计（数据来源：ai_publish_log）
        </p>
      </div>
      <el-button type="primary" plain :loading="exporting" @click="exportCsv">⬇ 导出 CSV</el-button>
    </div>

    <!-- 监控与指标 -->
    <el-row :gutter="14" style="margin-bottom:16px">
      <el-col :span="6" v-for="card in statCards" :key="card.label" style="margin-bottom:12px">
        <el-card style="border-radius:14px" shadow="never">
          <div class="stat-label">{{ card.label }}</div>
          <div class="stat-num" :style="{ color: card.color || 'var(--el-text-color-primary)' }">{{ card.value }}</div>
          <div class="stat-sub">{{ card.sub }}</div>
        </el-card>
      </el-col>
    </el-row>

    <el-card style="border-radius:14px;margin-bottom:16px" shadow="never">
      <div class="status-row">
        <span>AI 总开关：<el-tag size="small" :type="stats.aiEnabled ? 'success' : 'info'">{{ stats.aiEnabled ? '已启用' : '已停用' }}</el-tag></span>
        <span>模型配置：<el-tag size="small" :type="stats.modelConfigured ? 'success' : 'info'">{{ stats.modelConfigured ? '已配置可用' : '未配置/规则模式' }}</el-tag></span>
        <span>模型熔断：<el-tag size="small" :type="stats.breakerOpen ? 'danger' : 'success'">{{ stats.breakerOpen ? '熔断中（规则降级）' : '正常' }}</el-tag></span>
        <span class="status-hint">品类/成色/价格命中率按用户反馈的最终值为准</span>
      </div>
    </el-card>

    <el-card style="border-radius:14px" shadow="never">
      <div class="filter-row">
        <el-date-picker v-model="dateRange" type="daterange" value-format="YYYY-MM-DD"
                        start-placeholder="开始日期" end-placeholder="结束日期" style="width:260px" @change="reload" />
        <el-input v-model="userId" placeholder="用户 ID" clearable style="width:120px" @keyup.enter="reload" />
        <el-select v-model="source" placeholder="来源" clearable style="width:130px" @change="reload">
          <el-option label="AI 识别 (model)" value="model" />
          <el-option label="混合估价 (hybrid)" value="hybrid" />
          <el-option label="规则模式 (rule)" value="rule" />
        </el-select>
        <el-select v-model="degraded" placeholder="是否降级" clearable style="width:130px" @change="reload">
          <el-option label="已降级" value="true" />
          <el-option label="未降级" value="false" />
        </el-select>
        <el-select v-model="cached" placeholder="缓存命中" clearable style="width:130px" @change="reload">
          <el-option label="命中缓存" value="true" />
          <el-option label="未命中" value="false" />
        </el-select>
        <el-button type="primary" plain @click="reload">查询</el-button>
        <el-button @click="resetFilters">重置</el-button>
      </div>

      <el-table :data="list" stripe v-loading="loading" style="width:100%">
        <el-table-column label="用户" width="130">
          <template #default="{ row }">
            <div>{{ row.userNickname || '用户' + row.userId }}</div>
            <div style="color:#b2bec3;font-size:12px">ID {{ row.userId }}</div>
          </template>
        </el-table-column>
        <el-table-column label="来源" width="110">
          <template #default="{ row }">
            <el-tag size="small" :type="sourceTagType(row.source)">{{ sourceText(row.source) }}</el-tag>
            <div v-if="row.cached" style="font-size:11px;color:#909399;margin-top:2px">缓存命中</div>
          </template>
        </el-table-column>
        <el-table-column label="图片" width="70">
          <template #default="{ row }">{{ row.imageCount }} 张</template>
        </el-table-column>
        <el-table-column label="品类（请求/预测/最终）" min-width="170">
          <template #default="{ row }">
            <div>请求：{{ row.categoryName || (row.categoryId ? '#' + row.categoryId : '—') }}</div>
            <div>预测：{{ row.predictedCategoryName || (row.predictedCategoryId ? '#' + row.predictedCategoryId : '—') }}</div>
            <div v-if="row.finalCategoryId != null" style="color:#606266">
              最终：{{ row.finalCategoryName || ('#' + row.finalCategoryId) }}
            </div>
          </template>
        </el-table-column>
        <el-table-column label="成色" width="110">
          <template #default="{ row }">
            <div>预测：{{ conditionText(row.predictedCondition) }}</div>
            <div v-if="row.finalCondition != null" style="color:#606266">最终：{{ conditionText(row.finalCondition) }}</div>
          </template>
        </el-table-column>
        <el-table-column label="价格区间 / 建议价" min-width="170">
          <template #default="{ row }">
            <template v-if="row.priceMin != null || row.priceMax != null || row.priceSuggest != null">
              <div>¥{{ fmt(row.priceMin) }} ~ ¥{{ fmt(row.priceMax) }}</div>
              <div style="color:#2980b9">建议 ¥{{ fmt(row.priceSuggest) }}</div>
              <div v-if="row.finalPrice != null" style="color:#606266;font-size:12px">最终 ¥{{ fmt(row.finalPrice) }}</div>
            </template>
            <span v-else style="color:#b2bec3">—</span>
          </template>
        </el-table-column>
        <el-table-column label="置信度" width="80">
          <template #default="{ row }">{{ row.confidence != null ? Math.round(Number(row.confidence) * 100) + '%' : '—' }}</template>
        </el-table-column>
        <el-table-column label="耗时" width="80">
          <template #default="{ row }">{{ row.latencyMs != null ? row.latencyMs + 'ms' : '—' }}</template>
        </el-table-column>
        <el-table-column label="模型 / 降级原因" min-width="150">
          <template #default="{ row }">
            <div style="font-size:12px;color:#606266">{{ row.model || '—' }}</div>
            <div v-if="row.promptVersion || row.configVersion" style="font-size:11px;color:#b2bec3">
              <span v-if="row.promptVersion">提示词 {{ row.promptVersion }}</span>
              <span v-if="row.configVersion"> · 配置 {{ String(row.configVersion).slice(0, 8) }}</span>
            </div>
            <div v-if="row.fallbackReason" style="font-size:12px;color:#d35400">{{ fallbackText(row.fallbackReason) }}</div>
          </template>
        </el-table-column>
        <el-table-column label="采纳/修改" width="100">
          <template #default="{ row }">
            <div>采纳：{{ yesNo(row.accepted) }}</div>
            <div>修改：{{ yesNo(row.userEdited) }}</div>
          </template>
        </el-table-column>
        <el-table-column prop="createdAt" label="时间" width="170">
          <template #default="{ row }">{{ formatTime(row.createdAt) }}</template>
        </el-table-column>
      </el-table>

      <div style="margin-top:16px;text-align:center">
        <el-pagination layout="prev,pager,next,total" :total="total" :page-size="size"
                       v-model:current-page="page" @change="load" />
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { adminApi } from '@/api/request'
import { ElMessage } from 'element-plus'

const list = ref([])
const total = ref(0)
const page = ref(1)
const size = ref(10)
const loading = ref(false)
const exporting = ref(false)
const dateRange = ref([])
const userId = ref('')
const source = ref('')
const degraded = ref('')
const cached = ref('')

const stats = reactive({
  total: 0, modelCount: 0, hybridCount: 0, ruleCount: 0,
  avgLatencyMs: 0, cachedCount: 0, cacheHitRate: 0,
  degradedCount: 0, degradedRate: 0, modelSuccessRate: 0,
  acceptedCount: 0, acceptRate: 0,
  catTotal: 0, categoryAccuracy: 0, condTotal: 0, conditionAccuracy: 0,
  priceTotal: 0, priceHitRate: 0,
  aiEnabled: true, modelConfigured: false, breakerOpen: false
})

const percent = (v) => {
  const n = Number(v || 0)
  return (n * 100).toFixed(1) + '%'
}
const fmt = (v) => v == null ? '—' : Number(v).toFixed(2).replace(/\.00$/, '')
const sourceText = (s) => ({ model: 'AI 识别', hybrid: '混合估价', rule: '规则模式' }[s] || s || '—')
const sourceTagType = (s) => ({ model: 'primary', hybrid: 'success', rule: 'info' }[s] || 'info')
const conditionText = (c) => c == null ? '—' : ({ 1: '全新', 2: '几乎全新', 3: '轻微使用', 4: '明显使用' }[c] || ('成色' + c))
const fallbackText = (code) => ({
  ai_disabled: 'AI 已停用',
  model_not_configured: '未配置模型',
  circuit_open: '模型熔断中',
  daily_limit: '今日额度用尽',
  model_timeout: '模型超时',
  model_error: '模型调用失败',
  model_empty: '模型空回复',
  parse_error: '输出解析失败'
}[code] || code)
const yesNo = (v) => v == null ? '—' : (v ? '是' : '否')
const formatTime = (t) => t ? String(t).replace('T', ' ').slice(0, 19) : '—'

const statCards = computed(() => [
  {
    label: '调用总数', value: stats.total, color: 'var(--el-text-color-primary)',
    sub: `AI ${stats.modelCount + stats.hybridCount}（纯模型 ${stats.modelCount} / 混合 ${stats.hybridCount}）· 规则 ${stats.ruleCount}`
  },
  {
    label: '模型成功率 / 降级率', value: percent(stats.modelSuccessRate), color: '#2980b9',
    sub: `降级 ${stats.degradedCount} 次（${percent(stats.degradedRate)}）`
  },
  {
    label: '缓存命中率', value: percent(stats.cacheHitRate), color: '#1e8449',
    sub: `命中 ${stats.cachedCount} 次`
  },
  {
    label: '平均耗时', value: Math.round(Number(stats.avgLatencyMs || 0)) + ' ms', color: '#8e44ad',
    sub: '端到端耗时'
  },
  {
    label: '品类准确率', value: percent(stats.categoryAccuracy), color: '#d35400',
    sub: `有效样本 ${stats.catTotal}`
  },
  {
    label: '成色准确率', value: percent(stats.conditionAccuracy), color: '#d35400',
    sub: `有效样本 ${stats.condTotal}`
  },
  {
    label: '价格区间命中率', value: percent(stats.priceHitRate), color: '#c0392b',
    sub: `有效样本 ${stats.priceTotal}`
  },
  {
    label: '用户采纳率', value: percent(stats.acceptRate), color: '#16a085',
    sub: `采纳 ${stats.acceptedCount} 次`
  }
])

const buildParams = () => ({
  startTime: dateRange.value?.[0] || undefined,
  endTime: dateRange.value?.[1] || undefined,
  userId: userId.value ? Number(userId.value) : undefined,
  source: source.value || undefined,
  degraded: degraded.value === '' ? undefined : degraded.value === 'true',
  cached: cached.value === '' ? undefined : cached.value === 'true'
})

const load = async () => {
  loading.value = true
  try {
    const res = await adminApi.getAiPublishLogs({ page: page.value, size: size.value, ...buildParams() })
    list.value = res.records || []
    total.value = Number(res.total || 0)
    const st = await adminApi.getAiPublishStats()
    Object.assign(stats, st || {})
  } catch (e) { /* 拦截器已提示 */ } finally {
    loading.value = false
  }
}

const reload = () => { page.value = 1; load() }
const resetFilters = () => {
  dateRange.value = []
  userId.value = ''
  source.value = ''
  degraded.value = ''
  cached.value = ''
  reload()
}

const exportCsv = async () => {
  exporting.value = true
  try {
    const rows = await adminApi.exportAiPublishLogs(buildParams())
    if (!rows || !rows.length) { ElMessage.warning('暂无可导出的发布日志'); return }
    const header = ['ID', '用户ID', '用户昵称', '请求ID', '图片数', '图片指纹', '请求品类', '预测品类', '最终品类',
      '预测成色', '最终成色', '来源', '模型', '提示词版本', '配置版本', '最低价', '最高价', '建议价', '最终售价', '置信度', '耗时ms',
      '缓存命中', '降级原因', '是否采纳', '是否修改', '时间']
    const lines = [header.join(',')]
    for (const r of rows) {
      lines.push([
        r.id, r.userId, csv(r.userNickname), csv(r.requestId), r.imageCount, csv(r.imageHash),
        csv(r.categoryName || r.categoryId), csv(r.predictedCategoryName || r.predictedCategoryId),
        csv(r.finalCategoryName || r.finalCategoryId), r.predictedCondition, r.finalCondition, r.source, csv(r.model),
        csv(r.promptVersion), csv(r.configVersion),
        r.priceMin, r.priceMax, r.priceSuggest, r.finalPrice, r.confidence, r.latencyMs,
        r.cached ? '是' : '否', csv(r.fallbackReason),
        r.accepted == null ? '' : (r.accepted ? '是' : '否'),
        r.userEdited == null ? '' : (r.userEdited ? '是' : '否'),
        formatTime(r.createdAt)
      ].join(','))
    }
    const blob = new Blob(['﻿' + lines.join('\r\n')], { type: 'text/csv;charset=utf-8' })
    const url = URL.createObjectURL(blob)
    const a = document.createElement('a')
    a.href = url
    a.download = 'ai-publish-logs-' + new Date().toISOString().slice(0, 10) + '.csv'
    a.click()
    URL.revokeObjectURL(url)
    ElMessage.success('已导出 ' + rows.length + ' 条日志')
  } catch (e) { /* 拦截器已提示 */ } finally {
    exporting.value = false
  }
}

const csv = (v) => {
  if (v == null) return ''
  const s = String(v)
  return /[",\n\r]/.test(s) ? '"' + s.replace(/"/g, '""') + '"' : s
}

onMounted(load)
</script>

<style scoped>
.stat-label { font-size: 12px; color: #909399; margin-bottom: 6px; }
.stat-num { font-size: 24px; font-weight: 700; line-height: 1.2; }
.stat-sub { font-size: 11px; color: #909399; margin-top: 6px; line-height: 1.5; }
.status-row { display: flex; align-items: center; gap: 22px; flex-wrap: wrap; font-size: 13px; color: #606266; }
.status-hint { margin-left: auto; font-size: 12px; color: #b2bec3; }
.filter-row { display: flex; gap: 10px; flex-wrap: wrap; margin-bottom: 16px; align-items: center; }
</style>
