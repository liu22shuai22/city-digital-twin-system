<template>
  <div class="exploration-overlay">
    <!-- 半透明背景层 -->
    <div class="overlay-backdrop" @click="handleClose" />
    
    <!-- 手绘风格插画层 -->
    <div class="illustration-layer">
      <!-- 浮动装饰 - 路灯 -->
      <div class="deco-lantern" :style="decoStyle1">
        <svg viewBox="0 0 40 80" class="lantern-svg">
          <rect x="17" y="0" width="6" height="15" fill="#8b7355"/>
          <ellipse cx="20" cy="35" rx="16" ry="20" fill="#fff5e6" opacity="0.9"/>
          <ellipse cx="20" cy="35" rx="12" ry="16" fill="#ffecd2" opacity="0.8"/>
          <ellipse cx="20" cy="35" rx="8" ry="12" fill="#ffdd99" opacity="0.6"/>
          <circle cx="20" cy="35" r="5" fill="#ffe4a0" class="glow-pulse"/>
        </svg>
      </div>
      
      <!-- 浮动装饰 - 邮筒 -->
      <div class="deco-mailbox" :style="decoStyle2">
        <svg viewBox="0 0 50 60" class="mailbox-svg">
          <rect x="10" y="20" width="30" height="35" rx="4" fill="#4a90d9"/>
          <rect x="8" y="16" width="34" height="8" rx="3" fill="#5ba0e9"/>
          <rect x="22" y="8" width="6" height="12" fill="#8b7355"/>
          <ellipse cx="25" cy="6" rx="6" ry="4" fill="#3d7bc9"/>
          <circle cx="35" cy="50" r="3" fill="#ffe4a0" class="glow-pulse"/>
        </svg>
      </div>
      
      <!-- 浮动装饰 - 咖啡杯 -->
      <div class="deco-coffee" :style="decoStyle3">
        <svg viewBox="0 0 50 50" class="coffee-svg">
          <path d="M10 15 L15 45 L35 45 L40 15 Z" fill="#f5f0eb" stroke="#d4c4b5" stroke-width="2"/>
          <ellipse cx="25" cy="15" rx="15" ry="5" fill="#e8ddd3"/>
          <ellipse cx="25" cy="15" rx="12" ry="4" fill="#8b6f4e"/>
          <path d="M40 20 Q50 20 50 30 Q50 38 40 38" stroke="#d4c4b5" stroke-width="3" fill="none"/>
          <path d="M20 8 Q22 2 24 8" stroke="#c4b5a5" stroke-width="2" fill="none" class="steam"/>
        </svg>
      </div>
    </div>
    
    <!-- 地图上的发光粒子 -->
    <div class="particles-container">
      <div
        v-for="particle in particles"
        :key="particle.id"
        class="particle"
        :style="{
          left: particle.x + '%',
          top: particle.y + '%',
          animationDelay: particle.delay + 's',
          '--hue': particle.hue
        }"
      />
    </div>
    
    <!-- 实时人流动画 -->
    <div class="traffic-animation">
      <div
        v-for="ped in pedestrians"
        :key="ped.id"
        class="pedestrian"
        :style="{
          left: ped.startX + '%',
          top: ped.startY + '%',
          animationDuration: ped.duration + 's',
          animationDelay: ped.delay + 's'
        }"
      >
        <span class="ped-icon">{{ ped.icon }}</span>
      </div>
    </div>
    
    <!-- 主内容卡片 -->
    <div class="main-card">
      <!-- 关闭按钮 -->
      <button class="close-btn" @click="handleClose" aria-label="关闭">
        <van-icon name="cross" />
      </button>
      
      <!-- 标题区域 -->
      <div class="card-header">
        <div class="sparkle-icon">✨</div>
        <h2 class="card-title">{{ mainTitle }}</h2>
        <p class="card-subtitle">{{ mainSubtitle }}</p>
      </div>
      
      <!-- 探索按钮 -->
      <button class="explore-btn" @click="handleExplore">
        <span class="btn-icon">🚶‍♂️</span>
        <span class="btn-text">探索附近</span>
        <van-icon name="arrow" class="btn-arrow" />
      </button>
      
      <!-- 氛围文案 -->
      <p class="atmosphere-text">
        <span class="atmosphere-icon">💫</span>
        这里目前没有您的筛选结果，但这里的生活正热闹地进行着
      </p>
      
      <!-- 热门搜索胶囊 -->
      <div class="hot-searches">
        <div class="hot-header">
          <span class="hot-icon">🔥</span>
          <span class="hot-title">大家都在搜</span>
        </div>
        <div class="hot-scroll">
          <button
            v-for="hot in hotSearches"
            :key="hot"
            class="hot-tag"
            @click="handleHotSearch(hot)"
          >
            {{ hot }}
          </button>
        </div>
      </div>
      
      <!-- 快捷切换 -->
      <div class="quick-switch">
        <button class="switch-btn" @click="handleSwitchCategory">
          <van-icon name="exchange" />
          <span>切换搜索</span>
        </button>
      </div>
    </div>
    
    <!-- 呼吸动画背景 -->
    <div class="breathing-bg" />
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted, onUnmounted } from 'vue'
import { showToast } from 'vant'

