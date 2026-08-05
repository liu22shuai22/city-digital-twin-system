<template>
  <div
    class="panel-drag"
    @touchstart.passive="emit('touchstart', $event)"
    @touchmove="emit('touchmove', $event)"
    @touchend="emit('touchend', $event)"
    @mousedown="emit('mousedown', $event)"
    @click="emit('tap', $event)"
  >
    <span class="drag-bar" />
    <div class="snap-dots" :aria-label="ariaLabel">
      <button
        v-for="snap in snaps"
        :key="snap"
        type="button"
        class="snap-dot"
        :class="{ active: panelSnap === snap }"
        :aria-label="snapLabels[snap]"
        @click.stop="emit('snap', snap, $event)"
      />
    </div>
    <span class="drag-hint-text">{{ hint }}</span>
  </div>
</template>

<script setup lang="ts">
import type { PanelSnap } from '@/composables/useBottomPanel'

const snaps: PanelSnap[] = ['collapsed', 'half', 'full']

const snapLabels: Record<PanelSnap, string> = {
  collapsed: '收起',
  half: '半屏',
  full: '全屏',
}

withDefaults(
  defineProps<{
    panelSnap: PanelSnap
    hint?: string
    ariaLabel?: string
  }>(),
  {
    hint: '拖动调节 · 双击全屏',
    ariaLabel: '面板高度',
  }
)

const emit = defineEmits<{
  touchstart: [e: TouchEvent]
  touchmove: [e: TouchEvent]
  touchend: [e: TouchEvent]
  mousedown: [e: MouseEvent]
  tap: [e: MouseEvent]
  snap: [snap: PanelSnap, e: MouseEvent]
}>()
</script>

<style scoped>
.panel-drag {
  flex-shrink: 0;
  display: flex;
  flex-direction: column;
  align-items: center;
  padding: 10px 0 8px;
  cursor: grab;
  user-select: none;
  touch-action: none;
}

.panel-drag:active {
  cursor: grabbing;
}

.drag-bar {
  width: 40px;
  height: 4px;
  background: #dcdee0;
  border-radius: 2px;
}

.snap-dots {
  display: flex;
  gap: 8px;
  margin-top: 8px;
}

.snap-dot {
  width: 8px;
  height: 8px;
  padding: 0;
  border: none;
  border-radius: 50%;
  background: #ebedf0;
  cursor: pointer;
  transition: background 0.2s, transform 0.2s;
}

.snap-dot.active {
  background: #1989fa;
  transform: scale(1.25);
}

.drag-hint-text {
  font-size: 10px;
  color: #c8c9cc;
  margin-top: 4px;
}
</style>
