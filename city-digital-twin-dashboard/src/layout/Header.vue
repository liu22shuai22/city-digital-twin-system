<template>
  <div class="header-container" :class="{ 'is-immersive': immersive }">
    <!-- 企业级驾驶舱顶栏：左菜单 · 居中主标题 · 右状态 -->
    <template v-if="immersive">
      <header class="cockpit-topbar">
        <div class="cockpit-topbar__left">
          <button type="button" class="icon-btn" aria-label="打开菜单" @click="onMenuClick">
            <el-icon><Menu /></el-icon>
          </button>
        </div>

        <div class="cockpit-topbar__center">
          <span class="cockpit-wing cockpit-wing--l" aria-hidden="true" />
          <div class="cockpit-topbar__titles">
            <h1 class="cockpit-topbar__main">城市数字孪生</h1>
            <p class="cockpit-topbar__sub">Urban Digital Twin · 可视化决策驾驶舱</p>
          </div>
          <span class="cockpit-wing cockpit-wing--r" aria-hidden="true" />
        </div>

        <div class="cockpit-topbar__right">
          <div class="status-cluster">
            <div class="status-cluster__time" aria-live="polite">
              <span class="status-cluster__live" title="实时时钟" />
              <div class="status-cluster__time-core">
                <time class="status-cluster__hms">{{ timeText }}</time>
                <span class="status-cluster__meta">
                  <span class="status-cluster__week">{{ weekText }}</span>
                  <span class="status-cluster__meta-sep">·</span>
                  <span class="status-cluster__date">{{ dateText }}</span>
                </span>
              </div>
            </div>
            <span class="status-cluster__divider" aria-hidden="true" />
            <el-dropdown trigger="click" placement="bottom-end" @command="onCommand">
              <button type="button" class="status-cluster__user" :title="displayName">
                <span class="status-cluster__avatar-wrap">
                  <el-avatar :size="32" class="status-cluster__avatar">{{ avatarText }}</el-avatar>
                  <span class="status-cluster__online" aria-hidden="true" />
                </span>
                <span class="status-cluster__user-text">
                  <span class="status-cluster__name">{{ displayName }}</span>
                  <span class="status-cluster__role">管理端账户</span>
                </span>
                <el-icon class="status-cluster__arrow"><ArrowDown /></el-icon>
              </button>
              <template #dropdown>
                <el-dropdown-menu>
                  <el-dropdown-item command="feedbacks">反馈工单</el-dropdown-item>
                  <el-dropdown-item command="config">系统配置</el-dropdown-item>
                  <el-dropdown-item command="logout" divided>退出登录</el-dropdown-item>
                </el-dropdown-menu>
              </template>
            </el-dropdown>
          </div>
        </div>

        <div class="cockpit-topbar__scanline" aria-hidden="true" />
        <div class="cockpit-topbar__baseline" aria-hidden="true" />
      </header>
    </template>

    <template v-else>
    <div class="left">
      <button
        type="button"
        class="icon-btn"
        aria-label="菜单"
        @click="onMenuClick"
      >
        <el-icon>
          <Fold v-if="!collapse" />
          <Expand v-else />
        </el-icon>
      </button>
      <div class="title-wrap">
        <span class="title">城市数字孪生管理员端</span>
      </div>
    </div>

    <div class="right">
      <div class="time-plain">{{ currentTime }}</div>
      <el-dropdown trigger="click" @command="onCommand">
        <button type="button" class="user-chip">
          <el-avatar :size="28" class="user-chip__avatar">{{ avatarText }}</el-avatar>
          <span class="user-chip__name">{{ displayName }}</span>
          <el-icon><ArrowDown /></el-icon>
        </button>
        <template #dropdown>
          <el-dropdown-menu>
            <el-dropdown-item command="logout" divided>退出登录</el-dropdown-item>
          </el-dropdown-menu>
        </template>
      </el-dropdown>
    </div>
    </template>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, onUnmounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { Fold, Expand, ArrowDown, Menu } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import dayjs from 'dayjs'
import { clearAuth, getAdminNickname } from '@/utils/token'