const props = withDefaults(defineProps<{
  category?: string
  categoryLabel?: string
}>(), {
  category: '',
  categoryLabel: '设施'
})

const emit = defineEmits<{
  (e: 'switch'): void
  (e: 'category-change', category: string): void
  (e: 'close'): void
}>()

const handleClose = () => {
  emit('close')
}

// 动画装饰定位
const decoStyle1 = ref({})
const decoStyle2 = ref({})
const decoStyle3 = ref({})

// 粒子配置
interface Particle {
  id: number
  x: number
  y: number
  delay: number
  hue: number
}

const particles = ref<Particle[]>([])
const pedestrians = ref<Array<{
  id: number
  startX: number
  startY: number
  duration: number
  delay: number
  icon: string
}>>([])

// 热门搜索
const hotSearches = ref<string[]>([
  '复古理发店',
  '网红便利店',
  '独立咖啡馆',
  '涂鸦墙',
  '复古唱片店',
  '社区图书馆'
])

// 标题文案
const mainTitle = computed(() => {
  if (props.categoryLabel) {
    return `诶，${props.categoryLabel}还没被标注过`
  }
  return '这边还没被探索过'
})

const mainSubtitle = computed(() => {
  if (props.categoryLabel) {
    return '敬请期待更多功能'
  }
  return '敬请期待更多功能'
})

// 初始化粒子
const initParticles = () => {
  const newParticles: Particle[] = []
  for (let i = 0; i < 15; i++) {
    newParticles.push({
      id: i,
      x: 10 + Math.random() * 80,
      y: 20 + Math.random() * 60,
      delay: Math.random() * 3,
      hue: 200 + Math.random() * 60
    })
  }
  particles.value = newParticles
}

// 初始化行人动画
const initPedestrians = () => {
  const icons = ['🚶', '🚶‍♀️', '🧑‍🦯', '🐕']
  const newPedestrians = []
  for (let i = 0; i < 6; i++) {
    newPedestrians.push({
      id: i,
      startX: Math.random() * 100,
      startY: 30 + Math.random() * 40,
      duration: 8 + Math.random() * 6,
      delay: Math.random() * 5,
      icon: icons[Math.floor(Math.random() * icons.length)]
    })
  }
  pedestrians.value = newPedestrians
}

// 处理探索点击
const handleExplore = () => {
  showToast({
    message: '该功能即将上线，敬请期待',
    position: 'bottom',
    duration: 2000
  })
}

// 处理热门搜索点击
const handleHotSearch = (_hot: string) => {
  showToast({
    message: '该功能即将上线，敬请期待',
    position: 'bottom',
    duration: 2000
  })
}

// 处理切换分类
const handleSwitchCategory = () => {
  emit('switch')
}

// 分类切换选项
const categoryCycle = ['all', 'park', 'supermarket', 'school', 'hospital']
let currentCycleIndex = 0

const cycleToNextCategory = () => {
  currentCycleIndex = (currentCycleIndex + 1) % categoryCycle.length
  const nextCategory = categoryCycle[currentCycleIndex]
  emit('category-change', nextCategory)
}

onMounted(() => {
  initParticles()
  initPedestrians()
  
  // 每10秒更新粒子位置
  const particleInterval = setInterval(() => {
    particles.value.forEach(p => {
      p.x = 10 + Math.random() * 80
      p.y = 20 + Math.random() * 60
    })
  }, 10000)
  
  onUnmounted(() => {
    clearInterval(particleInterval)
  })
})

// 暴露方法供父组件调用
defineExpose({
  cycleToNextCategory
})
</script>

