<template>
  <div>
    <h2 style="font-size:22px;margin-bottom:20px;color:var(--el-text-color-primary)">⚙️ 系统设置</h2>

    <el-alert type="warning" :closable="false" style="margin-bottom:16px"
              title="本页配置保存后即时生效（Redis 缓存热更新），每次修改都会记录操作日志。仅总管理员可见本页面。" />

    <!-- 验证码回显 -->
    <el-card style="border-radius:14px;margin-bottom:20px" v-loading="loading">
      <template #header>
        <span style="font-weight:700">验证码回显</span>
        <el-tag type="danger" size="small" style="margin-left:10px">高危</el-tag>
      </template>
      <p style="font-size:13px;color:#909399;margin:0 0 16px">
        开启后，「发送验证码」接口会在响应中明文返回验证码（前端自动填充输入框），仅供本地/演示环境联调使用。
        <b>生产环境必须保持关闭</b>——开启时任何人都能从接口响应读到验证码，进而接管任意账号。
      </p>
      <div style="display:flex;align-items:center;gap:16px">
        <el-switch v-model="echoCode" active-text="开启" inactive-text="关闭" />
        <el-button type="primary" plain :loading="savingEcho" @click="saveEcho">保存</el-button>
        <span style="font-size:12px;color:#b2bec3">当前：{{ echoCode ? '开启（验证码将回显）' : '关闭（安全）' }}</span>
      </div>
    </el-card>

    <!-- 用户登录失败锁定与频率限制 -->
    <el-card style="border-radius:14px;margin-bottom:20px" v-loading="loading">
      <template #header><span style="font-weight:700">用户登录失败锁定与重试设置</span></template>
      <p style="font-size:13px;color:#909399;margin:0 0 16px">
        用户连续登录失败达到上限后临时锁定一段时间；同一账号/浏览器在统计窗口内登录请求超过频率上限时，接口返回 429 并提示「X 分钟后重试」。
        关闭锁定开关则不做失败次数限制（不推荐）。
      </p>
      <el-form label-width="150px" style="max-width:620px">
        <el-form-item label="启用失败锁定">
          <el-switch v-model="userLockEnabled" />
        </el-form-item>
        <el-form-item label="失败次数上限">
          <el-input-number v-model="userMaxAttempts" :min="1" :max="20" />
          <span style="margin-left:10px;font-size:12px;color:#b2bec3">连续失败达到该次数即触发锁定</span>
        </el-form-item>
        <el-form-item label="锁定时长(分钟)">
          <el-input-number v-model="userLockMinutes" :min="1" :max="1440" />
          <span style="margin-left:10px;font-size:12px;color:#b2bec3">锁定期间登录提示剩余重试分钟数</span>
        </el-form-item>
        <el-form-item label="登录频率上限(次)">
          <el-input-number v-model="userRateLimit" :min="1" :max="100" />
          <span style="margin-left:10px;font-size:12px;color:#b2bec3">窗口内最多允许的登录请求次数</span>
        </el-form-item>
        <el-form-item label="频率统计窗口(秒)">
          <el-input-number v-model="userRateWindow" :min="10" :max="3600" :step="10" />
          <span style="margin-left:10px;font-size:12px;color:#b2bec3">触发限流后提示的重试分钟数按剩余窗口计算</span>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :loading="savingUserLock" @click="saveUserLock">保存</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <!-- 管理员登录失败锁定与频率限制 -->
    <el-card style="border-radius:14px" v-loading="loading">
      <template #header><span style="font-weight:700">管理员登录失败锁定与重试设置</span></template>
      <p style="font-size:13px;color:#909399;margin:0 0 16px">
        管理员账号连续登录失败达到上限后锁定一段时间，并在登录请求过于频繁时提示重试时间，防止在线爆破管理后台。关闭开关则不做次数限制（不推荐）。
      </p>
      <el-form label-width="150px" style="max-width:620px">
        <el-form-item label="启用锁定">
          <el-switch v-model="lockEnabled" />
        </el-form-item>
        <el-form-item label="失败次数上限">
          <el-input-number v-model="maxAttempts" :min="1" :max="20" />
          <span style="margin-left:10px;font-size:12px;color:#b2bec3">连续失败达到该次数即触发锁定</span>
        </el-form-item>
        <el-form-item label="锁定时长(分钟)">
          <el-input-number v-model="lockMinutes" :min="1" :max="1440" />
          <span style="margin-left:10px;font-size:12px;color:#b2bec3">锁定期间登录提示剩余重试分钟数</span>
        </el-form-item>
        <el-form-item label="登录频率上限(次)">
          <el-input-number v-model="adminRateLimit" :min="1" :max="100" />
          <span style="margin-left:10px;font-size:12px;color:#b2bec3">窗口内最多允许的登录请求次数</span>
        </el-form-item>
        <el-form-item label="频率统计窗口(秒)">
          <el-input-number v-model="adminRateWindow" :min="10" :max="3600" :step="10" />
          <span style="margin-left:10px;font-size:12px;color:#b2bec3">触发限流后提示的重试分钟数按剩余窗口计算</span>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :loading="savingLock" @click="saveLock">保存</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <!-- 订单自动发货 -->
    <el-card style="border-radius:14px;margin-top:20px">
      <template #header><span style="font-weight:700">订单自动发货（模拟物流）</span></template>
      <p style="font-size:13px;color:#909399;margin:0 0 16px">
        买家付款后，卖家超过设定时间仍未发货的，系统会调用模拟物流公司自动生成快递公司与运单号并代为发货；
        到时间的一半时先给卖家发一次发货提醒。填 0 表示关闭自动发货，只保留手动发货。
      </p>
      <el-form label-width="120px" style="max-width:560px">
        <el-form-item label="自动发货时限">
          <el-input-number v-model="autoShipMinutes" :min="0" :max="1440" />
          <span style="margin-left:10px;font-size:12px;color:#b2bec3">单位：分钟，0 = 关闭</span>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :loading="savingAutoShip" @click="saveAutoShip">保存</el-button>
          <span style="font-size:12px;color:#b2bec3;margin-left:10px">
            {{ autoShipMinutes > 0 ? `付款后 ${autoShipMinutes} 分钟未发货即自动发货，${Math.floor(autoShipMinutes / 2)} 分钟时提醒卖家` : '当前：仅手动发货' }}
          </span>
        </el-form-item>
      </el-form>
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { adminApi } from '@/api/request'

