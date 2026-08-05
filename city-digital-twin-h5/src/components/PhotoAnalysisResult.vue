<template>
  <div class="result-card">
    <div class="result-photo-wrap">
      <img v-if="selectedImage" :src="selectedImage" alt="" class="result-photo" />
      <div
        v-if="success && result.comfortScore != null"
        class="result-photo-mask"
        :class="getScoreLevel(result.comfortScore)"
      />
    </div>

    <div v-if="success && result.comfortScore != null" class="result-body">
      <div class="score-dial-wrap">
        <div
          class="score-dial"
          :class="getScoreLevel(result.comfortScore)"
          :style="{ '--score': result.comfortScore }"
        >
          <span class="dial-num">{{ result.comfortScore }}</span>
          <span class="dial-label">舒适度</span>
        </div>
        <div class="score-meta">
          <span class="score-level-tag" :class="getScoreLevel(result.comfortScore)">
            {{ getScoreLevelText(result.comfortScore) }}
          </span>
          <p class="score-quote">{{ result.evaluation || '暂无评价' }}</p>
        </div>
      </div>

      <div class="metric-grid">
        <div v-for="m in metricItems" :key="m.key" class="metric-cell">
          <van-icon :name="m.icon" size="16" :color="m.color" />
          <span class="metric-cell-val">{{ m.value }}%</span>
          <span class="metric-cell-label">{{ m.label }}</span>
          <div class="metric-cell-bar">
            <div class="metric-cell-fill" :class="m.barClass" :style="{ width: `${m.value}%` }" />
          </div>
        </div>
      </div>

      <div class="result-btns">
        <van-button round plain hairline block @click="$emit('reset')">再拍一张</van-button>
        <van-button round type="primary" block @click="$emit('go-history')">查看全部街拍</van-button>
      </div>
    </div>

    <div v-else class="result-failed">
      <van-icon name="warning-o" size="40" color="#ff976a" />
      <p class="failed-title">分析未成功</p>
      <p class="failed-desc">{{ result.evaluation || '图片无法分析，请重新拍摄室外街景' }}</p>
      <div class="result-btns">
        <van-button round type="primary" block @click="$emit('reset')">重新拍摄</van-button>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import type { StreetPhotoUploadResult } from '@/api/types'
import { getScoreLevel, getScoreLevelText } from '@/utils/scoreLevel'

defineProps<{
  selectedImage: string
  result: StreetPhotoUploadResult
  success: boolean
  metricItems: Array<{
    key: string
    label: string
    icon: string
    color: string
    barClass: string
    value: number
  }>
}>()

defineEmits<{
  reset: []
  'go-history': []
}>()
</script>

<style scoped>
.result-card {
  --blue: #1989fa;
  --green: #07c160;
  --orange: #ff976a;
  --red: #ee0a24;
  border-radius: 16px;
  overflow: hidden;
  background: #fff;
  box-shadow: 0 4px 24px rgba(15, 35, 80, 0.12);
}

.result-photo-wrap {
  position: relative;
  aspect-ratio: 16 / 10;
  background: #323233;
}

.result-photo {
  width: 100%;
  height: 100%;
  object-fit: cover;
  display: block;
}

.result-photo-mask {
  position: absolute;
  inset: 0;
  background: linear-gradient(180deg, transparent 40%, rgba(0, 0, 0, 0.35) 100%);
}

.result-photo-mask.high {
  background: linear-gradient(180deg, transparent 40%, rgba(7, 193, 96, 0.4) 100%);
}

.result-failed {
  padding: 28px 20px 24px;
  text-align: center;
}

.failed-title {
  margin: 12px 0 8px;
  font-size: 18px;
  font-weight: 700;
  color: #323233;
}

.failed-desc {
  margin: 0 0 20px;
  font-size: 14px;
  line-height: 1.6;
  color: #646566;
}

.result-body {
  padding: 16px;
}

.score-dial-wrap {
  display: flex;
  align-items: center;
  gap: 16px;
  margin-bottom: 16px;
}

.score-dial {
  --score: 0;
  width: 84px;
  height: 84px;
  border-radius: 50%;
  flex-shrink: 0;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  background:
    radial-gradient(circle at center, #fff 58%, transparent 59%),
    conic-gradient(var(--dial-color) calc(var(--score) * 3.6deg), #eef1f5 0);
}

.score-dial.high { --dial-color: var(--green); }
.score-dial.medium { --dial-color: var(--orange); }
.score-dial.low { --dial-color: var(--orange); }
.score-dial.critical { --dial-color: var(--red); }

.dial-num {
  font-size: 28px;
  font-weight: 800;
  color: #323233;
  line-height: 1;
}

.dial-label {
  font-size: 10px;
  color: #969799;
  margin-top: 2px;
}

.score-level-tag {
  display: inline-block;
  padding: 4px 12px;
  border-radius: 12px;
  font-size: 14px;
  font-weight: 700;
  margin-bottom: 6px;
}

.score-level-tag.high { background: #e8f8ef; color: #07c160; }
.score-level-tag.medium { background: #fff3e8; color: #e67e22; }
.score-level-tag.low { background: #fff8e6; color: #f5a623; }
.score-level-tag.critical { background: #ffeaea; color: var(--red); }

.score-quote {
  font-size: 13px;
  color: #646566;
  line-height: 1.55;
}

.metric-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 8px;
  margin-bottom: 16px;
}

.metric-cell {
  padding: 10px 8px;
  border-radius: 12px;
  background: #f7f8fa;
  text-align: center;
}

.metric-cell-val {
  display: block;
  font-size: 18px;
  font-weight: 700;
  color: #323233;
  margin: 4px 0 2px;
}

.metric-cell-label {
  font-size: 10px;
  color: #969799;
}

.metric-cell-bar {
  height: 3px;
  border-radius: 2px;
  background: #ebedf0;
  margin-top: 8px;
  overflow: hidden;
}

.metric-cell-fill {
  height: 100%;
  border-radius: 2px;
  transition: width 0.6s cubic-bezier(0.22, 1, 0.36, 1);
}

.metric-cell-fill.green { background: var(--green); }
.metric-cell-fill.blue { background: var(--blue); }
.metric-cell-fill.orange { background: var(--orange); }

.result-btns {
  display: flex;
  flex-direction: column;
  gap: 10px;
}
</style>
