<template>
  <article class="feedback-card-v2" @click="$emit('click')">
    <van-image
      v-if="imageUrl"
      width="56"
      height="56"
      fit="cover"
      radius="8"
      class="fb-thumb"
      :src="resolveMediaUrl(imageUrl)"
    />
    <div class="fb-body">
      <div class="fb-head">
        <span class="fb-type-tag">{{ type }}</span>
        <span class="status-chip" :class="statusClass">
          {{ statusLabel }}
        </span>
      </div>
      <p class="fb-preview">{{ content }}</p>
      <p v-if="address" class="fb-address">
        <van-icon name="location-o" size="12" />
        {{ address }}
      </p>
      <div v-if="showAdoptTip" class="fb-adopt-tip">
        <van-icon name="like" color="#07c160" />
        <span>感谢您的建议，我们已采纳！</span>
      </div>
      <div class="fb-foot">
        <span class="fb-time">
          <van-icon name="clock-o" size="12" />
          {{ timeText }}
        </span>
        <span class="fb-more">详情 <van-icon name="arrow" /></span>
      </div>
    </div>
  </article>
</template>

<script setup lang="ts">
import { resolveMediaUrl } from '@/utils/mediaUrl'

defineProps<{
  type: string
  statusLabel: string
  statusClass: string
  content: string
  address?: string
  imageUrl?: string
  showAdoptTip: boolean
  timeText: string
}>()

defineEmits<{
  click: []
}>()
</script>

<style scoped>
.feedback-card-v2 {
  display: flex;
  align-items: flex-start;
  gap: 12px;
  background: #fff;
  border-radius: 16px;
  padding: 14px;
  box-shadow: 0 2px 14px rgba(0, 0, 0, 0.05);
  border: 1px solid rgba(0, 0, 0, 0.02);
}

.feedback-card-v2:active {
  background: #fafafa;
}

.fb-thumb {
  flex-shrink: 0;
}

.fb-body {
  flex: 1;
  min-width: 0;
}

.fb-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 8px;
  margin-bottom: 8px;
}

.status-chip {
  flex-shrink: 0;
  font-size: 11px;
  padding: 2px 8px;
  border-radius: 10px;
  font-weight: 500;
  line-height: 1.4;
}

.chip-warning {
  background: #fffbe6;
  color: #faad14;
}

.chip-success {
  background: #e8f8ef;
  color: #07c160;
}

.chip-closed {
  background: #f5f5f5;
  color: #969799;
}

.fb-preview {
  font-size: 14px;
  color: #323233;
  line-height: 1.55;
  margin: 0 0 8px;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.fb-address {
  display: flex;
  align-items: center;
  gap: 4px;
  font-size: 12px;
  color: #969799;
  margin: 0 0 8px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.fb-adopt-tip {
  display: flex;
  align-items: center;
  gap: 6px;
  background: #f0fdf4;
  padding: 8px 12px;
  border-radius: 8px;
  margin-bottom: 12px;
  font-size: 12px;
  color: #166534;
  font-weight: 500;
}

.fb-foot {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 8px;
  padding-top: 10px;
  margin-top: 4px;
  border-top: 1px solid #f2f3f5;
}

.fb-type-tag {
  font-size: 11px;
  color: #1989fa;
  background: #ecf5ff;
  padding: 3px 8px;
  border-radius: 6px;
  font-weight: 600;
  line-height: 1.3;
}

.fb-time {
  display: flex;
  align-items: center;
  gap: 4px;
  font-size: 12px;
  color: #969799;
  min-width: 0;
}

.fb-more {
  font-size: 12px;
  color: #969799;
  display: flex;
  align-items: center;
  gap: 2px;
  flex-shrink: 0;
}
</style>
