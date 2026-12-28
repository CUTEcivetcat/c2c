import { createApp } from 'vue'
import { createPinia } from 'pinia'
import ElementPlus from 'element-plus'
import 'element-plus/dist/index.css'
import 'element-plus/theme-chalk/dark/css-vars.css'
import zhCn from 'element-plus/dist/locale/zh-cn.mjs'
import * as Icons from '@element-plus/icons-vue'
import './styles/global.scss'
import App from './App.vue'
import router from './router'
import ProductCover from './components/ProductCover.vue'
import { installScrollIsolation } from './utils/scrollIsolation'

// 浮层滚轮滚动隔离：弹窗/抽屉/气泡浮层滚动到边界时不穿透滚动下层页面
installScrollIsolation()

const app = createApp(App)
for (const [key, comp] of Object.entries(Icons)) app.component(key, comp)
app.component('ProductCover', ProductCover)
app.use(createPinia()).use(router).use(ElementPlus, { locale: zhCn }).mount('#app')