const loading = ref(false)
const savingEcho = ref(false)
const savingLock = ref(false)

const echoCode = ref(false)
const lockEnabled = ref(true)
const maxAttempts = ref(5)
const lockMinutes = ref(15)
const adminRateLimit = ref(10)
const adminRateWindow = ref(60)
const userLockEnabled = ref(true)
const userMaxAttempts = ref(5)
const userLockMinutes = ref(15)
const userRateLimit = ref(10)
const userRateWindow = ref(60)

const KEY = {
  ECHO: 'sys.sms-echo-code',
  LOCK_ENABLED: 'security.admin-login-lock.enabled',
  LOCK_MAX: 'security.admin-login-lock.max-attempts',
  LOCK_MINUTES: 'security.admin-login-lock.lock-minutes',
  ADMIN_RATE_LIMIT: 'security.admin-login-rate-limit.limit',
  ADMIN_RATE_WINDOW: 'security.admin-login-rate-limit.window-seconds',
  USER_LOCK_ENABLED: 'security.user-login-lock.enabled',
  USER_LOCK_MAX: 'security.user-login-lock.max-attempts',
  USER_LOCK_MINUTES: 'security.user-login-lock.lock-minutes',
  USER_RATE_LIMIT: 'security.user-login-rate-limit.limit',
  USER_RATE_WINDOW: 'security.user-login-rate-limit.window-seconds',
  AUTO_SHIP: 'order.auto-ship-minutes'
}

const autoShipMinutes = ref(0)
const savingAutoShip = ref(false)
const savingUserLock = ref(false)

