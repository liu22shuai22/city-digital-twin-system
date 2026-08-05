<template>
  <div class="hero-block" :class="levelClass">
    <div class="score-gauge">
      <svg viewBox="0 0 100 100" class="gauge-svg" aria-hidden="true">
        <circle class="gauge-track" cx="50" cy="50" r="42" />
        <circle
          class="gauge-progress"
          cx="50"
          cy="50"
          r="42"
          :style="{ strokeDashoffset: gaugeOffset }"
        />
      </svg>
      <div class="gauge-center">
        <span class="gauge-num">{{ displayScore }}</span>
        <span class="gauge-label">活力分</span>
      </div>
    </div>
    <div class="hero-side">
      <span v-if="levelText" class="level-pill">{{ levelText }}</span>
      <p v-if="greenLabel" class="green-line">
        <van-icon name="flower-o" />
        {{ greenLabel }}
      </p>
      <div v-if="greenPercent != null" class="green-bar">
        <div class="green-fill" :style="{ width: greenPercent + '%' }" />
      </div>
      <p v-if="suggestion" class="hero-quote">{{ suggestion }}</p>
    </div>
  </div>
</template>

<script setup lang="ts">
defineProps<{
  displayScore: number
  gaugeOffset: number
  levelClass: string
  levelText: string
  greenLabel?: string
  greenPercent?: number | null
  suggestion?: string
}>()
</script>

<style scoped>
.hero-block {
  display: flex;
  gap: 14px;
  padding: 14px;
  margin-bottom: 12px;
  border-radius: 16px;
  background: linear-gradient(135deg, #ecf5ff 0%, #f8fbff 100%);
}

.hero-block.level-high {
  background: linear-gradient(135deg, #e8f8ef 0%, #f4fcf7 100%);
}

.hero-block.level-mid {
  background: linear-gradient(135deg, #fff7e8 0%, #fffcf5 100%);
}

.hero-block.level-low {
  background: linear-gradient(135deg, #f2f3f5 0%, #fafafa 100%);
}

.score-gauge {
  position: relative;
  width: 96px;
  height: 96px;
  flex-shrink: 0;
}

.gauge-svg {
  width: 100%;
  height: 100%;
  transform: rotate(-90deg);
}

.gauge-track {
  fill: none;
  stroke: rgba(0, 0, 0, 0.06);
  stroke-width: 8;
}

.gauge-progress {
  fill: none;
  stroke: #1989fa;
  stroke-width: 8;
  stroke-linecap: round;
  stroke-dasharray: 263.89;
  transition: stroke-dashoffset 0.6s ease;
}

.hero-block.level-high .gauge-progress {
  stroke: #07c160;
}

.hero-block.level-mid .gauge-progress {
  stroke: #ed6a0c;
}

.hero-block.level-low .gauge-progress {
  stroke: #969799;
}

.gauge-center {
  position: absolute;
  inset: 0;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
}

.gauge-num {
  font-size: 28px;
  font-weight: 800;
  line-height: 1;
  color: #323233;
}

.gauge-label {
  font-size: 11px;
  color: #969799;
  margin-top: 2px;
}

.hero-side {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.level-pill {
  align-self: flex-start;
  font-size: 12px;
  font-weight: 600;
  color: #323233;
  padding: 3px 10px;
  background: rgba(255, 255, 255, 0.75);
  border-radius: 10px;
}

.green-line {
  margin: 0;
  font-size: 13px;
  color: #07c160;
  display: flex;
  align-items: center;
  gap: 4px;
  font-weight: 500;
}

.green-bar {
  height: 4px;
  background: rgba(7, 193, 96, 0.15);
  border-radius: 2px;
  overflow: hidden;
}

.green-fill {
  height: 100%;
  background: #07c160;
  border-radius: 2px;
  transition: width 0.5s ease;
}

.hero-quote {
  margin: 4px 0 0;
  font-size: 13px;
  line-height: 1.45;
  color: #646566;
}
</style>