const props = defineProps({
  collapse: {
    type: Boolean,
    default: false,
  },
  immersive: {
    type: Boolean,
    default: false,
  },
})

const emit = defineEmits<{
  'update:collapse': [value: boolean]
  'open-menu': []
}>()

const router = useRouter()

const WEEK_LABELS = ['周日', '周一', '周二', '周三', '周四', '周五', '周六'] as const

const displayName = computed(() => getAdminNickname() || '管理员')
const avatarText = computed(() => {
  const n = displayName.value
  return n.length >= 1 ? n.slice(0, 1) : '管'
})

const timeText = ref('--:--:--')
const dateText = ref('')
const weekText = ref('')

const currentTime = ref('')

let timer: number | null = null

const syncClock = () => {
  const now = dayjs()
  const hms = now.format('HH:mm:ss')
  if (hms !== timeText.value) timeText.value = hms

  const date = now.format('MM月DD日')
  const week = WEEK_LABELS[now.day()]
  if (date !== dateText.value) dateText.value = date
  if (week !== weekText.value) weekText.value = week

  currentTime.value = now.format('YYYY-MM-DD HH:mm:ss')
}

onMounted(() => {
  syncClock()
  timer = window.setInterval(syncClock, 1000)
})

onUnmounted(() => {
  if (timer) clearInterval(timer)
})

const onMenuClick = () => {
  if (props.immersive) {
    emit('open-menu')
  } else {
    emit('update:collapse', !props.collapse)
  }
}

const onCommand = async (cmd: string) => {
  if (cmd === 'feedbacks') {
    router.push('/feedbacks')
    return
  }
  if (cmd === 'config') {
    router.push('/config')
    return
  }
  if (cmd !== 'logout') return
  try {
    await ElMessageBox.confirm('确定退出登录吗？', '提示', { type: 'warning' })
    clearAuth()
    ElMessage.success('已退出')
    router.replace('/login')
  } catch {
    /* 取消 */
  }
}
</script>

<style scoped>
.header-container {
  height: 52px;
  flex-shrink: 0;
  background-color: #0b0f19;
  border-bottom: 1px solid rgba(255, 255, 255, 0.06);
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 16px;
  z-index: 20;
}

.header-container.is-immersive {
  position: relative;
  flex-shrink: 0;
  width: 100%;
  height: var(--bs-header-h, 56px);
  padding: 0;
  background: rgba(2, 10, 24, 0.98);
  border-bottom: 1px solid var(--bs-border-dim, rgba(0, 120, 200, 0.18));
  pointer-events: auto;
  z-index: 30;
}

/* 企业级顶栏：左菜单 | 居中标题(可收缩) | 右状态(自适应宽度) */
.cockpit-topbar {
  position: relative;
  display: grid;
  grid-template-columns: 52px minmax(0, 1fr) auto;
  align-items: center;
  gap: 8px;
  height: 100%;
  padding: 0 12px;
  background: transparent;
}

.cockpit-topbar__left {
  display: flex;
  align-items: center;
}

.cockpit-topbar__center {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 10px;
  min-width: 0;
  overflow: hidden;
}