const saveAutoShip = async () => {
  savingAutoShip.value = true
  try {
    await adminApi.updateConfig({ key: KEY.AUTO_SHIP, value: String(autoShipMinutes.value) })
    ElMessage.success('自动发货设置已保存并即时生效')
  } catch {
    /* 拦截器已统一提示错误 */
  } finally {
    savingAutoShip.value = false
  }
}

const load = async () => {
  loading.value = true
  try {
    const list = await adminApi.getConfigs()
    const map = {}
    ;(list || []).forEach(c => { map[c.configKey] = c.configValue })
    echoCode.value = map[KEY.ECHO] === 'true'
    lockEnabled.value = map[KEY.LOCK_ENABLED] !== 'false'
    maxAttempts.value = parseInt(map[KEY.LOCK_MAX] || '5', 10)
    lockMinutes.value = parseInt(map[KEY.LOCK_MINUTES] || '15', 10)
    adminRateLimit.value = parseInt(map[KEY.ADMIN_RATE_LIMIT] || '10', 10)
    adminRateWindow.value = parseInt(map[KEY.ADMIN_RATE_WINDOW] || '60', 10)
    userLockEnabled.value = map[KEY.USER_LOCK_ENABLED] !== 'false'
    userMaxAttempts.value = parseInt(map[KEY.USER_LOCK_MAX] || '5', 10)
    userLockMinutes.value = parseInt(map[KEY.USER_LOCK_MINUTES] || '15', 10)
    userRateLimit.value = parseInt(map[KEY.USER_RATE_LIMIT] || '10', 10)
    userRateWindow.value = parseInt(map[KEY.USER_RATE_WINDOW] || '60', 10)
    autoShipMinutes.value = parseInt(map[KEY.AUTO_SHIP] || '0', 10)
  } finally {
    loading.value = false
  }
}

const saveEcho = async () => {
  savingEcho.value = true
  try {
    await adminApi.updateConfig({ key: KEY.ECHO, value: String(echoCode.value) })
    ElMessage.success('验证码回显设置已保存并即时生效')
  } catch {
    /* 拦截器已统一提示错误 */
  } finally {
    savingEcho.value = false
  }
}

const saveLock = async () => {
  savingLock.value = true
  try {
    await Promise.all([
      adminApi.updateConfig({ key: KEY.LOCK_ENABLED, value: String(lockEnabled.value) }),
      adminApi.updateConfig({ key: KEY.LOCK_MAX, value: String(maxAttempts.value) }),
      adminApi.updateConfig({ key: KEY.LOCK_MINUTES, value: String(lockMinutes.value) }),
      adminApi.updateConfig({ key: KEY.ADMIN_RATE_LIMIT, value: String(adminRateLimit.value) }),
      adminApi.updateConfig({ key: KEY.ADMIN_RATE_WINDOW, value: String(adminRateWindow.value) })
    ])
    ElMessage.success('管理员登录重试设置已保存并即时生效')
  } catch {
    /* 拦截器已统一提示错误 */
  } finally {
    savingLock.value = false
  }
}

const saveUserLock = async () => {
  savingUserLock.value = true
  try {
    await Promise.all([
      adminApi.updateConfig({ key: KEY.USER_LOCK_ENABLED, value: String(userLockEnabled.value) }),
      adminApi.updateConfig({ key: KEY.USER_LOCK_MAX, value: String(userMaxAttempts.value) }),
      adminApi.updateConfig({ key: KEY.USER_LOCK_MINUTES, value: String(userLockMinutes.value) }),
      adminApi.updateConfig({ key: KEY.USER_RATE_LIMIT, value: String(userRateLimit.value) }),
      adminApi.updateConfig({ key: KEY.USER_RATE_WINDOW, value: String(userRateWindow.value) })
    ])
    ElMessage.success('用户登录重试设置已保存并即时生效')
  } catch {
    /* 拦截器已统一提示错误 */
  } finally {
    savingUserLock.value = false
  }
}

onMounted(load)
</script>
