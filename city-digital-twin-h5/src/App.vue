<template>
  <div class="app-root">
    <NetworkStatus />
    <router-view v-slot="{ Component }">
      <transition name="page" mode="out-in">
        <component :is="Component" :key="route.fullPath" />
      </transition>
    </router-view>
    <AiAssistant v-if="showAssistant" />
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, onUnmounted, watch } from 'vue'
import { useRoute } from 'vue-router'
import AiAssistant from '@/components/AiAssistant.vue'
import NetworkStatus from '@/components/NetworkStatus.vue'
import { provideLocationStore } from '@/composables/useLocationStore'
import { connectFeedbackNotification, disconnectFeedbackNotification } from '@/utils/feedbackNotification'
import { hasAuthToken } from '@/utils/token'

provideLocationStore()

const route = useRoute()
const showAssistant = computed(
  () => !['/login', '/register'].includes(route.path)
)

onMounted(() => {
  if (hasAuthToken()) {
    connectFeedbackNotification()
  }
})

watch(() => hasAuthToken(), (loggedIn) => {
  if (loggedIn) {
    connectFeedbackNotification()
  } else {
    disconnectFeedbackNotification()
  }
})

onUnmounted(() => {
  disconnectFeedbackNotification()
})
</script>

<style>
.page-enter-active,
.page-leave-active {
  transition: all 0.35s ease-out;
}

.page-enter-from {
  opacity: 0;
  transform: translateX(20px);
}

.page-leave-to {
  opacity: 0;
  transform: translateX(-20px);
}

.page-enter-active.home-enter,
.page-leave-active.home-leave {
  transition: all 0.25s ease-out;
}

.page-enter-from.home-enter {
  opacity: 0;
  transform: scale(0.98) translateY(10px);
}

.page-leave-to.home-leave {
  opacity: 0;
  transform: scale(1.02) translateY(-10px);
}
</style>