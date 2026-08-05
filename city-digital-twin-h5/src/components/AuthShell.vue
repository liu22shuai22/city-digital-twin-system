<template>
  <div class="auth-page">
    <section class="auth-hero">
      <div class="hero-bg" aria-hidden="true">
        <div class="hero-grid"></div>
        <div class="hero-orb hero-orb--a"></div>
        <div class="hero-orb hero-orb--b"></div>
      </div>

      <div class="hero-inner">
        <div class="brand-mark" aria-hidden="true">
          <svg viewBox="0 0 48 48" fill="none">
            <rect width="48" height="48" rx="14" fill="rgba(255,255,255,0.2)"/>
            <path
              d="M24 10c-5 0-9 3.9-9 8.7 0 4.6 9 16.3 9 16.3s9-11.7 9-16.3C33 13.9 29 10 24 10z"
              fill="#fff"
            />
            <circle cx="24" cy="18.5" r="3.6" fill="#0a5fd4"/>
            <path
              d="M15 34.5h18M18.5 37.5h11"
              stroke="rgba(255,255,255,0.55)"
              stroke-width="1.6"
              stroke-linecap="round"
            />
          </svg>
        </div>

        <p class="brand-name">城市数字孪生</p>
        <p class="brand-sub">市民参与 · 公众端</p>

        <h1 class="page-title">{{ title }}</h1>
        <p v-if="subtitle" class="page-desc">{{ subtitle }}</p>
      </div>
    </section>

    <section class="auth-sheet">
      <div class="sheet-panel">
        <div v-if="notice" class="sheet-notice" role="status">
          <van-icon name="info-o" class="notice-icon" />
          <span>{{ notice }}</span>
        </div>

        <div class="sheet-body">
          <slot />
        </div>

        <footer v-if="$slots.footer" class="sheet-footer">
          <slot name="footer" />
        </footer>
      </div>

      <p class="page-trust">你的信息仅用于市民服务，我们不会用于其他用途</p>
    </section>
  </div>
</template>

<script setup lang="ts">
defineProps<{
  title: string
  subtitle: string
  /** 情境提示：例如从受保护页跳转过来时说明原因，降低「为什么要登录」的困惑 */
  notice?: string
}>()
</script>

<style scoped>
.auth-page {
  min-height: 100vh;
  min-height: 100dvh;
  display: flex;
  flex-direction: column;
  background: #eef3f9;
  overflow-x: hidden;
}

.auth-hero {
  position: relative;
  flex-shrink: 0;
  padding: calc(env(safe-area-inset-top, 0px) + 32px) 28px 56px;
  overflow: hidden;
}

