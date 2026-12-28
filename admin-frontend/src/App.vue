<template>
  <div class="admin-layout">
    <aside class="admin-sidebar" :class="{ collapsed }">
      <div class="sidebar-brand">
        <span class="brand-icon">🔄</span>
        <div class="brand-text" v-show="!collapsed">
          <strong>青禾集市</strong>
          <small>管理后台</small>
        </div>
      </div>
      <nav class="sidebar-nav">
        <!-- 分组小标题：展开态显示；收起态只留一条细分隔线 -->
        <div class="nav-group-title" v-show="!collapsed">概览</div>
        <el-tooltip :content="'数据大屏'" placement="right" :disabled="!collapsed">
        <router-link v-if="hasPerm('dashboard')" to="/dashboard" class="nav-item"><el-icon><DataAnalysis /></el-icon><span v-show="!collapsed">数据大屏</span></router-link>
        </el-tooltip>

        <div class="nav-group-title" v-show="!collapsed">用户与权限</div>
        <div class="nav-divider" v-show="collapsed"></div>
        <el-tooltip :content="'用户管理'" placement="right" :disabled="!collapsed">
        <router-link v-if="hasPerm('users')" to="/users" class="nav-item"><el-icon><User /></el-icon><span v-show="!collapsed">用户管理</span></router-link>
        </el-tooltip>
        <el-tooltip :content="'权限管理'" placement="right" :disabled="!collapsed">
        <router-link v-if="isTop" to="/permissions" class="nav-item"><el-icon><Lock /></el-icon><span v-show="!collapsed">权限管理</span></router-link>
        </el-tooltip>

        <div class="nav-group-title" v-show="!collapsed">交易</div>
        <div class="nav-divider" v-show="collapsed"></div>
        <el-tooltip :content="'商品管理'" placement="right" :disabled="!collapsed">
        <router-link v-if="hasPerm('products')" to="/products" class="nav-item"><el-icon><Goods /></el-icon><span v-show="!collapsed">商品管理</span></router-link>
        </el-tooltip>
        <el-tooltip :content="'分类管理'" placement="right" :disabled="!collapsed">
        <router-link v-if="hasPerm('products')" to="/category" class="nav-item"><el-icon><FolderOpened /></el-icon><span v-show="!collapsed">分类管理</span></router-link>
        </el-tooltip>
        <el-tooltip :content="'订单管理'" placement="right" :disabled="!collapsed">
        <router-link v-if="hasPerm('orders')" to="/orders" class="nav-item"><el-icon><Document /></el-icon><span v-show="!collapsed">订单管理</span></router-link>
        </el-tooltip>
        <el-tooltip :content="'优惠券管理'" placement="right" :disabled="!collapsed">
        <router-link v-if="hasPerm('coupon')" to="/coupon" class="nav-item"><el-icon><Ticket /></el-icon><span v-show="!collapsed">优惠券管理</span></router-link>
        </el-tooltip>

        <div class="nav-group-title" v-show="!collapsed">内容与审核</div>
        <div class="nav-divider" v-show="collapsed"></div>
        <el-tooltip :content="'审核管理'" placement="right" :disabled="!collapsed">
        <router-link v-if="hasPerm('review')" to="/review" class="nav-item"><el-icon><Checked /></el-icon><span v-show="!collapsed">审核管理</span></router-link>
        </el-tooltip>
        <el-tooltip :content="'建议反馈'" placement="right" :disabled="!collapsed">
        <router-link v-if="hasPerm('review')" to="/suggestion" class="nav-item"><el-icon><ChatLineRound /></el-icon><span v-show="!collapsed">建议反馈</span></router-link>
        </el-tooltip>
        <el-tooltip :content="'公告管理'" placement="right" :disabled="!collapsed">
        <router-link v-if="hasPerm('announcement')" to="/announcement" class="nav-item"><el-icon><Bell /></el-icon><span v-show="!collapsed">公告管理</span></router-link>
        </el-tooltip>
        <el-tooltip :content="'活动弹窗'" placement="right" :disabled="!collapsed">
        <router-link v-if="hasPerm('announcement')" to="/popup" class="nav-item"><el-icon><Promotion /></el-icon><span v-show="!collapsed">活动弹窗</span></router-link>
        </el-tooltip>

        <div class="nav-group-title" v-show="!collapsed">系统与 AI</div>
        <div class="nav-divider" v-show="collapsed"></div>
        <el-tooltip :content="'系统设置'" placement="right" :disabled="!collapsed">
        <router-link v-if="isTop" to="/config" class="nav-item"><el-icon><Setting /></el-icon><span v-show="!collapsed">系统设置</span></router-link>
        </el-tooltip>
        <el-tooltip :content="'安全设置'" placement="right" :disabled="!collapsed">
        <router-link to="/security" class="nav-item"><el-icon><Key /></el-icon><span v-show="!collapsed">安全设置</span></router-link>
        </el-tooltip>
        <el-tooltip :content="'AI 接入配置'" placement="right" :disabled="!collapsed">
        <router-link v-if="isTop" to="/ai-config" class="nav-item"><el-icon><Cpu /></el-icon><span v-show="!collapsed">AI 接入</span></router-link>
        </el-tooltip>
        <el-tooltip :content="'FAQ 知识库'" placement="right" :disabled="!collapsed">
        <router-link v-if="hasPerm('ai')" to="/faq" class="nav-item"><el-icon><QuestionFilled /></el-icon><span v-show="!collapsed">FAQ 知识库</span></router-link>
        </el-tooltip>
        <el-tooltip :content="'对话看板'" placement="right" :disabled="!collapsed">
        <router-link v-if="hasPerm('ai')" to="/ai-chat" class="nav-item"><el-icon><ChatDotRound /></el-icon><span v-show="!collapsed">对话看板</span></router-link>
        </el-tooltip>
        <el-tooltip :content="'发布日志'" placement="right" :disabled="!collapsed">
        <router-link v-if="hasPerm('ai')" to="/ai-publish-logs" class="nav-item"><el-icon><Document /></el-icon><span v-show="!collapsed">发布日志</span></router-link>
        </el-tooltip>
      </nav>
      <!-- 收起按钮（导航与退出之间，居中） -->
      <div class="sidebar-collapse">
        <button class="collapse-btn" @click="collapsed = !collapsed">
          <el-icon><ArrowLeft v-if="!collapsed" /><ArrowRight v-else /></el-icon>
        </button>
      </div>
      <div class="sidebar-footer">
        <div class="admin-user">
          <el-avatar :size="32" class="admin-avatar">{{ adminName.charAt(0) || 'A' }}</el-avatar>
          <div class="admin-info" v-show="!collapsed">
            <strong class="admin-nick">{{ adminName || '管理员' }}</strong>
            <small>在线</small>
          </div>
        </div>
        <button class="logout-btn" @click="logout">
          <el-icon><SwitchButton /></el-icon><span v-show="!collapsed">退出后台</span>
        </button>
      </div>
    </aside>
    <main class="admin-main" :class="{ collapsed }">
      <router-view />
    </main>
  </div>
