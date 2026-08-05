<template>
  <div class="empty-block">
    <van-empty image="search" :description="description">
      <p class="empty-tip">
        <slot name="tip">{{ tip }}</slot>
      </p>
      <van-button
        v-if="primaryLabel"
        round
        type="primary"
        block
        class="empty-action-btn"
        @click="emit('primary')"
      >
        {{ primaryLabel }}
      </van-button>
      <van-button
        v-if="secondaryLabel"
        round
        type="primary"
        block
        class="empty-action-btn"
        @click="emit('secondary')"
      >
        {{ secondaryLabel }}
      </van-button>
    </van-empty>
  </div>
</template>

<script setup lang="ts">
withDefaults(
  defineProps<{
    description?: string
    tip?: string
    primaryLabel?: string
    secondaryLabel?: string
  }>(),
  {
    description: '本位置暂无分析数据',
    tip: '',
    primaryLabel: '',
    secondaryLabel: '',
  }
)

const emit = defineEmits<{
  primary: []
  secondary: []
}>()
</script>

<style scoped>
.empty-block {
  padding: 24px 0;
}

.empty-tip {
  font-size: 13px;
  color: #969799;
  line-height: 1.55;
  margin: 0 0 14px;
  text-align: center;
}

.empty-action-btn + .empty-action-btn {
  margin-top: 10px;
}
</style>
