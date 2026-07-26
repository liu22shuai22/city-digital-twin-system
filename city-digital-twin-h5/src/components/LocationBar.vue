<template>
  <div class="location-bar" :class="variant">
    <div
      class="loc-card"
      :class="{
        'is-locating': locating,
        'is-analyzing': analyzing,
        'is-dragging': dragging,
      }"
    >
      <div class="loc-accent" aria-hidden="true" />

      <button
        type="button"
        class="loc-tap"
        :disabled="locating"
        aria-label="查看位置说明，点击重新定位"
        @click="$emit('relocate')"
      >
        <div class="loc-icon-wrap" aria-hidden="true">
          <van-loading v-if="locating" type="spinner" color="#fff" size="18px" />
          <van-icon v-else name="location" />
        </div>
        <div class="loc-body">
          <p class="loc-title">{{ title }}</p>
          <p class="loc-meta" :class="`meta-${metaLine.kind}`">
            <span v-if="metaLine.badge" class="meta-badge">{{ metaLine.badge }}</span>
            <span class="meta-text">{{ metaLine.text }}</span>
          </p>
        </div>
      </button>

      <div class="loc-actions">
        <button
          type="button"
          class="btn-primary"
          :class="{ spinning: locating }"
          :disabled="locating"
          aria-label="重新定位"
          @click.stop="$emit('relocate')"
        >
          <van-icon name="aim" />
        </button>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'

const props = defineProps<{
  title: string
  subtitle?: string
  variant?: 'inline' | 'float'
  locating?: boolean
  analyzing?: boolean
  dragging?: boolean
  rangeBadge?: string
  stats?: string
  /** @deprecated 保留兼容，已不再影响布局 */
  compact?: boolean
}>()

defineEmits<{
  (e: 'relocate'): void
}>()

const variant = computed(() => props.variant ?? 'inline')

const hintText = computed(() => {
  const parts = (props.subtitle || '')
    .split('·')
    .map((s) => s.trim())
    .filter(Boolean)
  if (parts.length <= 1) return parts[0] || ''
  return parts.slice(1).join(' · ')
})

/** 单行副文案：优先状态，其次范围+提示+统计 */
const metaLine = computed(() => {
  if (props.dragging) {
    return { kind: 'drag', badge: props.rangeBadge || '', text: '松开地图开始分析' }
  }
  if (props.locating) {
    return { kind: 'loc', badge: '', text: '正在获取当前位置…' }
  }
  if (props.analyzing) {
    return { kind: 'load', badge: props.rangeBadge || '', text: '分析活力与周边设施' }
  }
  const bits = [hintText.value, props.stats].filter(Boolean)
  return {
    kind: 'idle',
    badge: props.rangeBadge || '',
    text: bits.join(' · ') || '拖动地图选择分析中心',
  }
})
</script>

<style scoped>
.location-bar {
  flex-shrink: 0;
}

.location-bar.float {
  position: absolute;
  top: max(8px, env(safe-area-inset-top, 0px));
  left: 12px;
  right: 12px;
  z-index: 470;
  pointer-events: none;
  animation: bar-enter 0.42s cubic-bezier(0.22, 1, 0.36, 1);
}

