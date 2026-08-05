<template>
  <div class="login-page">
    <aside class="brand-side" aria-label="产品介绍">
      <div class="brand-side__bg" aria-hidden="true">
        <div class="brand-side__mesh"></div>
        <div class="brand-side__grid"></div>
        <div class="brand-side__scan"></div>
        <svg class="brand-side__viz" viewBox="0 0 720 800" fill="none" xmlns="http://www.w3.org/2000/svg">
          <defs>
            <linearGradient id="roadGrad" x1="0" y1="0" x2="1" y2="1">
              <stop offset="0%" stop-color="rgba(125,211,230,0.05)" />
              <stop offset="50%" stop-color="rgba(125,211,230,0.28)" />
              <stop offset="100%" stop-color="rgba(125,211,230,0.06)" />
            </linearGradient>
          </defs>
          <g stroke="url(#roadGrad)" stroke-width="1.2">
            <path d="M60 680 L160 500 L260 560 L360 340 L480 420 L580 240 L680 300" />
            <path d="M90 220 L210 300 L310 180 L430 280 L540 160 L660 220" />
            <path d="M140 740 L220 600 L340 650 L420 470 L540 540 L640 400" />
            <path d="M80 380 L190 440 L290 340 L410 480 L520 380" />
            <path d="M240 120 L300 260 L400 200 L500 320" />
          </g>
          <g fill="#0AA7C2">
            <circle class="node" cx="160" cy="500" r="3.5" opacity="0.7" />
            <circle class="node" cx="260" cy="560" r="2.8" opacity="0.55" />
            <circle class="node node--core" cx="360" cy="340" r="5" />
            <circle class="node" cx="480" cy="420" r="3.2" opacity="0.65" />
            <circle class="node" cx="580" cy="240" r="3.8" opacity="0.7" />
            <circle class="node" cx="210" cy="300" r="2.8" opacity="0.5" />
            <circle class="node" cx="310" cy="180" r="4" opacity="0.75" />
            <circle class="node" cx="430" cy="280" r="3" opacity="0.55" />
            <circle class="node" cx="420" cy="470" r="3.2" opacity="0.6" />
            <circle class="node" cx="220" cy="600" r="2.6" opacity="0.45" />
          </g>
          <g class="viz-rings" fill="none" stroke="#0AA7C2" stroke-width="1">
            <circle cx="360" cy="340" r="18" opacity="0.35" />
            <circle cx="360" cy="340" r="36" opacity="0.18" />
            <circle cx="360" cy="340" r="56" opacity="0.08" />
          </g>
        </svg>
      </div>

      <div class="brand-side__content">
        <header class="brand-top">
          <div class="logo">
            <svg class="logo-mark" viewBox="0 0 40 40" fill="none" xmlns="http://www.w3.org/2000/svg" aria-hidden="true">
              <rect width="40" height="40" rx="10" fill="#0AA7C2" />
              <circle cx="14" cy="26" r="2.2" fill="#042029" />
              <circle cx="26" cy="14" r="2.2" fill="#042029" />
              <circle cx="28" cy="27" r="1.6" fill="#042029" />
              <path d="M14 26 L20 18 L26 14 M20 18 L28 27" stroke="#042029" stroke-width="1.6" stroke-linecap="round" />
            </svg>
            <div class="logo-text">
              <span class="logo-name">城市数字孪生</span>
              <span class="logo-en">City Digital Twin</span>
            </div>
          </div>
          <span class="env-badge">ADMIN CONSOLE</span>
        </header>

        <div class="brand-hero">
          <p class="brand-eyebrow">{{ greeting }}，欢迎回来</p>
          <h1>感知城市运行<br /><em>驱动精准治理</em></h1>
          <p class="brand-lead">
            统一接入街景分析、活力评估、公平性研判与市民反馈，
            构建可度量、可推演、可闭环的城市运营决策体系。
          </p>
        </div>

        <div class="stat-row">
          <div v-for="item in stats" :key="item.label" class="stat-item">
            <strong>{{ item.value }}</strong>
            <span>{{ item.label }}</span>
          </div>
        </div>

        <footer class="brand-foot">
          <span>TLS 加密传输</span>
          <span class="sep"></span>
          <span>操作全量审计</span>
          <span class="sep"></span>
          <span>管理员权限隔离</span>
        </footer>
      </div>
    </aside>

    <section class="form-side">
      <div class="form-panel" :class="{ 'is-shake': shaking }">
        <header class="form-header">
          <p class="form-kicker">Management Portal</p>
          <h2>登录控制台</h2>
          <p>请输入管理员凭证以继续</p>
        </header>

        <el-form
          ref="formRef"
          :model="form"
          :rules="rules"
          class="login-form"
          label-position="top"
          require-asterisk-position="right"
          @submit.prevent="handleLogin"
        >
          <el-form-item label="账号" prop="username">
            <el-input
              ref="usernameRef"
              v-model="form.username"
              placeholder="管理员账号"
              autocomplete="username"
              clearable
              @keyup.enter="focusPassword"
            >
              <template #prefix>
                <el-icon><User /></el-icon>
              </template>
            </el-input>
          </el-form-item>

          <el-form-item label="密码" prop="password">
            <el-input
              ref="passwordRef"
              v-model="form.password"
              :type="passwordVisible ? 'text' : 'password'"
              placeholder="登录密码"
              autocomplete="current-password"
              @keyup="checkCapsLock"
              @keyup.enter="handleLogin"
            >
              <template #prefix>
                <el-icon><Lock /></el-icon>
              </template>
              <template #suffix>
                <button
                  type="button"
                  class="eye-btn"
                  tabindex="-1"
                  :aria-label="passwordVisible ? '隐藏密码' : '显示密码'"
                  @click="passwordVisible = !passwordVisible"
                >
                  <el-icon>
                    <component :is="passwordVisible ? View : Hide" />
                  </el-icon>
                </button>
              </template>
            </el-input>
            <p v-if="capsOn" class="caps-hint">已开启 Caps Lock</p>
          </el-form-item>

          <div class="form-meta">
            <label class="remember">
              <input v-model="rememberAccount" type="checkbox" />
              <span>记住账号</span>
            </label>
            <button
              v-if="isDev"
              type="button"
              class="demo-link"
              @click="fillTestAccount"
            >
              演示账号
            </button>
          </div>

          <el-button
            type="primary"
            class="submit-btn"
            :loading="loading"
            native-type="submit"
            @click="handleLogin"
          >
            {{ loading ? '正在验证身份…' : '进入系统' }}
          </el-button>
        </el-form>

        <transition name="err-fade">
          <p v-if="formError" class="form-error" role="alert">
            <span class="form-error__mark" aria-hidden="true">!</span>
            {{ formError }}
          </p>
        </transition>

        <div class="form-footnote">
          <p>本系统仅对授权管理员开放。账号开通与权限变更请联系平台管理员。</p>
          <p class="copyright">© {{ currentYear }} 城市数字孪生平台</p>
        </div>
      </div>
    </section>
  </div>