<style scoped>
.exploration-overlay {
  position: absolute;
  inset: 0;
  z-index: 1000;
  display: flex;
  align-items: center;
  justify-content: center;
  pointer-events: auto;
}

/* 半透明背景 */
.overlay-backdrop {
  position: absolute;
  inset: 0;
  background: linear-gradient(
    180deg,
    rgba(255, 240, 230, 0.7) 0%,
    rgba(255, 235, 240, 0.6) 50%,
    rgba(230, 245, 255, 0.7) 100%
  );
  backdrop-filter: blur(2px);
  cursor: pointer;
}

/* 呼吸动画背景 */
.breathing-bg {
  position: absolute;
  inset: 0;
  background: radial-gradient(
    ellipse at center,
    rgba(255, 200, 150, 0.15) 0%,
    rgba(135, 206, 235, 0.1) 50%,
    transparent 70%
  );
  animation: breathing 4s ease-in-out infinite;
  pointer-events: none;
}

@keyframes breathing {
  0%, 100% {
    transform: scale(1);
    opacity: 0.6;
  }
  50% {
    transform: scale(1.1);
    opacity: 0.9;
  }
}

/* 插画层 */
.illustration-layer {
  position: absolute;
  inset: 0;
  pointer-events: none;
  overflow: hidden;
}

.deco-lantern,
.deco-mailbox,
.deco-coffee {
  position: absolute;
  animation: float 4s ease-in-out infinite;
  filter: drop-shadow(0 4px 8px rgba(0, 0, 0, 0.1));
}

.deco-lantern {
  left: 5%;
  top: 15%;
  width: 40px;
  animation-delay: 0s;
}

.deco-mailbox {
  right: 8%;
  top: 25%;
  width: 45px;
  animation-delay: -1.5s;
}

.deco-coffee {
  left: 8%;
  bottom: 20%;
  width: 50px;
  animation-delay: -3s;
}

@keyframes float {
  0%, 100% {
    transform: translateY(0) rotate(-2deg);
  }
  50% {
    transform: translateY(-12px) rotate(2deg);
  }
}

.lantern-svg,
.mailbox-svg,
.coffee-svg {
  width: 100%;
  height: auto;
}

.glow-pulse {
  animation: glow 2s ease-in-out infinite;
}

@keyframes glow {
  0%, 100% {
    opacity: 0.6;
    filter: blur(0px);
  }
  50% {
    opacity: 1;
    filter: blur(2px);
  }
}

.steam {
  animation: steam 2s ease-in-out infinite;
}

@keyframes steam {
  0%, 100% {
    opacity: 0;
    transform: translateY(0);
  }
  50% {
    opacity: 0.7;
    transform: translateY(-5px);
  }
}

/* 发光粒子 */
.particles-container {
  position: absolute;
  inset: 0;
  pointer-events: none;
}

.particle {
  position: absolute;
  width: 8px;
  height: 8px;
  background: radial-gradient(
    circle,
    hsla(var(--hue), 80%, 70%, 0.9) 0%,
    hsla(var(--hue), 80%, 60%, 0.4) 50%,
    transparent 70%
  );
  border-radius: 50%;
  animation: sparkle 3s ease-in-out infinite;
  box-shadow: 0 0 10px hsla(var(--hue), 80%, 60%, 0.5);
}

@keyframes sparkle {
  0%, 100% {
    transform: scale(0.8) translateY(0);
    opacity: 0.4;
  }
  50% {
    transform: scale(1.3) translateY(-15px);
    opacity: 1;
  }
}

/* 人流动画 */
.traffic-animation {
  position: absolute;
  inset: 0;
  pointer-events: none;
}

.pedestrian {
  position: absolute;
  animation: walk linear infinite;
  font-size: 18px;
  text-shadow: 0 2px 4px rgba(0, 0, 0, 0.2);
}

@keyframes walk {
  0% {
    transform: translateX(0) translateY(0);
    opacity: 0;
  }
  10% {
    opacity: 1;
  }
  90% {
    opacity: 1;
  }
  100% {
    transform: translateX(100px) translateY(-30px);
    opacity: 0;
  }
}

/* 主卡片 */
.main-card {
  position: relative;
  width: calc(100% - 32px);
  max-width: 380px;
  background: rgba(255, 255, 255, 0.95);
  backdrop-filter: blur(20px);
  border-radius: 24px;
  padding: 24px 20px;
  box-shadow: 
    0 8px 32px rgba(0, 0, 0, 0.08),
    0 2px 8px rgba(0, 0, 0, 0.04),
    inset 0 1px 0 rgba(255, 255, 255, 0.8);
  border: 1px solid rgba(255, 255, 255, 0.6);
  z-index: 100;
}

