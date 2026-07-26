<template>
  <div class="app-wrapper" :class="{ 'admin-shell': !isDashboard, 'cockpit-immersive': isDashboard }">
    <Sidebar v-if="!isDashboard" :collapse="isCollapse" />

    <div class="main-container" :class="{ 'is-collapse': isCollapse && !isDashboard, 'is-cockpit': isDashboard }">
      <Header
        v-model:collapse="isCollapse"
        :immersive="isDashboard"
        @open-menu="cockpitMenuOpen = true"
      />
      <div class="app-main" :class="{ 'no-padding': isDashboard }">
        <router-view v-slot="{ Component, route: childRoute }">
          <transition :name="routeTransition(childRoute)" mode="out-in">
            <component :is="Component" :key="childRoute.path" />
          </transition>
        </router-view>

        
      </div>
    </div>

    <el-drawer
      v-if="isDashboard"
      v-model="cockpitMenuOpen"
      direction="ltr"
      size="240px"
      class="cockpit-drawer"
      :show-close="true"
      title="功能导航"
    >
      <nav class="cockpit-nav">
        <router-link
          v-for="item in cockpitNavItems"
          :key="item.path"
          :to="item.path"
          class="cockpit-nav__item"
          @click="cockpitMenuOpen = false"
        >
          <el-icon><component :is="item.icon" /></el-icon>
          <span>{{ item.label }}</span>
        </router-link>
      </nav>
    </el-drawer>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, watch } from 'vue'
import { useRoute } from 'vue-router'
import {
  Odometer,
  ChatLineSquare,
  Setting,
  Upload,
  Document,
} from '@element-plus/icons-vue'
import Sidebar from './Sidebar.vue'
import Header from './Header.vue'

const isCollapse = ref(false)
const cockpitMenuOpen = ref(false)
const route = useRoute()

const isDashboard = computed(() => route.path === '/dashboard' || route.path === '/')

const isCockpitPath = (path: string) => path === '/dashboard' || path === '/'

const routeTransition = (childRoute: { path: string }) =>
  isCockpitPath(childRoute.path) || isCockpitPath(route.path) ? '' : 'fade-transform'

const cockpitNavItems = [
  { path: '/dashboard', label: '驾驶舱大屏', icon: Odometer },
  { path: '/feedbacks', label: '反馈工单管理', icon: ChatLineSquare },
  { path: '/config', label: '系统配置管理', icon: Setting },
  { path: '/data-import', label: '数据导入管理', icon: Upload },
  { path: '/logs', label: '操作日志', icon: Document },
]

watch(
  isDashboard,
  (onDashboard) => {
    if (onDashboard) {
      document.documentElement.classList.add('dark')
      cockpitMenuOpen.value = false
    } else {
      document.documentElement.classList.remove('dark')
    }
  },
  { immediate: true }
)
</script>

<style scoped>
.app-wrapper {
  display: flex;
  width: 100vw;
  height: 100vh;
  overflow: hidden;
  background-color: #0b0f19;
}

.cockpit-immersive.app-wrapper {
  background-color: #040810;
}

.admin-shell.app-wrapper {
  background-color: var(--admin-bg, #eef4fb);
}

.main-container {
  flex: 1;
  display: flex;
  flex-direction: column;
  overflow: hidden;
  transition: width 0.3s;
  min-width: 0;
}

.main-container.is-cockpit {
  width: 100%;
  position: relative;
  display: flex;
  flex-direction: column;
  min-height: 0;
}

.main-container.is-cockpit .app-main {
  flex: 1;
  min-height: 0;
}

.app-main {
  flex: 1;
  overflow-y: auto;
  overflow-x: hidden;
  position: relative;
  padding: 20px;
}

.app-main.no-padding {
  padding: 0;
  overflow: hidden;
}

.cockpit-nav {
  display: flex;
  flex-direction: column;
  gap: 4px;
  padding: 8px 4px;
}

.cockpit-nav__item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 12px 14px;
  border-radius: 10px;
  color: #3d4f63;
  text-decoration: none;
  font-size: 14px;
  transition: background 0.2s, color 0.2s;
}

.cockpit-nav__item:hover {
  background: #ecf5ff;
  color: #1989fa;
}

.cockpit-nav__item.router-link-active {
  background: #e8f4ff;
  color: #1989fa;
  font-weight: 600;
}

.fade-transform-leave-active,
.fade-transform-enter-active {
  transition: all 0.3s;
}

.fade-transform-enter-from {
  opacity: 0;
  transform: translateX(-30px);
}

.fade-transform-leave-to {
  opacity: 0;
  transform: translateX(30px);
}
</style>