</template>

<script setup lang="ts">
import { computed, nextTick, onMounted, reactive, ref } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { User, Lock, View, Hide } from '@element-plus/icons-vue'
import type { FormInstance, FormRules, InputInstance } from 'element-plus'
import { ElMessage } from 'element-plus'
import { adminLogin } from '@/api/auth'
import { setAuthInfo } from '@/utils/token'
import dayjs from 'dayjs'

const REMEMBER_KEY = 'admin_login_username'

const router = useRouter()
const route = useRoute()
const formRef = ref<FormInstance>()
const usernameRef = ref<InputInstance>()
const passwordRef = ref<InputInstance>()
const loading = ref(false)
const passwordVisible = ref(false)
const rememberAccount = ref(true)
const formError = ref('')
const capsOn = ref(false)
const shaking = ref(false)
const currentYear = dayjs().year()
const isDev = import.meta.env.DEV

const form = reactive({
  username: '',
  password: '',
})

const rules: FormRules = {
  username: [{ required: true, message: '请输入账号', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }],
}

const stats = [
  { value: '三维', label: '空间感知' },
  { value: '实时', label: '态势研判' },
  { value: '闭环', label: '工单治理' },
]

const greeting = computed(() => {
  const hour = dayjs().hour()
  if (hour < 6) return '夜深了'
  if (hour < 11) return '早上好'
  if (hour < 14) return '中午好'
  if (hour < 18) return '下午好'
  return '晚上好'
})