@keyframes bar-enter {
  from {
    opacity: 0;
    transform: translateY(-8px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

.location-bar.float .loc-card {
  pointer-events: auto;
}

.location-bar.inline {
  padding: 8px 12px 4px;
}

.loc-card {
  position: relative;
  display: flex;
  align-items: stretch;
  gap: 8px;
  padding: 4px 4px 4px 4px;
  overflow: hidden;
  background: rgba(255, 255, 255, 0.96);
  backdrop-filter: blur(16px) saturate(1.2);
  -webkit-backdrop-filter: blur(16px) saturate(1.2);
  border-radius: 18px;
  border: 1px solid rgba(255, 255, 255, 0.92);
  box-shadow:
    0 8px 28px rgba(15, 40, 90, 0.11),
    0 1px 0 rgba(255, 255, 255, 0.9) inset;
  transition:
    box-shadow 0.28s ease,
    border-color 0.28s ease,
    transform 0.22s ease;
}

.loc-card.is-dragging {
  border-color: rgba(255, 151, 106, 0.4);
  box-shadow: 0 8px 32px rgba(255, 120, 60, 0.16);
}

.loc-card.is-demo .loc-accent {
  background: linear-gradient(90deg, #ff976a, #ffd21e);
}

.loc-card.is-demo .loc-icon-wrap {
  background: linear-gradient(150deg, #ff8f4d, #ffb84d);
  box-shadow: 0 4px 14px rgba(255, 151, 106, 0.32);
}

.loc-accent {
  position: absolute;
  top: 0;
  left: 16px;
  right: 16px;
  height: 2px;
  background: linear-gradient(90deg, #1989fa, #69c0ff);
  opacity: 0.9;
}

.loc-tap {
  flex: 1;
  min-width: 0;
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 8px 4px 8px 10px;
  border: none;
  background: transparent;
  text-align: left;
  cursor: pointer;
  border-radius: 14px;
  transition: background 0.15s;
}

.loc-tap:active:not(:disabled) {
  background: rgba(25, 137, 250, 0.06);
}

.loc-tap:disabled {
  cursor: default;
}

.loc-icon-wrap {
  width: 40px;
  height: 40px;
  border-radius: 12px;
  background: linear-gradient(150deg, #0a5fd4, #1989fa 45%, #5eb3ff);
  color: #fff;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 19px;
  flex-shrink: 0;
  box-shadow: 0 4px 14px rgba(25, 137, 250, 0.28);
  transition: transform 0.22s ease;
}

.loc-card.is-dragging .loc-icon-wrap {
  transform: scale(1.04) rotate(-3deg);
}

.loc-body {
  flex: 1;
  min-width: 0;
}

.loc-title {
  margin: 0;
  font-size: 15px;
  font-weight: 600;
  color: #1a1a1a;
  line-height: 1.3;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.loc-meta {
  margin: 3px 0 0;
  display: flex;
  align-items: center;
  gap: 5px;
  min-width: 0;
  font-size: 11px;
  line-height: 1.35;
}

.meta-badge {
  flex-shrink: 0;
  padding: 1px 6px;
  font-size: 10px;
  font-weight: 700;
  border-radius: 5px;
  letter-spacing: 0.03em;
}

.meta-idle .meta-badge {
  color: #1989fa;
  background: #ecf5ff;
}

.meta-drag .meta-badge,
.meta-load .meta-badge {
  color: #1989fa;
  background: #ecf5ff;
}

.meta-demo .meta-badge {
  color: #d48806;
  background: #fff7e6;
}

.meta-text {
  flex: 1;
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.meta-idle .meta-text {
  color: #969799;
}

.meta-drag .meta-text {
  color: #ed6a0c;
  font-weight: 500;
}

.meta-load .meta-text {
  color: #1989fa;
  font-weight: 500;
}

.meta-loc .meta-text {
  color: #969799;
}

.meta-demo .meta-text {
  color: #b88230;
}

.loc-actions {
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 8px 8px 8px 0;
  flex-shrink: 0;
}

.btn-ghost {
  height: 34px;
  padding: 0 12px;
  border: 1px solid #ebedf0;
  border-radius: 17px;
  background: #fff;
  color: #646566;
  font-size: 12px;
  font-weight: 600;
  cursor: pointer;
  transition:
    transform 0.15s,
    border-color 0.15s,
    color 0.15s,
    background 0.15s;
}

.btn-ghost.active {
  border-color: rgba(255, 151, 106, 0.45);
  color: #ed6a0c;
  background: #fff9f3;
}

.btn-ghost:active {
  transform: scale(0.96);
}

.btn-primary {
  width: 40px;
  height: 40px;
  border: none;
  border-radius: 50%;
  background: linear-gradient(145deg, #1989fa, #3aa1ff);
  color: #fff;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 20px;
  cursor: pointer;
  box-shadow: 0 4px 14px rgba(25, 137, 250, 0.38);
  transition: transform 0.15s, box-shadow 0.15s;
}

.btn-primary:active:not(:disabled) {
  transform: scale(0.94);
  box-shadow: 0 2px 8px rgba(25, 137, 250, 0.3);
}

.btn-primary:disabled {
  opacity: 0.55;
}

.btn-primary.spinning .van-icon {
  animation: spin 0.85s linear infinite;
}

@keyframes spin {
  to {
    transform: rotate(360deg);
  }
}
</style>
