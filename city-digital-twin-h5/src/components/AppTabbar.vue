<template>
  <nav class="app-tabbar norem" role="navigation" aria-label="主导航">
    <router-link
      v-for="tab in tabs"
      :key="tab.path"
      :to="tab.path"
      replace
      class="tab-item"
      :class="{ active: isActive(tab.path) }"
    >
      <span class="tab-indicator" aria-hidden="true" />
      <van-icon
        class="tab-icon"
        :class="{ 'is-active': isActive(tab.path) }"
        :name="iconName(tab)"
      />
      <span class="tab-label">{{ tab.label }}</span>
    </router-link>
  </nav>
</template>

<script setup lang="ts">
import { useRoute } from 'vue-router'

const route = useRoute()

/** 仅使用 Vant 内置存在的图标名（无 home 实心，附近用 wap-home） */
const tabs = [
  { path: '/home', label: '附近', icon: 'home-o', iconActive: 'wap-home' },
  { path: '/life-circle', label: '生活圈', icon: 'location-o', iconActive: 'location' },
  { path: '/photo', label: '随手拍', icon: 'photo-o', iconActive: 'photo' },
  { path: '/feedback', label: '提建议', icon: 'comment-o', iconActive: 'comment' },
  { path: '/profile', label: '我的', icon: 'user-o', iconActive: 'user' },
] as const

const isActive = (path: string) => {
  const p = route.path
  if (path === '/home') return p === '/home' || p === '/'
  return p === path || p.startsWith(`${path}/`)
}

const iconName = (tab: (typeof tabs)[number]) =>
  isActive(tab.path) ? tab.iconActive : tab.icon
</script>

<style scoped>
.app-tabbar {
  position: fixed;
  left: 0;
  right: 0;
  bottom: 0;
  z-index: 500;
  display: flex;
  align-items: stretch;
  height: calc(50px + env(safe-area-inset-bottom, 0px));
  padding-bottom: env(safe-area-inset-bottom, 0px);
  background: #fff;
  box-shadow: 0 -2px 16px rgba(15, 35, 80, 0.07);
}

.tab-item {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 2px;
  padding: 4px 2px 2px;
  text-decoration: none;
  color: #969799;
  position: relative;
  -webkit-tap-highlight-color: transparent;
  transition: color 0.2s ease;
}

.tab-item:active {
  background: rgba(0, 0, 0, 0.03);
}

.tab-indicator {
  position: absolute;
  top: 0;
  left: 50%;
  width: 0;
  height: 3px;
  border-radius: 0 0 3px 3px;
  background: linear-gradient(90deg, #1989fa, #5eb3ff);
  transform: translateX(-50%);
  transition:
    width 0.25s cubic-bezier(0.22, 1, 0.36, 1),
    opacity 0.2s ease;
  opacity: 0;
}

.tab-item.active .tab-indicator {
  width: 28px;
  opacity: 1;
}

.tab-icon {
  font-size: 22px;
  line-height: 1;
  color: #c8c9cc !important;
  transition: color 0.2s ease, transform 0.2s ease;
}

.tab-icon.is-active {
  color: #1989fa !important;
  transform: scale(1.05);
}

.tab-label {
  font-size: 11px;
  line-height: 1.2;
  font-weight: 500;
  letter-spacing: 0.02em;
  transition: color 0.2s ease, font-weight 0.2s ease;
}

.tab-item.active .tab-label {
  color: #323233;
  font-weight: 600;
}
</style>