.cockpit-wing {
  flex: 1;
  min-width: 24px;
  max-width: 80px;
  height: 2px;
  background: linear-gradient(90deg, transparent, var(--bs-primary, #00d4ff));
  opacity: 0.75;
}

.cockpit-wing--r {
  background: linear-gradient(270deg, transparent, var(--bs-primary, #00d4ff));
}

.cockpit-topbar__titles {
  text-align: center;
  min-width: 0;
  overflow: hidden;
}

.cockpit-topbar__main {
  margin: 0;
  font-size: clamp(16px, 1.8vw, 20px);
  font-weight: 700;
  letter-spacing: 2px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  color: #fff;
  background: linear-gradient(180deg, #ffffff 30%, #7dd3fc 100%);
  -webkit-background-clip: text;
  background-clip: text;
  -webkit-text-fill-color: transparent;
  filter: drop-shadow(0 0 12px rgba(0, 212, 255, 0.35));
}

.cockpit-topbar__sub {
  margin: 2px 0 0;
  font-size: 10px;
  letter-spacing: 1px;
  color: rgba(120, 170, 210, 0.85);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.cockpit-topbar__right {
  display: flex;
  justify-content: flex-end;
  align-items: center;
  flex-shrink: 0;
}

@media (max-width: 1100px) {
  .cockpit-wing {
    display: none;
  }

  .cockpit-topbar__sub {
    display: none;
  }
}

.cockpit-topbar__baseline {
  position: absolute;
  left: 8%;
  right: 8%;
  bottom: 0;
  height: 2px;
  background: linear-gradient(
    90deg,
    transparent 0%,
    rgba(0, 212, 255, 0.2) 15%,
    var(--bs-primary, #00d4ff) 50%,
    rgba(0, 212, 255, 0.2) 85%,
    transparent 100%
  );
  box-shadow: 0 0 12px rgba(0, 212, 255, 0.5);
}

.cockpit-topbar__scanline {
  position: absolute;
  left: 0;
  right: 0;
  bottom: 0;
  height: 1px;
  background: rgba(0, 212, 255, 0.15);
  animation: topbar-scan 4s linear infinite;
  pointer-events: none;
}

@keyframes topbar-scan {
  0% {
    transform: translateX(-100%);
    opacity: 0;
  }
  10% {
    opacity: 1;
  }
  90% {
    opacity: 1;
  }
  100% {
    transform: translateX(100%);
    opacity: 0;
  }
}

.left {
  display: flex;
  align-items: center;
}

.icon-btn {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 36px;
  height: 36px;
  border: 1px solid rgba(72, 160, 255, 0.25);
  border-radius: 10px;
  background: rgba(12, 20, 36, 0.75);
  backdrop-filter: blur(12px);
  color: rgba(230, 240, 255, 0.9);
  cursor: pointer;
  transition: border-color 0.2s, background 0.2s;
}

.is-immersive .icon-btn {
  box-shadow: 0 4px 16px rgba(0, 0, 0, 0.35);
}

.icon-btn:hover {
  border-color: rgba(94, 200, 255, 0.5);
  color: #5ec8ff;
}

.icon-btn .el-icon {
  font-size: 18px;
}

.title-wrap {
  display: flex;
  align-items: center;
  gap: 10px;
}

.title-wrap--cockpit {
  margin-left: 4px;
}

.title {
  font-size: 16px;
  font-weight: 600;
  color: #fff;
}

.title-wrap--cockpit .title {
  font-size: 15px;
  font-weight: 600;
  color: rgba(240, 248, 255, 0.95);
  letter-spacing: 0.5px;
}

.title-badge {
  font-size: 10px;
  font-weight: 600;
  padding: 2px 8px;
  border-radius: 6px;
  color: #5ec8ff;
  background: rgba(25, 137, 250, 0.15);
  border: 1px solid rgba(72, 160, 255, 0.35);
}

/* 驾驶舱右上角状态条 */
.status-cluster {
  display: flex;
  align-items: center;
  gap: 0;
  min-height: 40px;
  padding: 4px 8px 4px 10px;
  border-radius: 12px;
  background: linear-gradient(
    135deg,
    rgba(14, 24, 44, 0.94) 0%,
    rgba(8, 14, 28, 0.92) 100%
  );
  border: 1px solid rgba(72, 160, 255, 0.38);
  backdrop-filter: blur(20px);
  box-shadow:
    0 6px 20px rgba(0, 0, 0, 0.4),
    inset 0 1px 0 rgba(255, 255, 255, 0.07);
}

.status-cluster__time {
  display: flex;
  align-items: center;
  gap: 10px;
  padding-right: 2px;
}

.status-cluster__live {
  flex-shrink: 0;
  width: 7px;
  height: 7px;
  border-radius: 50%;
  background: #3dffa8;
  box-shadow: 0 0 8px rgba(61, 255, 168, 0.65);
  animation: live-pulse 2s ease-in-out infinite;
}

@keyframes live-pulse {
  0%,
  100% {
    opacity: 1;
    transform: scale(1);
  }
  50% {
    opacity: 0.55;
    transform: scale(0.88);
  }
}

.status-cluster__time-core {
  display: flex;
  flex-direction: column;
  justify-content: center;
  gap: 0;
  min-width: 96px;
}

.status-cluster__hms {
  display: block;
  margin: 0;
  padding: 0;
  font-family: ui-monospace, 'Cascadia Mono', 'Consolas', 'SF Mono', monospace;
  font-size: 15px;
  font-weight: 700;
  font-variant-numeric: tabular-nums;
  letter-spacing: 0.12em;
  line-height: 1.15;
  color: #eef8ff;
  text-shadow: 0 0 14px rgba(94, 200, 255, 0.28);
}

.status-cluster__meta {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  font-size: 11px;
  line-height: 1.3;
  color: rgba(150, 175, 200, 0.82);
}

.status-cluster__week {
  color: rgba(94, 200, 255, 0.9);
  font-weight: 500;
}

.status-cluster__meta-sep {
  opacity: 0.45;
}

.status-cluster__date {
  font-variant-numeric: tabular-nums;
}

.status-cluster__divider {
  align-self: center;
  width: 1px;
  height: 28px;
  margin: 0 8px;
  flex-shrink: 0;
  background: linear-gradient(
    180deg,
    transparent 0%,
    rgba(72, 160, 255, 0.45) 35%,
    rgba(72, 160, 255, 0.45) 65%,
    transparent 100%
  );
}

.status-cluster__user {
  display: inline-flex;
  align-items: center;
  gap: 10px;
  padding: 2px 6px 2px 2px;
  margin: -2px 0;
  border: none;
  border-radius: 10px;
  background: transparent;
  cursor: pointer;
  color: inherit;
  font: inherit;
  transition: background 0.2s;
}

.status-cluster__user:hover {
  background: rgba(72, 160, 255, 0.14);
}

.status-cluster__avatar-wrap {
  position: relative;
  flex-shrink: 0;
  padding: 2px;
  border-radius: 50%;
  background: linear-gradient(145deg, rgba(94, 200, 255, 0.55), rgba(25, 137, 250, 0.25));
}

.status-cluster__avatar {
  background: linear-gradient(145deg, #1a9bff 0%, #0a5fad 100%);
  color: #fff;
  font-size: 14px;
  font-weight: 700;
  border: 1px solid rgba(255, 255, 255, 0.25);
}

.status-cluster__online {
  position: absolute;
  right: 0;
  bottom: 0;
  width: 9px;
  height: 9px;
  border-radius: 50%;
  background: #3dffa8;
  border: 2px solid rgba(12, 20, 36, 0.95);
  box-shadow: 0 0 6px rgba(61, 255, 168, 0.5);
}

.status-cluster__user-text {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  gap: 0;
  min-width: 0;
  max-width: 100px;
}

@media (max-width: 900px) {
  .status-cluster__user-text,
  .status-cluster__role {
    display: none;
  }
}

.status-cluster__name {
  font-size: 13px;
  font-weight: 600;
  color: rgba(238, 246, 255, 0.96);
  line-height: 1.25;
  max-width: 100%;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.status-cluster__role {
  font-size: 10px;
  color: rgba(150, 175, 200, 0.72);
  letter-spacing: 0.2px;
}

.status-cluster__arrow {
  flex-shrink: 0;
  font-size: 12px;
  color: rgba(150, 175, 200, 0.65);
  margin-left: 2px;
  transition: color 0.2s, transform 0.2s;
}

.status-cluster__user:hover .status-cluster__arrow {
  color: #5ec8ff;
  transform: translateY(1px);
}

/* 普通内页右侧 */
.right {
  display: flex;
  align-items: center;
  gap: 12px;
}

.time-plain {
  color: rgba(200, 220, 240, 0.75);
  font-family: ui-monospace, 'Cascadia Code', monospace;
  font-size: 12px;
}

.user-chip {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  padding: 4px 10px 4px 4px;
  border: 1px solid rgba(255, 255, 255, 0.08);
  border-radius: 20px;
  background: rgba(255, 255, 255, 0.04);
  cursor: pointer;
  color: #fff;
  font: inherit;
}

.user-chip__avatar {
  background: linear-gradient(135deg, #1989fa, #00e5ff);
  font-size: 12px;
}

.user-chip__name {
  font-size: 13px;
}
</style>
