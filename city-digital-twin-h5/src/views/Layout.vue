<template>
  <div class="layout">
    <router-view />
    <AppTabbar />
  </div>
</template>

<script setup lang="ts">
import AppTabbar from '@/components/AppTabbar.vue'
</script>

<style scoped>
.layout {
  width: 100%;
  height: 100vh;
  display: flex;
  flex-direction: column;
}
</style>
