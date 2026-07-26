<template>
  <div class="auth-page">
    <section class="auth-hero">
      <div class="hero-bg">
        <div class="hero-grid"></div>
        <div class="hero-glow"></div>
      </div>

      <div class="hero-inner">
        <div class="logo">
          <svg viewBox="0 0 40 40" fill="none" aria-hidden="true">
            <rect width="40" height="40" rx="12" fill="rgba(255,255,255,0.22)"/>
            <path
              d="M20 8c-4.4 0-8 3.4-8 7.6 0 4 8 14.4 8 14.4s8-10.4 8-14.4C28 11.4 24.4 8 20 8z"
              fill="#fff"
            />
            <circle cx="20" cy="15.6" r="3.2" fill="#1989fa"/>
          </svg>
        </div>
        <p class="app-badge">城市数字孪生 · 公众端</p>
        <h1 class="page-title">{{ title }}</h1>
        <p class="page-desc">{{ subtitle }}</p>
        <div v-if="showTags" class="tag-row">
          <span v-for="tag in tags" :key="tag" class="tag">{{ tag }}</span>
        </div>
      </div>

      <svg class="hero-wave" viewBox="0 0 375 32" preserveAspectRatio="none" aria-hidden="true">
        <path
          d="M0,16 Q94,32 187,16 T375,16 L375,32 L0,32 Z"
          fill="#fff"
        />
      </svg>
    </section>

    <section class="auth-sheet">
      <div class="sheet-inner">
        <div class="sheet-body">
          <slot />
        </div>
        <footer v-if="$slots.footer" class="sheet-footer">
          <slot name="footer" />
        </footer>
      </div>
    </section>
  </div>
</template>

<script setup lang="ts">
withDefaults(
  defineProps<{
    title: string
    subtitle: string
    showTags?: boolean
    tags?: string[]
  }>(),
  {
    showTags: false,
    tags: () => ['探索周边', '提交反馈', '方案投票'],
  }
)
</script>

<style scoped>
.auth-page {
  min-height: 100vh;
  min-height: 100dvh;
  display: flex;
  flex-direction: column;
  background: #fff;
  overflow-x: hidden;
}

.auth-hero {
  position: relative;
  flex-shrink: 0;
  padding: calc(env(safe-area-inset-top, 0px) + 36px) 24px 40px;
  overflow: hidden;
}

.hero-bg {
  position: absolute;
  inset: 0;
  background: linear-gradient(160deg, #4dabf7 0%, #1989fa 38%, #096dd9 100%);
}

.hero-grid {
  position: absolute;
  inset: 0;
  opacity: 0.12;
  background-image:
    linear-gradient(rgba(255, 255, 255, 0.8) 1px, transparent 1px),
    linear-gradient(90deg, rgba(255, 255, 255, 0.8) 1px, transparent 1px);
  background-size: 24px 24px;
  mask-image: linear-gradient(180deg, black 30%, transparent 100%);
}

.hero-glow {
  position: absolute;
  width: 200px;
  height: 200px;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.15);
  top: -40px;
  right: -50px;
  filter: blur(2px);
}

.hero-inner {
  position: relative;
  z-index: 1;
  text-align: center;
  color: #fff;
  padding-bottom: 8px;
}

.logo {
  display: inline-flex;
  margin-bottom: 14px;
  filter: drop-shadow(0 6px 16px rgba(0, 0, 0, 0.15));
}

.logo svg {
  width: 52px;
  height: 52px;
}

.app-badge {
  display: inline-block;
  font-size: 12px;
  padding: 4px 14px;
  margin-bottom: 16px;
  background: rgba(255, 255, 255, 0.2);
  border-radius: 20px;
  letter-spacing: 0.5px;
}

.page-title {
  margin: 0 0 8px;
  font-size: 28px;
  font-weight: 700;
  line-height: 1.25;
  text-shadow: 0 2px 8px rgba(0, 0, 0, 0.08);
}

.page-desc {
  margin: 0 auto;
  max-width: 260px;
  font-size: 14px;
  line-height: 1.55;
  opacity: 0.92;
}

.tag-row {
  display: flex;
  flex-wrap: wrap;
  justify-content: center;
  gap: 8px;
  margin-top: 18px;
}