.hero-bg {
  position: absolute;
  inset: 0;
  background: linear-gradient(160deg, #4dabf7 0%, #1989fa 48%, #0a5fd4 100%);
}

.hero-grid {
  position: absolute;
  inset: 0;
  opacity: 0.08;
  background-image:
    linear-gradient(rgba(255, 255, 255, 0.95) 1px, transparent 1px),
    linear-gradient(90deg, rgba(255, 255, 255, 0.95) 1px, transparent 1px);
  background-size: 32px 32px;
  mask-image: radial-gradient(ellipse 85% 75% at 50% 28%, black, transparent);
}

.hero-orb {
  position: absolute;
  border-radius: 50%;
  pointer-events: none;
}

.hero-orb--a {
  width: 220px;
  height: 220px;
  top: -72px;
  right: -64px;
  background: radial-gradient(circle, rgba(255, 255, 255, 0.26), transparent 70%);
  animation: orbFloat 9s ease-in-out infinite;
}

.hero-orb--b {
  width: 140px;
  height: 140px;
  bottom: 8px;
  left: -52px;
  background: radial-gradient(circle, rgba(255, 255, 255, 0.14), transparent 70%);
  animation: orbFloat 11s ease-in-out infinite reverse;
}

@keyframes orbFloat {
  0%, 100% { transform: translateY(0); }
  50% { transform: translateY(10px); }
}

.hero-inner {
  position: relative;
  z-index: 1;
  text-align: center;
  color: #fff;
  animation: heroIn 0.5s cubic-bezier(0.22, 1, 0.36, 1) both;
}

@keyframes heroIn {
  from {
    opacity: 0;
    transform: translateY(12px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

.brand-mark {
  display: inline-flex;
  margin-bottom: 12px;
  filter: drop-shadow(0 8px 20px rgba(0, 40, 120, 0.22));
}

.brand-mark svg {
  width: 56px;
  height: 56px;
}

.brand-name {
  margin: 0;
  font-size: 24px;
  font-weight: 700;
  letter-spacing: 1px;
  line-height: 1.25;
}

.brand-sub {
  margin: 6px 0 0;
  font-size: 12px;
  letter-spacing: 2px;
  color: rgba(255, 255, 255, 0.8);
}

.page-title {
  margin: 20px 0 0;
  font-size: 20px;
  font-weight: 600;
  line-height: 1.35;
}

.page-desc {
  margin: 8px auto 0;
  max-width: 280px;
  font-size: 13px;
  line-height: 1.65;
  color: rgba(255, 255, 255, 0.86);
}

.auth-sheet {
  position: relative;
  z-index: 2;
  flex: 1;
  margin-top: -40px;
  padding: 0 16px calc(16px + env(safe-area-inset-bottom, 0px));
  animation: sheetIn 0.45s cubic-bezier(0.22, 1, 0.36, 1) 0.1s both;
}

@keyframes sheetIn {
  from {
    opacity: 0;
    transform: translateY(16px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

.sheet-panel {
  max-width: 400px;
  margin: 0 auto;
  background: #fff;
  border-radius: 20px;
  box-shadow: 0 12px 36px rgba(15, 50, 110, 0.1);
  padding: 24px 20px 6px;
  display: flex;
  flex-direction: column;
}

.sheet-notice {
  display: flex;
  align-items: flex-start;
  gap: 8px;
  margin: 0 0 18px;
  padding: 12px 14px;
  border-radius: 12px;
  background: #f0f7ff;
  color: #3d6f99;
  font-size: 13px;
  line-height: 1.5;
}

.notice-icon {
  flex-shrink: 0;
  margin-top: 1px;
  font-size: 16px;
  color: #1989fa;
}

.sheet-body {
  flex: 1;
}

.sheet-footer {
  padding: 20px 4px 18px;
  text-align: center;
  font-size: 14px;
  color: #8a93a3;
}

.sheet-footer :deep(.auth-link) {
  color: #1989fa;
  font-weight: 600;
  text-decoration: none;
  margin-left: 2px;
}

.page-trust {
  max-width: 400px;
  margin: 16px auto 0;
  padding: 0 12px;
  text-align: center;
  font-size: 12px;
  line-height: 1.5;
  color: #9aa3b2;
}

@media (prefers-reduced-motion: reduce) {
  .hero-orb--a,
  .hero-orb--b,
  .hero-inner,
  .auth-sheet {
    animation: none !important;
  }
}
</style>

<style>
.auth-sheet .auth-form {
  display: flex;
  flex-direction: column;
}

.auth-sheet .auth-field-block {
  margin-bottom: 14px;
}

.auth-sheet .auth-field-label {
  display: block;
  margin: 0 0 8px 2px;
  font-size: 13px;
  font-weight: 500;
  color: #5c6573;
}

.auth-sheet .auth-field-hint {
  margin: 6px 2px 0;
  font-size: 12px;
  line-height: 1.4;
  color: #9aa3b2;
}

.auth-sheet .auth-field-hint.is-ok {
  color: #07c160;
}

.auth-sheet .auth-field-hint.is-warn {
  color: #ed6a0c;
}

.auth-sheet .auth-field-group {
  display: flex;
  flex-direction: column;
  gap: 0;
  background: transparent;
  border: none;
  box-shadow: none;
}

.auth-sheet .auth-field.van-cell {
  padding: 0 14px;
  min-height: 52px;
  height: 52px;
  background: #f5f8fc !important;
  border: 1.5px solid #e6edf5 !important;
  border-radius: 14px !important;
  box-shadow: none !important;
  align-items: center;
  overflow: hidden;
  transition: background 0.2s ease, border-color 0.2s ease, box-shadow 0.2s ease;
}

.auth-sheet .auth-field.van-cell::after {
  display: none !important;
}

.auth-sheet .auth-field.van-cell:focus-within {
  background: #fff !important;
  border-color: #1989fa !important;
  box-shadow: 0 0 0 3px rgba(25, 137, 250, 0.12);
}

.auth-sheet .auth-field .van-field__body {
  align-items: center;
  background: transparent !important;
}

.auth-sheet .auth-field .van-field__label {
  display: none;
}

.auth-sheet .auth-field .van-field__value,
.auth-sheet .auth-field .van-cell__value {
  background: transparent !important;
}

.auth-sheet .auth-field .van-field__control {
  font-size: 16px;
  color: #1f2329 !important;
  background: transparent !important;
  -webkit-text-fill-color: #1f2329;
  caret-color: #1989fa;
}

.auth-sheet .auth-field .van-field__control::placeholder {
  color: #b4bcc8 !important;
  -webkit-text-fill-color: #b4bcc8;
  font-size: 15px;
}

.auth-sheet .auth-field input.van-field__control:-webkit-autofill,
.auth-sheet .auth-field input.van-field__control:-webkit-autofill:hover,
.auth-sheet .auth-field input.van-field__control:-webkit-autofill:focus,
.auth-sheet .auth-field input.van-field__control:-webkit-autofill:active {
  -webkit-text-fill-color: #1f2329 !important;
  caret-color: #1989fa;
  transition: background-color 99999s ease-in-out 0s;
  box-shadow: 0 0 0 1000px #f5f8fc inset !important;
}

.auth-sheet .auth-field.van-cell:focus-within input.van-field__control:-webkit-autofill,
.auth-sheet .auth-field.van-cell:focus-within input.van-field__control:-webkit-autofill:hover,
.auth-sheet .auth-field.van-cell:focus-within input.van-field__control:-webkit-autofill:focus {
  box-shadow: 0 0 0 1000px #fff inset !important;
}

.auth-sheet .field-icon {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 28px;
  height: 28px;
  margin-right: 10px;
  flex-shrink: 0;
  border-radius: 8px;
  background: rgba(25, 137, 250, 0.08);
  transition: background 0.2s ease;
}

.auth-sheet .field-icon .van-icon {
  font-size: 16px;
  color: #7a8699;
  transition: color 0.2s ease;
}

.auth-sheet .auth-field.van-cell:focus-within .field-icon {
  background: rgba(25, 137, 250, 0.14);
}

.auth-sheet .auth-field.van-cell:focus-within .field-icon .van-icon {
  color: #1989fa;
}

.auth-sheet .field-action {
  font-size: 18px;
  color: #c0c4cc;
  padding: 6px;
  margin: -6px -4px -6px 0;
  cursor: pointer;
  transition: color 0.15s ease;
}

.auth-sheet .field-action:active {
  color: #969799;
}

.auth-sheet .auth-field .van-field__clear {
  color: #c8c9cc;
}

.auth-sheet .auth-submit-btn {
  margin-top: 8px;
  height: 50px;
  font-size: 16px;
  font-weight: 600;
  letter-spacing: 1px;
  border: none;
  border-radius: 14px;
  background: linear-gradient(135deg, #69b9ff 0%, #1989fa 55%, #0d7de8 100%);
  box-shadow: 0 8px 20px rgba(25, 137, 250, 0.28);
  transition: transform 0.15s ease, box-shadow 0.15s ease, opacity 0.2s ease, filter 0.2s ease;
}

.auth-sheet .auth-submit-btn.is-ready {
  box-shadow: 0 10px 24px rgba(25, 137, 250, 0.38);
}

.auth-sheet .auth-submit-btn.is-dim {
  opacity: 0.72;
  filter: saturate(0.85);
  box-shadow: 0 4px 12px rgba(25, 137, 250, 0.18);
}

.auth-sheet .auth-submit-btn:active:not(.van-button--loading) {
  transform: scale(0.98);
  box-shadow: 0 4px 12px rgba(25, 137, 250, 0.25);
}

.auth-sheet .auth-section-label {
  font-size: 13px;
  font-weight: 500;
  color: #5c6573;
  margin: 8px 0 10px 2px;
}

.auth-sheet .auth-form-tip {
  margin-top: 14px;
  font-size: 12px;
  color: #9aa3b2;
  text-align: center;
  line-height: 1.55;
}
</style>