</template>

<script setup>
import { ref, computed } from 'vue'
import { useRouter } from 'vue-router'
const router = useRouter()
const collapsed = ref(true)
const adminUser = computed(() => {
  try {
    return JSON.parse(localStorage.getItem('admin_user') || '{}')
  } catch { return {} }
})
// 总管理员（admin_level=2；username=admin 兜底，兼容漏执行迁移/旧后端时序）恒有全部权限
const isTop = computed(() => adminUser.value.adminLevel === 2 || adminUser.value.username === 'admin')
// 次级/子级管理员按 adminPerms 勾选的模块显示菜单
const hasPerm = (code) => isTop.value || (adminUser.value.adminPerms || '').split(',').includes(code)
const adminName = computed(() => adminUser.value.nickname || adminUser.value.username || '')
const logout = () => {
  localStorage.removeItem('admin_token')
  localStorage.removeItem('admin_user')
  router.push('/login')
}
</script>

<style>
*{margin:0;padding:0;box-sizing:border-box}
html,body,#app{min-height:100%}
html{background:#0a0a0a;color-scheme:dark}
body{font-family:-apple-system,BlinkMacSystemFont,"PingFang SC","Microsoft YaHei",sans-serif;background:#0a0a0a;color:#dcdce1}
.admin-layout{display:flex;min-height:100vh}
.admin-sidebar{width:220px;background:#0d0d0f;border-right:1px solid rgba(255,255,255,0.08);color:#fff;display:flex;flex-direction:column;position:fixed;top:0;left:0;bottom:0;z-index:100;transition:width 0.25s cubic-bezier(0.4,0,0.2,1)}
.admin-sidebar.collapsed{width:60px}
.sidebar-brand{display:flex;align-items:center;gap:10px;padding:20px;border-bottom:1px solid rgba(255,255,255,0.08);flex-shrink:0}
.brand-icon{font-size:24px;flex-shrink:0}
.brand-text{display:flex;flex-direction:column;line-height:1.2;overflow:hidden}
.brand-text strong{font-size:17px;letter-spacing:1px;white-space:nowrap}
.brand-text small{font-size:11px;color:rgba(255,255,255,0.5);margin-top:2px;white-space:nowrap}
/* 菜单区可滚动：窗口高度不够时菜单内部滚动，底部收起按钮与管理员卡片始终可见 */
.sidebar-nav{flex:1;min-height:0;padding:12px 0;overflow-y:auto;overflow-x:hidden;scrollbar-width:thin;scrollbar-color:rgba(255,255,255,0.18) transparent}
.sidebar-nav::-webkit-scrollbar{width:4px}
.sidebar-nav::-webkit-scrollbar-thumb{background:rgba(255,255,255,0.18);border-radius:2px}
/* 分组小标题（展开态）与细分隔线（收起态） */
.nav-group-title{padding:14px 20px 6px;font-size:11px;letter-spacing:1px;color:rgba(255,255,255,0.35);white-space:nowrap}
.nav-divider{height:1px;margin:8px 14px;background:rgba(255,255,255,0.08)}
.nav-item{display:flex;align-items:center;gap:10px;padding:12px 20px;color:rgba(255,255,255,0.65);text-decoration:none;font-size:14px;transition:all 0.2s;border-left:3px solid transparent;white-space:nowrap}
.admin-sidebar.collapsed .nav-item{padding:14px 0;justify-content:center;border-left:none}
.nav-item:hover{color:#fff;background:rgba(255,255,255,0.06)}
.nav-item.router-link-active{color:#fff;background:rgba(255,255,255,0.12);border-left-color:#f4f4f5}
.sidebar-footer{padding:14px 16px;border-top:1px solid rgba(255,255,255,0.08);position:relative;flex-shrink:0;background:inherit}
.admin-sidebar.collapsed .sidebar-footer{padding:14px 8px}
.admin-user{display:flex;align-items:center;gap:10px;padding:6px 4px 12px}
.admin-sidebar.collapsed .admin-user{justify-content:center;padding:6px 0 12px}
.admin-avatar{background:linear-gradient(135deg,#f4f4f5,#a1a1aa);color:#0a0a0a !important;font-weight:700;flex-shrink:0}
.admin-info{display:flex;flex-direction:column;line-height:1.3;min-width:0}
.admin-nick{font-size:13px;white-space:nowrap;overflow:hidden;text-overflow:ellipsis}
.admin-info small{font-size:11px;color:#00b894}
.logout-btn{width:100%;padding:9px;border:1px solid rgba(255,255,255,0.15);background:transparent;color:rgba(255,255,255,0.8);border-radius:8px;cursor:pointer;font-size:13px;display:flex;align-items:center;justify-content:center;gap:6px;transition:all 0.2s}
.admin-sidebar.collapsed .logout-btn span{display:none}
.logout-btn:hover{background:rgba(231,76,60,0.25);border-color:#e74c3c;color:#fff}

/* 收起按钮容器（居中） */
.sidebar-collapse {
  display: flex; justify-content: center; padding: 8px 0; flex-shrink: 0;
  border-top: 1px solid rgba(255,255,255,0.06);
}

/* 收起按钮 */
.collapse-btn {
  width: 36px; height: 36px; border: none; border-radius: 10px;
  background: rgba(255,255,255,0.08);
  color: rgba(255,255,255,0.5); cursor: pointer;
  display: flex; align-items: center; justify-content: center;
  font-size: 16px; transition: all 0.25s ease;
}
.collapse-btn:hover {
  background: rgba(255,255,255,0.18); color: #ffffff;
  transform: scale(1.1);
}
.collapse-btn:active { transform: scale(0.95); }
.admin-sidebar.collapsed .collapse-btn {
  background: rgba(255,255,255,0.06);
}

.admin-main{flex:1;margin-left:220px;padding:24px;overflow-x:hidden;background:#0a0a0a;transition:margin-left 0.25s cubic-bezier(0.4,0,0.2,1)}
.admin-main.collapsed{margin-left:60px}

/* ===== 全局 uiverse 风格覆盖 ===== */

/* 卡片统一样式 */
.admin-main .el-card {
  border-radius: 16px !important;
  border: 1px solid rgba(255,255,255,0.08) !important;
  background: #141416 !important;
  color: #e5e7eb;
  transition: all 0.25s ease !important;
}
.admin-main .el-card:hover {
  box-shadow: 0 8px 28px rgba(0,0,0,0.45) !important;
}

/* 表格统一样式 */
.admin-main .el-table {
  border-radius: 14px;
  overflow: hidden;
}
.admin-main .el-table th.el-table__cell {
  background: #1a1a1d !important;
  font-weight: 700 !important;
  color: #e5e7eb !important;
}
.admin-main .el-table--striped .el-table__body tr.el-table__row--striped td {
  background: #17171a !important;
}

/* 输入框统一样式 */
.admin-main .el-input__wrapper {
  border-radius: 12px !important;
  box-shadow: 0 0 0 1px rgba(255,255,255,0.12) inset !important;
  background: #17171a !important;
  transition: all 0.2s ease !important;
}
.admin-main .el-input__wrapper:focus-within {
  box-shadow: 0 0 0 3px rgba(255,255,255,0.14) !important;
  border-color: #d4d4d8 !important;
}
.admin-main .el-select .el-input__wrapper {
  border-radius: 12px !important;
}

/* 按钮统一样式 */
.admin-main .el-button {
  border-radius: 10px !important;
  font-weight: 600 !important;
  transition: all 0.2s ease !important;
}
.admin-main .el-button--primary {
  background: linear-gradient(135deg, #e4e4e7, #c4c4cc) !important;
  border: none !important;
  color: #0a0a0a !important;
}
.admin-main .el-button--primary:hover {
  background: linear-gradient(135deg, #efeff1, #d4d4d8) !important;
  transform: translateY(-1px);
  box-shadow: 0 4px 14px rgba(255,255,255,0.16) !important;
}
.admin-main .el-button--primary:active {
  transform: translateY(0);
}
.admin-main .el-button--success {
  background: linear-gradient(135deg, #67c23a, #85ce61) !important;
  border: none !important;
  color: #fff !important;
}
.admin-main .el-button--success:hover {
  box-shadow: 0 4px 14px rgba(103,194,58,0.3) !important;
  transform: translateY(-1px);
}
.admin-main .el-button--warning {
  background: linear-gradient(135deg, #e6a23c, #f0b84d) !important;
  border: none !important;
  color: #fff !important;
}
.admin-main .el-button--warning:hover {
  box-shadow: 0 4px 14px rgba(230,162,60,0.3) !important;
  transform: translateY(-1px);
}
.admin-main .el-button--danger {
  background: linear-gradient(135deg, #e74c3c, #f06b5a) !important;
  border: none !important;
  color: #fff !important;
}
.admin-main .el-button--danger:hover {
  box-shadow: 0 4px 14px rgba(231,76,60,0.3) !important;
  transform: translateY(-1px);
}
.admin-main .el-button.is-plain {
  background: transparent !important;
  border: 1.5px solid currentColor !important;
}
.admin-main .el-button--primary.is-plain {
  color: #d4d4d8 !important;
}
.admin-main .el-button--primary.is-plain:hover {
  background: rgba(255,255,255,0.12) !important;
  color: #ffffff !important;
  box-shadow: 0 4px 14px rgba(255,255,255,0.08) !important;
}
.admin-main .el-button--success.is-plain {
  color: #67c23a !important;
}
.admin-main .el-button--success.is-plain:hover {
  background: rgba(103,194,58,0.14) !important;
  color: #5daf34 !important;
}
.admin-main .el-button--warning.is-plain {
  color: #e6a23c !important;
}
.admin-main .el-button--warning.is-plain:hover {
  background: rgba(230,162,60,0.14) !important;
  color: #cf9236 !important;
}
.admin-main .el-button--danger.is-plain {
  color: #e74c3c !important;
}
.admin-main .el-button--danger.is-plain:hover {
  background: rgba(231,76,60,0.14) !important;
  color: #d63031 !important;
}
.admin-main .el-button.is-plain:hover {
  transform: translateY(-1px);
  box-shadow: 0 4px 12px rgba(0,0,0,0.06) !important;
}

/* 分页统一样式 */
.admin-main .el-pagination {
  font-weight: 500;
  padding: 12px 0 !important;
}
.admin-main .el-pagination button {
  border-radius: 8px !important;
}
.admin-main .el-pager li {
  border-radius: 8px !important;
  font-weight: 600 !important;
}

/* 标签统一样式 */
.admin-main .el-tag {
  border-radius: 8px !important;
  font-weight: 600 !important;
  border: none !important;
}

/* 弹窗统一样式 */
.admin-main .el-dialog {
  border-radius: 18px !important;
}
.admin-main .el-dialog__header {
  padding: 24px 24px 0 !important;
  font-weight: 700 !important;
}
.admin-main .el-dialog__body {
  padding: 20px 24px !important;
}
.admin-main .el-dialog__footer {
  padding: 0 24px 20px !important;
}

/* 日期选择器统一样式 */
.admin-main .el-date-editor .el-input__wrapper {
  border-radius: 12px !important;
}
.admin-main .el-picker-panel {
  border-radius: 14px !important;
}
</style>