onMounted(async () => {
  const saved = localStorage.getItem(REMEMBER_KEY)
  if (saved) {
    form.username = saved
    rememberAccount.value = true
  }
  await nextTick()
  if (saved) {
    passwordRef.value?.focus()
  } else {
    usernameRef.value?.focus()
  }
})

const focusPassword = () => {
  passwordRef.value?.focus()
}

const checkCapsLock = (e: KeyboardEvent | Event) => {
  if (e instanceof KeyboardEvent && typeof e.getModifierState === 'function') {
    capsOn.value = e.getModifierState('CapsLock')
  }
}

const triggerShake = async () => {
  shaking.value = false
  await nextTick()
  shaking.value = true
  window.setTimeout(() => {
    shaking.value = false
  }, 450)
}

const fillTestAccount = () => {
  form.username = 'admin'
  form.password = 'admin123'
  formError.value = ''
  ElMessage.success('已填充演示账号')
}

const extractErrorMessage = (err: unknown) => {
  const ax = err as {
    response?: { data?: { message?: string; msg?: string } }
    message?: string
  }
  return (
    ax.response?.data?.message ||
    ax.response?.data?.msg ||
    (ax.message && !ax.message.startsWith('Request failed') ? ax.message : '') ||
    '账号或密码错误，请重试'
  )
}

