<template>
  <div class="login-page" @mousemove="handleMouseMove">
    <!-- 背景层：抽象城市线条与几何图形 -->
    <div class="bg-container">
      <div class="bg-city-lines"></div>
      <div class="bg-geometry geo-1"></div>
      <div class="bg-geometry geo-2"></div>
      <div class="bg-geometry geo-3"></div>
    </div>

    <!-- 氛围光效：超大柔和发光 -->
    <div class="ambient-glow"></div>

    <!-- 鼠标跟随光晕 -->
    <div 
      class="mouse-follow-glow" 
      :style="{ transform: `translate(${mousePos.x}px, ${mousePos.y}px)` }"
    ></div>

    <!-- 主登录卡片：玻璃拟态 -->
    <div class="login-card">
      <!-- 左侧：品牌展示区 -->
      <div class="brand-section">
        <div class="brand-header">
          <div class="logo-box">
            <svg viewBox="0 0 40 40" fill="none" xmlns="http://www.w3.org/2000/svg">
              <rect width="40" height="40" rx="10" fill="#4F46E5" />
              <path d="M20 8C15.5817 8 12 11.5817 12 16C12 20.4183 20 32 20 32C20 32 28 20.4183 28 16C28 11.5817 24.4183 8 20 8Z" fill="white" />
              <circle cx="20" cy="16" r="3.5" fill="#4F46E5" />
            </svg>
          </div>
          <div class="brand-info">
            <h1 class="brand-name">城市数字孪生</h1>
            <p class="brand-sub">智慧运营 · 感知城市</p>
          </div>
        </div>

        <div class="value-modules">
          <div v-for="(item, index) in valueProps" :key="index" class="value-item">
            <div class="value-icon-container">
              <div class="dynamic-graphic" :class="item.effectClass">
                <!-- 动态微图形：通过 CSS 实现 -->
                <div v-if="item.id === 'monitor'" class="grid-3d"></div>
                <div v-if="item.id === 'simulation'" class="data-stream"></div>
                <div v-if="item.id === 'governance'" class="decision-node"></div>
              </div>
              <el-icon class="value-icon"><component :is="item.icon" /></el-icon>
            </div>
            <div class="value-content">
              <h3 class="value-title">{{ item.title }}</h3>
              <p class="value-desc">{{ item.desc }}</p>
            </div>
          </div>
        </div>
      </div>

      <!-- 右侧：登录表单区 -->
      <div class="form-section">
        <div class="form-header">
          <h2 class="form-title">欢迎登录管理员后台</h2>
          <p class="form-sub">使用管理员账号密码登录系统</p>
        </div>

        <el-form
          ref="formRef"
          :model="form"
          :rules="rules"
          class="login-form"
          @submit.prevent="handleLogin"
        >
          <el-form-item prop="username">
            <el-input
              v-model="form.username"
              placeholder="请输入管理员账号"
              class="glass-input"
            >
              <template #prefix>
                <el-icon class="input-icon"><User /></el-icon>
              </template>
            </el-input>
          </el-form-item>

          <el-form-item prop="password">
            <el-input
              v-model="form.password"
              :type="passwordVisible ? 'text' : 'password'"
              placeholder="请输入登录密码"
              class="glass-input"
            >
              <template #prefix>
                <el-icon class="input-icon"><Lock /></el-icon>
              </template>
              <template #suffix>
                <el-icon 
                  class="cursor-pointer eye-icon" 
                  @click="passwordVisible = !passwordVisible"
                >
                  <component :is="passwordVisible ? 'View' : 'Hide'" />
                </el-icon>
              </template>
            </el-input>
          </el-form-item>

          <el-button
            type="primary"
            class="submit-btn"
            :loading="loading"
            @click="handleLogin"
          >
            <span>立即登录</span>
            <div class="btn-glow"></div>
          </el-button>

          <div class="form-footer">
            <el-button 
              round 
              size="small" 
              class="test-account-btn"
              @click="fillTestAccount"
            >
              测试账号一键填充
            </el-button>
          </div>
        </el-form>

        <!-- 页脚版权 -->
        <div class="form-copyright">
          © {{ currentYear }} 城市数字孪生平台 版权所有
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { reactive, ref, onMounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { 
  User, Lock, View, Hide, 
  Monitor, DataAnalysis, Connection 
} from '@element-plus/icons-vue'
import type { FormInstance, FormRules } from 'element-plus'
import { ElMessage } from 'element-plus'
import { adminLogin } from '@/api/auth'
import { setAuthInfo } from '@/utils/token'
import dayjs from 'dayjs'

const router = useRouter()
const route = useRoute()
const formRef = ref<FormInstance>()
const loading = ref(false)
const passwordVisible = ref(false)
const currentYear = dayjs().year()
const mousePos = reactive({ x: 0, y: 0 })

const form = reactive({
  username: '',
  password: '',
})

const rules: FormRules = {
  username: [{ required: true, message: '请输入账号', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }],
}

const valueProps = [
  { 
    id: 'monitor',
    icon: Monitor, 
    title: '多维监测', 
    desc: '全方位感知城市运行态势',
    effectClass: 'monitor-effect'
  },
  { 
    id: 'simulation',
    icon: DataAnalysis, 
    title: '数据仿真', 
    desc: '高精度模拟城市发展演变',
    effectClass: 'simulation-effect'
  },
  { 
    id: 'governance',
    icon: Connection, 
    title: '协同治理', 
    desc: '驱动智慧化运营与精准决策',
    effectClass: 'governance-effect'
  }
]

const handleMouseMove = (e: MouseEvent) => {
  mousePos.x = e.clientX
  mousePos.y = e.clientY
}

onMounted(() => {
  document.body.style.backgroundColor = '#f0f4f8'
})

const fillTestAccount = () => {
  form.username = 'admin'
  form.password = 'admin123'
  ElMessage.success('已填充测试账号')
}

const handleLogin = async () => {
  if (!formRef.value) return
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return

  loading.value = true
  try {
    const res = await adminLogin({
      username: form.username.trim(),
      password: form.password,
    })
    setAuthInfo(res.token, res.id, res.nickname, res.role)
    ElMessage.success('登录成功')
    
    const target = (route.query.redirect as string) || '/dashboard'
    router.replace(target)
  } catch (err) {
    console.error('Login error:', err)
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.login-page {
  width: 100vw;
  height: 100vh;
  background: #f0f4f8;
  display: flex;
  align-items: center;
  justify-content: center;
  position: relative;
  overflow: hidden;
  font-family: 'Inter', 'PingFang SC Light', sans-serif;
}

/* 背景层设计 */
.bg-container {
  position: absolute;
  inset: 0;
  z-index: 0;
}

.bg-city-lines {
  position: absolute;
  inset: 0;
  background-image: 
    linear-gradient(rgba(79, 70, 229, 0.05) 1px, transparent 1px),
    linear-gradient(90deg, rgba(79, 70, 229, 0.05) 1px, transparent 1px);
  background-size: 50px 50px;
  mask-image: radial-gradient(circle at center, black, transparent 80%);
  animation: gridMove 20s linear infinite;
}

@keyframes gridMove {
  from { background-position: 0 0; }
  to { background-position: 50px 50px; }
}

.bg-geometry {
  position: absolute;
  background: linear-gradient(135deg, rgba(79, 70, 229, 0.1), rgba(96, 165, 250, 0.1));
  border-radius: 30% 70% 70% 30% / 30% 30% 70% 70%;
  filter: blur(40px);
  animation: morphing 15s ease-in-out infinite alternate;
}

.geo-1 { width: 400px; height: 400px; top: -100px; left: -100px; }
.geo-2 { width: 500px; height: 500px; bottom: -150px; right: -150px; animation-delay: -5s; }
.geo-3 { width: 300px; height: 300px; top: 20%; right: 10%; animation-delay: -2s; }

@keyframes morphing {
  0% { border-radius: 30% 70% 70% 30% / 30% 30% 70% 70%; transform: translate(0, 0) rotate(0deg); }
  100% { border-radius: 70% 30% 30% 70% / 70% 70% 30% 30%; transform: translate(50px, 50px) rotate(90deg); }
}

/* 氛围光效 */
.ambient-glow {
  position: absolute;
  width: 800px;
  height: 800px;
  background: radial-gradient(circle, rgba(96, 165, 250, 0.15) 0%, transparent 70%);
  top: 50%;
  left: 50%;
  transform: translate(-50%, -50%);
  filter: blur(100px);
  pointer-events: none;
}

/* 鼠标跟随光晕 */
.mouse-follow-glow {
  position: fixed;
  width: 400px;
  height: 400px;
  background: radial-gradient(circle, rgba(79, 70, 229, 0.08) 0%, transparent 70%);
  top: -200px;
  left: -200px;
  z-index: 1;
  pointer-events: none;
  transition: transform 0.1s ease-out;
}

/* 登录大卡片：玻璃拟态 */
.login-card {
  width: 960px;
  height: 600px;
  background: rgba(255, 255, 255, 0.1);
  backdrop-filter: blur(20px);
  -webkit-backdrop-filter: blur(20px);
  border-radius: 32px;
  display: flex;
  border: 1px solid rgba(255, 255, 255, 0.2);
  box-shadow: 0 25px 50px -12px rgba(0, 0, 0, 0.1);
  z-index: 10;
  overflow: hidden;
}

/* 左侧品牌展示区 */
.brand-section {
  width: 42%;
  padding: 60px 48px;
  display: flex;
  flex-direction: column;
  background: rgba(255, 255, 255, 0.05);
}

.brand-header {
  display: flex;
  align-items: center;
  gap: 16px;
  margin-bottom: 60px;
}

.logo-box {
  width: 48px;
  height: 48px;
  filter: drop-shadow(0 4px 6px rgba(79, 70, 229, 0.2));
}

.brand-name {
  color: #1e293b;
  font-size: 26px;
  font-weight: 600;
  margin: 0;
  letter-spacing: -0.5px;
}

.brand-sub {
  color: #64748b;
  font-size: 14px;
  margin: 4px 0 0;
}

.value-modules {
  display: flex;
  flex-direction: column;
  gap: 40px;
}

.value-item {
  display: flex;
  align-items: center;
  gap: 20px;
}

.value-icon-container {
  position: relative;
  width: 48px;
  height: 48px;
  display: flex;
  align-items: center;
  justify-content: center;
}

.value-icon {
  font-size: 24px;
  color: #4f46e5;
  z-index: 2;
}

.dynamic-graphic {
  position: absolute;
  inset: 0;
  z-index: 1;
}

/* 多维监测：3D网格动效 */
.monitor-effect .grid-3d {
  width: 100%;
  height: 100%;
  background: 
    linear-gradient(rgba(79, 70, 229, 0.1) 1px, transparent 1px),
    linear-gradient(90deg, rgba(79, 70, 229, 0.1) 1px, transparent 1px);
  background-size: 8px 8px;
  transform: perspective(100px) rotateX(45deg);
  animation: floatGrid 3s ease-in-out infinite;
}

@keyframes floatGrid {
  0%, 100% { transform: perspective(100px) rotateX(45deg) translateY(0); }
  50% { transform: perspective(100px) rotateX(45deg) translateY(-5px); }
}

/* 数据仿真：数据流线条 */
.simulation-effect .data-stream {
  width: 100%;
  height: 100%;
  background: repeating-linear-gradient(0deg, transparent, transparent 4px, rgba(96, 165, 250, 0.2) 4px, rgba(96, 165, 250, 0.2) 5px);
  animation: streamMove 2s linear infinite;
}

@keyframes streamMove {
  from { background-position: 0 0; }
  to { background-position: 0 40px; }
}

/* 协同治理：决策节点 */
.governance-effect .decision-node {
  width: 100%;
  height: 100%;
  border: 2px dashed rgba(79, 70, 229, 0.2);
  border-radius: 50%;
  animation: rotateNode 10s linear infinite;
}

@keyframes rotateNode {
  from { transform: rotate(0deg); }
  to { transform: rotate(360deg); }
}

.value-title {
  color: #1e293b;
  font-size: 16px;
  font-weight: 600;
  margin: 0;
}

.value-desc {
  color: #64748b;
  font-size: 13px;
  margin: 4px 0 0;
}

/* 右侧登录表单区 */
.form-section {
  flex: 1;
  padding: 60px 80px;
  display: flex;
  flex-direction: column;
  justify-content: center;
  background: rgba(255, 255, 255, 0.2);
  position: relative;
}

.form-header {
  margin-bottom: 40px;
}

.form-title {
  color: #1e293b;
  font-size: 24px;
  font-weight: 600;
  margin: 0;
}

.form-sub {
  color: #64748b;
  font-size: 14px;
  margin: 12px 0 0;
}

.login-form :deep(.el-form-item) {
  margin-bottom: 24px;
}

/* 玻璃拟态输入框 */
.glass-input :deep(.el-input__wrapper) {
  background-color: rgba(255, 255, 255, 0.15) !important;
  box-shadow: none !important;
  border: none;
  border-bottom: 1px solid rgba(0, 0, 0, 0.05);
  padding: 12px 16px;
  border-radius: 12px;
  transition: all 0.3s;
}

.glass-input :deep(.el-input__wrapper.is-focus) {
  background-color: rgba(255, 255, 255, 0.25) !important;
  box-shadow: 0 0 15px rgba(96, 165, 250, 0.2) !important;
  border-bottom-color: #4f46e5;
}

.glass-input :deep(.el-input__inner) {
  color: #1e293b !important;
  font-size: 15px;
}

.glass-input :deep(.el-input__prefix-inner) {
  font-size: 18px;
  color: #64748b;
}

/* 主登录按钮：渐变能量感 */
.submit-btn {
  width: 100%;
  height: 52px;
  font-size: 16px;
  font-weight: 600;
  border-radius: 14px;
  margin-top: 12px;
  background: linear-gradient(135deg, #4f46e5, #60a5fa);
  border: none;
  position: relative;
  overflow: hidden;
  transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
}

.submit-btn:hover {
  transform: scale(1.02);
  filter: brightness(1.05);
}

.submit-btn:active {
  transform: scale(0.98);
}

.btn-glow {
  position: absolute;
  inset: 0;
  background: radial-gradient(circle at center, rgba(255, 255, 255, 0.3), transparent 70%);
  opacity: 0;
  transition: opacity 0.3s;
}

.submit-btn:hover .btn-glow {
  opacity: 1;
  animation: pulse 2s infinite;
}

@keyframes pulse {
  0%, 100% { transform: scale(1); opacity: 0.3; }
  50% { transform: scale(1.2); opacity: 0.5; }
}

.form-footer {
  margin-top: 24px;
  text-align: center;
}

/* 辅助按钮 */
.test-account-btn {
  background-color: rgba(0, 0, 0, 0.03) !important;
  border: 1px solid rgba(0, 0, 0, 0.05) !important;
  color: #64748b !important;
  padding: 8px 20px !important;
  font-size: 12px !important;
  transition: all 0.3s;
}

.test-account-btn:hover {
  background-color: rgba(0, 0, 0, 0.06) !important;
  color: #4f46e5 !important;
}

/* 版权信息 */
.form-copyright {
  position: absolute;
  bottom: 24px;
  left: 0;
  right: 0;
  text-align: center;
  color: #94a3b8;
  font-size: 12px;
}

.cursor-pointer {
  cursor: pointer;
  color: #64748b;
}

/* 响应式适配 */
@media (max-width: 960px) {
  .login-card {
    width: 95%;
    max-width: 440px;
    height: auto;
    flex-direction: column;
  }
  .brand-section {
    display: none;
  }
  .form-section {
    padding: 40px 32px;
  }
  .form-copyright {
    position: relative;
    margin-top: 40px;
    bottom: 0;
  }
}
</style>