.tag {
  padding: 5px 14px;
  font-size: 12px;
  background: rgba(255, 255, 255, 0.22);
  border-radius: 16px;
  backdrop-filter: blur(4px);
}

.hero-wave {
  position: absolute;
  bottom: -1px;
  left: 0;
  width: 100%;
  height: 28px;
  z-index: 2;
}

.auth-sheet {
  flex: 1;
  background: #fff;
  animation: fadeUp 0.4s ease-out 0.1s both;
}

@keyframes fadeUp {
  from {
    opacity: 0;
    transform: translateY(12px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

.sheet-inner {
  max-width: 400px;
  margin: 0 auto;
  width: 100%;
  min-height: 100%;
  display: flex;
  flex-direction: column;
}

.sheet-body {
  flex: 1;
  padding: 4px 24px 12px;
}

.sheet-footer {
  padding: 20px 28px calc(28px + env(safe-area-inset-bottom, 0px));
  text-align: center;
  font-size: 14px;
  color: #969799;
}

.sheet-footer :deep(.auth-link) {
  color: #1989fa;
  font-weight: 600;
  text-decoration: none;
}
</style>

<style>
/* ── 表单整体 ── */
.auth-sheet .auth-form {
  display: flex;
  flex-direction: column;
}

/* 分组输入框（iOS 风格连体） */
.auth-sheet .auth-field-group {
  border-radius: 14px;
  overflow: hidden;
  background: #fff;
  border: 1px solid #ebedf0;
  transition: border-color 0.2s ease, box-shadow 0.2s ease;
}

.auth-sheet .auth-field-group:focus-within {
  border-color: #1989fa;
  box-shadow: 0 0 0 3px rgba(25, 137, 250, 0.1);
}

.auth-sheet .auth-field-group .auth-field + .auth-field {
  border-top: 1px solid #f0f1f3;
}

/* 单个输入框 */
.auth-sheet .auth-field.van-cell {
  padding: 0 16px;
  height: 52px;
  background: #fff;
  border: none !important;
  box-shadow: none !important;
  align-items: center;
}

.auth-sheet .auth-field.van-cell::after {
  display: none !important;
}

.auth-sheet .auth-field .van-field__body {
  align-items: center;
}

.auth-sheet .auth-field .van-field__label {
  display: none;
}

.auth-sheet .auth-field .van-field__control {
  font-size: 15px;
  color: #323233 !important;
}

.auth-sheet .auth-field .van-field__control::placeholder {
  color: #c8c9cc !important;
}

/* 左侧图标 */
.auth-sheet .field-icon {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 20px;
  margin-right: 10px;
  flex-shrink: 0;
}

.auth-sheet .field-icon .van-icon {
  font-size: 18px;
  color: #969799;
  transition: color 0.2s ease;
}

.auth-sheet .auth-field-group:focus-within .field-icon .van-icon {
  color: #1989fa;
}

/* 右侧操作（显示密码） */
.auth-sheet .field-action {
  font-size: 18px;
  color: #c8c9cc;
  padding: 4px;
  cursor: pointer;
  transition: color 0.15s ease;
}

.auth-sheet .field-action:active {
  color: #969799;
}

/* 清除按钮 */
.auth-sheet .auth-field .van-field__clear {
  color: #c8c9cc;
}

/* 提交按钮 */
.auth-sheet .auth-submit-btn {
  margin-top: 28px;
  height: 50px;
  font-size: 16px;
  font-weight: 600;
  border: none;
  border-radius: 14px;
  background: linear-gradient(135deg, #4dabf7 0%, #1989fa 100%);
  box-shadow: 0 4px 14px rgba(25, 137, 250, 0.35);
}

.auth-sheet .auth-submit-btn:active:not(.van-button--loading) {
  background: linear-gradient(135deg, #3d9be6 0%, #1677e6 100%);
  box-shadow: 0 2px 8px rgba(25, 137, 250, 0.25);
}

/* 分区标题 */
.auth-sheet .auth-section-label {
  font-size: 13px;
  font-weight: 500;
  color: #969799;
  margin: 24px 0 10px 4px;
}

/* 底部提示 */
.auth-sheet .auth-form-tip {
  margin-top: 16px;
  font-size: 12px;
  color: #c8c9cc;
  text-align: center;
  line-height: 1.6;
}
</style>