/* 关闭按钮 */
.close-btn {
  position: absolute;
  top: 12px;
  right: 12px;
  width: 32px;
  height: 32px;
  display: flex;
  align-items: center;
  justify-content: center;
  border: none;
  border-radius: 50%;
  background: rgba(0, 0, 0, 0.05);
  color: #969799;
  font-size: 16px;
  cursor: pointer;
  transition: all 0.2s ease;
  z-index: 200;
}

.close-btn:hover {
  background: rgba(0, 0, 0, 0.1);
  color: #646566;
}

.close-btn:active {
  transform: scale(0.92);
  background: rgba(0, 0, 0, 0.15);
}

.card-header {
  text-align: center;
  margin-bottom: 20px;
}

.sparkle-icon {
  font-size: 36px;
  margin-bottom: 8px;
  animation: bounce 2s ease-in-out infinite;
}

@keyframes bounce {
  0%, 100% {
    transform: translateY(0) scale(1);
  }
  50% {
    transform: translateY(-8px) scale(1.1);
  }
}

.card-title {
  font-size: 22px;
  font-weight: 700;
  color: #323233;
  margin: 0 0 8px 0;
  letter-spacing: 0.5px;
}

.card-subtitle {
  font-size: 14px;
  color: #969799;
  margin: 0;
  line-height: 1.6;
}

/* 探索按钮 */
.explore-btn {
  width: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 10px;
  padding: 14px 20px;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  border: none;
  border-radius: 16px;
  color: #fff;
  font-size: 16px;
  font-weight: 600;
  cursor: pointer;
  transition: all 0.3s ease;
  box-shadow: 0 4px 15px rgba(102, 126, 234, 0.4);
  margin-bottom: 16px;
  position: relative;
  z-index: 10;
}

.explore-btn:active {
  transform: scale(0.98);
  box-shadow: 0 2px 8px rgba(102, 126, 234, 0.3);
}

.btn-icon {
  font-size: 20px;
}

.btn-arrow {
  font-size: 18px;
  transition: transform 0.3s ease;
}

.explore-btn:active .btn-arrow {
  transform: translateX(4px);
}

/* 氛围文案 */
.atmosphere-text {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  font-size: 12px;
  color: #969799;
  margin: 0 0 16px 0;
  text-align: center;
  line-height: 1.6;
}

.atmosphere-icon {
  font-size: 16px;
  animation: pulse 2s ease-in-out infinite;
}

@keyframes pulse {
  0%, 100% {
    transform: scale(1);
  }
  50% {
    transform: scale(1.2);
  }
}

/* 热门搜索 */
.hot-searches {
  margin-bottom: 16px;
}

.hot-header {
  display: flex;
  align-items: center;
  gap: 6px;
  margin-bottom: 10px;
}

.hot-icon {
  font-size: 16px;
}

.hot-title {
  font-size: 13px;
  color: #323233;
  font-weight: 600;
}

.hot-scroll {
  display: flex;
  gap: 8px;
  overflow-x: auto;
  padding-bottom: 4px;
  scrollbar-width: none;
}

.hot-scroll::-webkit-scrollbar {
  display: none;
}

.hot-tag {
  flex-shrink: 0;
  padding: 8px 14px;
  background: linear-gradient(135deg, #fff5f5, #fff0f0);
  border: 1px solid rgba(255, 100, 100, 0.2);
  border-radius: 20px;
  font-size: 12px;
  color: #ee0a24;
  cursor: pointer;
  transition: all 0.2s ease;
  white-space: nowrap;
  position: relative;
  z-index: 10;
}

.hot-tag:active {
  transform: scale(0.95);
  background: linear-gradient(135deg, #ffe8e8, #ffdcdc);
}

/* 快速切换 */
.quick-switch {
  display: flex;
  justify-content: center;
}

.switch-btn {
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 10px 18px;
  background: rgba(25, 137, 250, 0.06);
  border: 1px solid rgba(25, 137, 250, 0.15);
  position: relative;
  z-index: 10;
  border-radius: 20px;
  font-size: 13px;
  color: #1989fa;
  cursor: pointer;
  transition: all 0.2s ease;
}

.switch-btn:active {
  background: rgba(25, 137, 250, 0.12);
  transform: scale(0.98);
}
</style>
