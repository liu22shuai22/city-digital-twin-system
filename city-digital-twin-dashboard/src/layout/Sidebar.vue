<template>
  <div class="sidebar-container" :class="{ 'is-collapse': collapse }">
    <div class="logo">
      <el-icon class="logo-icon"><DataLine /></el-icon>
      <span class="logo-title" v-show="!collapse">孪生管理</span>
    </div>
    
    <el-menu
      :default-active="activeMenu"
      class="el-menu-vertical"
      :collapse="collapse"
      background-color="#001529"
      text-color="#a6b7c9"
      active-text-color="#00e5ff"
      router
    >
      <el-menu-item index="/dashboard">
        <el-icon><Odometer /></el-icon>
        <template #title>驾驶舱大屏</template>
      </el-menu-item>
      
      <el-menu-item index="/feedbacks">
        <el-icon><ChatLineSquare /></el-icon>
        <template #title>反馈工单管理</template>
      </el-menu-item>
      
      <el-menu-item index="/config">
        <el-icon><Setting /></el-icon>
        <template #title>系统配置管理</template>
      </el-menu-item>
      
      <el-menu-item index="/data-import">
        <el-icon><Upload /></el-icon>
        <template #title>数据导入管理</template>
      </el-menu-item>
      
      <el-menu-item index="/logs">
        <el-icon><Document /></el-icon>
        <template #title>操作日志</template>
      </el-menu-item>
    </el-menu>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { useRoute } from 'vue-router'
import { 
  Odometer, ChatLineSquare, Setting, Upload, Document, DataLine 
} from '@element-plus/icons-vue'

defineProps({
  collapse: {
    type: Boolean,
    default: false
  }
})

const route = useRoute()
const activeMenu = computed(() => {
  return route.path
})
</script>

<style scoped>
.sidebar-container {
  width: 210px;
  height: 100vh;
  background-color: #001529;
  transition: width 0.3s;
  display: flex;
  flex-direction: column;
  border-right: 1px solid rgba(255,255,255,0.05);
}

.sidebar-container.is-collapse {
  width: 64px;
}

.logo {
  height: 60px;
  display: flex;
  align-items: center;
  justify-content: center;
  background-color: #002140;
  color: #fff;
  overflow: hidden;
}

.logo-icon {
  font-size: 24px;
  color: #00e5ff;
}

.logo-title {
  margin-left: 10px;
  font-size: 18px;
  font-weight: bold;
  white-space: nowrap;
  letter-spacing: 1px;
}

.el-menu-vertical {
  border-right: none;
  flex: 1;
}

:deep(.el-menu-item.is-active) {
  background-color: rgba(0, 229, 255, 0.1) !important;
  border-right: 3px solid #00e5ff;
}
</style>