const handleLogin = async () => {
  if (!formRef.value) return
  formError.value = ''
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) {
    triggerShake()
    return
  }

  loading.value = true
  try {
    const res = await adminLogin({
      username: form.username.trim(),
      password: form.password,
    })

    if (rememberAccount.value) {
      localStorage.setItem(REMEMBER_KEY, form.username.trim())
    } else {
      localStorage.removeItem(REMEMBER_KEY)
    }

    setAuthInfo(res.token, res.id, res.nickname, res.role)
    ElMessage.success('登录成功，正在进入系统')

    const target = (route.query.redirect as string) || '/dashboard'
    router.replace(target)
  } catch (err: unknown) {
    formError.value = extractErrorMessage(err)
    triggerShake()
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.login-page {
  --ink: #0d1f2a;
  --ink-soft: #456273;
  --muted: #7d94a3;
  --line: #dce6ec;
  --accent: #0a8fa6;
  --accent-hover: #077a8e;
  --accent-soft: rgba(10, 143, 166, 0.1);
  --danger: #b42318;
  --brand-deep: #04141c;
  --brand-mid: #0a2733;
  --panel: #ffffff;

  width: 100vw;
  height: 100vh;
  display: grid;
  grid-template-columns: minmax(0, 1.2fr) minmax(420px, 0.8fr);
  font-family: 'Noto Sans SC', 'PingFang SC', 'Microsoft YaHei', sans-serif;
  color: var(--ink);
  background: var(--panel);
  overflow: hidden;
}

/* Brand */
.brand-side {
  position: relative;
  color: #e8f4f7;
  background: linear-gradient(152deg, var(--brand-deep) 0%, var(--brand-mid) 52%, #0d4554 100%);
  overflow: hidden;
}

.brand-side__bg {
  position: absolute;
  inset: 0;
  pointer-events: none;
}

.brand-side__mesh {
  position: absolute;
  inset: 0;
  background:
    radial-gradient(ellipse 60% 50% at 78% 18%, rgba(10, 167, 194, 0.28), transparent 62%),
    radial-gradient(ellipse 50% 45% at 12% 88%, rgba(6, 80, 98, 0.45), transparent 58%);
}

.brand-side__grid {
  position: absolute;
  inset: 0;
  opacity: 0.4;
  background-image:
    linear-gradient(rgba(125, 211, 230, 0.07) 1px, transparent 1px),
    linear-gradient(90deg, rgba(125, 211, 230, 0.07) 1px, transparent 1px);
  background-size: 44px 44px;
  mask-image: radial-gradient(ellipse 80% 70% at 70% 55%, #000 15%, transparent 72%);
  animation: grid-drift 48s linear infinite;
}

.brand-side__scan {
  position: absolute;
  left: 0;
  right: 0;
  height: 28%;
  background: linear-gradient(
    180deg,
    transparent 0%,
    rgba(10, 167, 194, 0.05) 45%,
    transparent 100%
  );
  animation: scan-sweep 7.5s ease-in-out infinite;
}

.brand-side__viz {
  position: absolute;
  right: -6%;
  bottom: -4%;
  width: min(78%, 620px);
  height: auto;
}

.node--core {
  filter: drop-shadow(0 0 6px rgba(10, 167, 194, 0.7));
}

.viz-rings {
  transform-origin: 360px 340px;
  animation: ring-breathe 4.2s ease-in-out infinite;
}

.brand-side__content {
  position: relative;
  z-index: 1;
  height: 100%;
  padding: clamp(32px, 4.5vh, 52px) clamp(32px, 4vw, 60px);
  display: flex;
  flex-direction: column;
}

.brand-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
}

.logo {
  display: flex;
  align-items: center;
  gap: 12px;
  min-width: 0;
}

.logo-mark {
  width: 40px;
  height: 40px;
  flex-shrink: 0;
}

.logo-text {
  display: flex;
  flex-direction: column;
  gap: 2px;
  min-width: 0;
}

.logo-name {
  font-family: Outfit, 'Noto Sans SC', sans-serif;
  font-size: 16px;
  font-weight: 600;
  color: #fff;
  letter-spacing: 0.03em;
}

.logo-en {
  font-family: Outfit, sans-serif;
  font-size: 11px;
  font-weight: 500;
  letter-spacing: 0.08em;
  text-transform: uppercase;
  color: rgba(232, 244, 247, 0.45);
}

.env-badge {
  flex-shrink: 0;
  padding: 6px 10px;
  border: 1px solid rgba(125, 211, 230, 0.28);
  border-radius: 4px;
  font-family: Outfit, sans-serif;
  font-size: 10px;
  font-weight: 600;
  letter-spacing: 0.12em;
  color: #7dd3e6;
  background: rgba(10, 167, 194, 0.08);
}

.brand-hero {
  margin-top: clamp(40px, 9vh, 88px);
  max-width: 540px;
  animation: rise-in 0.8s cubic-bezier(0.22, 1, 0.36, 1) both;
}

.brand-eyebrow {
  margin: 0 0 14px;
  font-size: 13px;
  color: rgba(125, 211, 230, 0.9);
  letter-spacing: 0.04em;
}

.brand-hero h1 {
  margin: 0;
  font-family: Outfit, 'Noto Sans SC', sans-serif;
  font-size: clamp(30px, 3.4vw, 44px);
  font-weight: 700;
  line-height: 1.22;
  letter-spacing: 0.01em;
  color: #fff;
}

.brand-hero h1 em {
  font-style: normal;
  color: #7dd3e6;
}

.brand-lead {
  margin: 20px 0 0;
  max-width: 460px;
  font-size: 14px;
  line-height: 1.8;
  color: rgba(232, 244, 247, 0.62);
}

.stat-row {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 12px;
  margin-top: auto;
  padding-top: 36px;
  animation: rise-in 0.9s cubic-bezier(0.22, 1, 0.36, 1) 0.1s both;
}

.stat-item {
  padding: 16px 14px;
  border: 1px solid rgba(255, 255, 255, 0.08);
  border-radius: 10px;
  background: rgba(255, 255, 255, 0.03);
  backdrop-filter: blur(6px);
}

.stat-item strong {
  display: block;
  font-family: Outfit, 'Noto Sans SC', sans-serif;
  font-size: 22px;
  font-weight: 600;
  color: #fff;
  letter-spacing: 0.04em;
}

.stat-item span {
  display: block;
  margin-top: 6px;
  font-size: 12px;
  color: rgba(232, 244, 247, 0.48);
}

.brand-foot {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 10px;
  margin-top: 24px;
  font-size: 12px;
  color: rgba(232, 244, 247, 0.38);
}

.brand-foot .sep {
  width: 3px;
  height: 3px;
  border-radius: 50%;
  background: rgba(232, 244, 247, 0.28);
}

/* Form */
.form-side {
  display: flex;
  align-items: center;
  justify-content: center;
  background:
    linear-gradient(180deg, #f4f8fa 0%, #eef3f6 100%);
  padding: 48px 32px;
  border-left: 1px solid #e4ecef;
}

.form-panel {
  width: 100%;
  max-width: 392px;
  padding: 36px 36px 28px;
  background: var(--panel);
  border: 1px solid rgba(220, 230, 236, 0.9);
  border-radius: 16px;
  box-shadow: 0 12px 40px rgba(13, 31, 42, 0.05);
  animation: rise-in 0.75s cubic-bezier(0.22, 1, 0.36, 1) 0.06s both;
}

.form-panel.is-shake {
  animation: shake 0.42s cubic-bezier(0.36, 0.07, 0.19, 0.97);
}

.form-header {
  margin-bottom: 28px;
}

.form-kicker {
  margin: 0 0 10px;
  font-family: Outfit, sans-serif;
  font-size: 11px;
  font-weight: 600;
  letter-spacing: 0.16em;
  text-transform: uppercase;
  color: var(--accent);
}

.form-header h2 {
  margin: 0;
  font-family: Outfit, 'Noto Sans SC', sans-serif;
  font-size: 26px;
  font-weight: 600;
  color: var(--ink);
  letter-spacing: -0.02em;
}

.form-header p {
  margin: 8px 0 0;
  font-size: 13px;
  color: var(--muted);
}

.login-form :deep(.el-form-item) {
  margin-bottom: 18px;
}

.login-form :deep(.el-form-item__label) {
  margin-bottom: 6px !important;
  padding: 0 !important;
  font-size: 13px;
  font-weight: 500;
  color: var(--ink-soft);
  line-height: 1.4;
}

.login-form :deep(.el-form-item__error) {
  padding-top: 4px;
  font-size: 12px;
}

.login-form :deep(.el-input__wrapper) {
  min-height: 46px;
  padding: 0 12px;
  background: #f7fafb !important;
  border: 1px solid transparent;
  border-radius: 10px;
  box-shadow: none !important;
  transition: border-color 0.2s ease, background-color 0.2s ease, box-shadow 0.2s ease;
}

.login-form :deep(.el-input__wrapper:hover) {
  background: #f2f6f8 !important;
}

.login-form :deep(.el-input__wrapper.is-focus) {
  background: #fff !important;
  border-color: var(--accent);
  box-shadow: 0 0 0 3px var(--accent-soft) !important;
}

.login-form :deep(.el-input__inner) {
  color: var(--ink);
  font-size: 14px;
}

.login-form :deep(.el-input__prefix) {
  color: var(--muted);
}

.caps-hint {
  margin: 6px 0 0;
  font-size: 12px;
  color: #b7791f;
}

.eye-btn {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  padding: 0;
  border: none;
  background: transparent;
  color: var(--muted);
  cursor: pointer;
  line-height: 1;
}

.eye-btn:hover {
  color: var(--accent);
}

.form-meta {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin: -2px 0 18px;
  min-height: 22px;
}

.remember {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  font-size: 13px;
  color: var(--ink-soft);
  cursor: pointer;
  user-select: none;
}

.remember input {
  width: 14px;
  height: 14px;
  accent-color: var(--accent);
  cursor: pointer;
}

.demo-link {
  padding: 0;
  border: none;
  background: none;
  font-size: 13px;
  color: var(--accent);
  cursor: pointer;
}

.demo-link:hover {
  color: var(--accent-hover);
  text-decoration: underline;
  text-underline-offset: 3px;
}

.submit-btn {
  width: 100%;
  height: 46px;
  border: none !important;
  border-radius: 10px;
  font-size: 15px;
  font-weight: 600;
  letter-spacing: 0.08em;
  background: var(--accent) !important;
  transition: background-color 0.2s ease, transform 0.15s ease;
}

.submit-btn:hover {
  background: var(--accent-hover) !important;
}

.submit-btn:active {
  transform: scale(0.99);
}

.form-error {
  display: flex;
  align-items: flex-start;
  gap: 8px;
  margin: 16px 0 0;
  padding: 10px 12px;
  border-radius: 8px;
  background: rgba(180, 35, 24, 0.05);
  border: 1px solid rgba(180, 35, 24, 0.16);
  color: var(--danger);
  font-size: 13px;
  line-height: 1.5;
}

.form-error__mark {
  display: inline-grid;
  place-items: center;
  width: 16px;
  height: 16px;
  margin-top: 1px;
  border-radius: 50%;
  background: var(--danger);
  color: #fff;
  font-size: 11px;
  font-weight: 700;
  flex-shrink: 0;
}

.err-fade-enter-active,
.err-fade-leave-active {
  transition: opacity 0.2s ease, transform 0.2s ease;
}

.err-fade-enter-from,
.err-fade-leave-to {
  opacity: 0;
  transform: translateY(-4px);
}

.form-footnote {
  margin-top: 28px;
  padding-top: 20px;
  border-top: 1px solid var(--line);
}

.form-footnote p {
  margin: 0;
  font-size: 12px;
  line-height: 1.65;
  color: var(--muted);
}

.copyright {
  margin-top: 8px !important;
  color: #9aafbc;
}

@keyframes grid-drift {
  from { background-position: 0 0; }
  to { background-position: 44px 44px; }
}

@keyframes scan-sweep {
  0% { top: -20%; opacity: 0; }
  15% { opacity: 1; }
  85% { opacity: 1; }
  100% { top: 90%; opacity: 0; }
}

@keyframes ring-breathe {
  0%, 100% { opacity: 0.85; transform: scale(1); }
  50% { opacity: 1; transform: scale(1.04); }
}

@keyframes rise-in {
  from {
    opacity: 0;
    transform: translateY(14px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

@keyframes shake {
  10%, 90% { transform: translateX(-2px); }
  20%, 80% { transform: translateX(3px); }
  30%, 50%, 70% { transform: translateX(-5px); }
  40%, 60% { transform: translateX(5px); }
}

@media (max-width: 980px) {
  .login-page {
    grid-template-columns: 1fr;
    overflow: auto;
  }

  .brand-side__viz,
  .brand-side__scan,
  .stat-row {
    display: none;
  }

  .brand-side__content {
    padding: 24px 20px 28px;
  }

  .brand-hero {
    margin-top: 24px;
  }

  .brand-hero h1 {
    font-size: 24px;
  }

  .brand-hero h1 br {
    display: none;
  }

  .brand-foot {
    margin-top: 18px;
  }

  .form-side {
    padding: 20px 16px 40px;
    border-left: none;
    align-items: flex-start;
  }

  .form-panel {
    padding: 28px 22px 22px;
    max-width: 100%;
  }
}
</style>
