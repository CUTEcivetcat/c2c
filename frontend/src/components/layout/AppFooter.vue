<template>
  <footer class="app-footer">
    <div class="footer-inner">
      <div class="footer-brand">
        <span class="footer-logo">🔄 青禾集市</span>
        <span class="footer-desc">青禾集市</span>
      </div>
      <div class="footer-links">
        <span>Vue 3</span><span class="dot">·</span>
        <span>Spring Boot</span><span class="dot">·</span>
        <span>MySQL</span><span class="dot">·</span>
        <span>Redis</span>
      </div>
      <div class="footer-nav">
        <router-link to="/announcement" class="footer-nav-link">📢 平台公告</router-link>
      </div>
      <p class="footer-copy">© 2026 C2C Platform. All rights reserved.</p>
    </div>
  </footer>
</template>

<style scoped>
.app-footer {
  border-top: 1px solid var(--c2c-line-soft);
  background: transparent;
  padding: 28px 20px;
  margin-top: auto;
}
/* 手机端底部有固定导航栏，页脚留出高度避免被遮挡 */
@media (max-width: 768px) { .app-footer { padding-bottom: 76px; } }
.footer-inner {
  max-width: 1600px; margin: 0 auto;
  display: flex; flex-direction: column; align-items: center; gap: 8px;
}
.footer-brand { display: flex; align-items: center; gap: 10px; }
.footer-logo { font-size: 16px; font-weight: 700; color: var(--c2c-text); }
.footer-desc { font-size: 12px; color: var(--c2c-primary); background: var(--c2c-primary-soft); padding: 2px 10px; border-radius: 8px; }
.footer-links { font-size: 12px; color: var(--c2c-text-muted); display: flex; gap: 6px; align-items: center; }
.footer-links .dot { font-size: 16px; }
.footer-nav { display: flex; gap: 16px; }
.footer-nav-link { font-size: 12px; color: var(--c2c-text-muted); text-decoration: none; transition: color 0.2s; }
.footer-nav-link:hover { color: var(--c2c-primary); }
.footer-copy { font-size: 11px; color: var(--c2c-text-muted); }
</style>
