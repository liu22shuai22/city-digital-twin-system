<template>
  <transition name="fade">
    <div v-if="!isOnline" class="network-status-bar">
      <van-icon name="wifi-off" size="16" />
      <span class="status-text">网络连接已断开</span>
      <button class="retry-btn" @click="handleReconnect">
        重新连接
      </button>
    </div>
  </transition>
</template>

<script setup lang="ts">
import { ref, onMounted, onUnmounted } from 'vue'
import { showToast } from 'vant'

const isOnline = ref(navigator.onLine)

const handleOnline = () => {
  isOnline.value = true
  showToast('网络连接已恢复')
}

const handleOffline = () => {
  isOnline.value = false
}

const handleReconnect = () => {
  if (navigator.onLine) {
    handleOnline()
  } else {
    showToast('网络仍未恢复，请检查网络设置')
  }
}

onMounted(() => {
  window.addEventListener('online', handleOnline)
  window.addEventListener('offline', handleOffline)
})

onUnmounted(() => {
  window.removeEventListener('online', handleOnline)
  window.removeEventListener('offline', handleOffline)
})
</script>

<style scoped>
.network-status-bar {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  z-index: 9999;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  padding: 12px 16px;
  background: linear-gradient(135deg, #FF6B6B, #FF8E53);
  color: white;
  font-size: 14px;
  box-shadow: 0 2px 8px rgba(255, 107, 107, 0.3);
}

.status-text {
  flex: 1;
  text-align: center;
}

.retry-btn {
  padding: 6px 12px;
  background: rgba(255, 255, 255, 0.2);
  border: 1px solid rgba(255, 255, 255, 0.3);
  border-radius: 8px;
  color: white;
  font-size: 12px;
  cursor: pointer;
  transition: all 0.2s;
}

.retry-btn:hover {
  background: rgba(255, 255, 255, 0.3);
}

.fade-enter-active,
.fade-leave-active {
  transition: all 0.3s ease;
}

.fade-enter-from,
.fade-leave-to {
  opacity: 0;
  transform: translateY(-100%);
}
</style>