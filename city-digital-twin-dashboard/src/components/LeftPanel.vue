<template>
  <aside class="cockpit-panel left-panel">
    <div class="panel-glow" aria-hidden="true" />
    <div class="panel-edge-glow" aria-hidden="true" />
    <!-- 左侧边缘呼吸灯线 - 颜色跟随活力总分 -->
    <div class="left-edge-breath" :class="vitalityBreathClass" aria-hidden="true" />
    
    <div class="cockpit-panel__head">
      <div class="header-content">
        <h2 class="cockpit-panel__title">区域活力指数</h2>
        <button type="button" class="refresh-btn" :class="{ spinning: loading }" @click="handleRefresh">
          <el-icon><Refresh /></el-icon>
        </button>
      </div>
      <span class="cockpit-panel__sub" :class="{ 'is-loading': loading }">
        {{ loading ? '更新中' : hasData ? '视野内统计' : '暂无采样' }}
      </span>
    </div>

    <div class="cockpit-panel__body">
      <p v-if="!loading && !hasData" class="data-hint">
        <el-icon class="hint-icon"><InfoFilled /></el-icon>
        当前视野无道路活力数据，请点击地图上方「演示区域」或放大至街区级别
      </p>

      <div class="metrics-grid">
        <div
          v-for="item in metrics"
          :key="item.id"
          class="metric-card"
          :class="[`metric-card--${item.id}`, { 'is-empty': item.value === '—' }]"
        >
          <div class="card-inner">
            <div class="metric-ring">
              <svg class="ring-svg" viewBox="0 0 100 100">
                <!-- 背景环 -->
                <circle
                  v-if="item.percentage !== null"
                  class="ring-bg"
                  cx="50"
                  cy="50"
                  r="42"
                  fill="none"
                  stroke="rgba(0, 180, 255, 0.1)"
                  stroke-width="8"
                />
                <!-- 进度环 -->
                <circle
                  v-if="item.percentage !== null"
                  class="ring-progress"
                  :class="ringColorClass(item.percentage)"
                  cx="50"
                  cy="50"
                  r="42"
                  fill="none"
                  :stroke="ringColor(item.percentage)"
                  stroke-width="8"
                  stroke-linecap="round"
                  :stroke-dasharray="circumference"
                  :stroke-dashoffset="getStrokeOffset(item.percentage)"
                  transform="rotate(-90 50 50)"
                />
                <!-- 空状态环 - 带呼吸动画 -->
                <circle
                  v-else
                  class="ring-empty"
                  cx="50"
                  cy="50"
                  r="42"
                  fill="none"
                  stroke="rgba(150, 170, 190, 0.25)"
                  stroke-width="8"
                  stroke-dasharray="4 6"
                />
              </svg>
              <div class="ring-content">
                <template v-if="item.percentage !== null">
                  <span class="ring-value">{{ item.value }}</span>
                  <span class="ring-unit">{{ item.unit }}</span>
                </template>
                <template v-else>
                  <span class="ring-placeholder">---</span>
                  <span class="ring-hint">采集中</span>
                </template>
              </div>
            </div>
            <div class="metric-info">
              <div class="metric-icon-wrap">
                <el-icon><component :is="item.icon" /></el-icon>
              </div>
              <span class="metric-label">{{ item.title }}</span>
            </div>
            <span v-if="item.level" class="metric-level" :class="`level--${item.level}`">
              {{ item.levelText }}
            </span>
          </div>
        </div>
      </div>

      <div class="chart-block">
        <div class="cockpit-section-title">
          <span class="section-title">活力分布</span>
          <span class="chart-period">{{ roadCount > 0 ? `${roadCount} 条道路` : '道路分段' }}</span>
        </div>
        <div v-if="hasChartData" class="chart-bars">
          <div v-for="(h, i) in trendBars" :key="i" class="bar-col">
            <el-tooltip :content="`${trendLabels[i]}: ${Math.round(h)}分`" placement="top" :show-after="200">
              <div class="bar-track">
                <div
                  class="bar-fill"
                  :style="{ height: h + '%' }"
                />
              </div>
            </el-tooltip>
            <span class="bar-label">{{ trendLabels[i] }}</span>
          </div>
        </div>
        <div v-else class="chart-empty">
          <el-icon class="empty-icon"><TrendCharts /></el-icon>
          <span>暂无分布数据</span>
        </div>
      </div>
    </div>
  </aside>
</template>

<script setup lang="ts">
import { computed, ref, markRaw } from 'vue'
import { DataAnalysis, MapLocation, Odometer, DataLine, Refresh, InfoFilled, TrendCharts } from '@element-plus/icons-vue'
import { getFairnessReport, getVitalityMap } from '@/api/admin'
import type { MapBounds } from '@/api/types'
import {
  normalizeVitalityScore,
  vitalityLevel,
  vitalityLevelLabel,
} from '@/utils/mapData'

export interface MetricItem {
  id: string
  title: string
  value: string
  unit: string
  percentage: number | null
  icon: typeof DataAnalysis
  level?: 'low' | 'mid' | 'high' | null
  levelText?: string
}

const emit = defineEmits<{ highlight: [item: MetricItem] }>()

const loading = ref(false)
const roadCount = ref(0)
const hasChartData = ref(false)

const circumference = 2 * Math.PI * 42

const metrics = ref<MetricItem[]>([
  { id: 'vitality', title: '区域活力总分', value: '—', unit: '分', percentage: null, icon: markRaw(DataAnalysis) },
  { id: 'green', title: '平均绿视率', value: '—', unit: '%', percentage: null, icon: markRaw(MapLocation) },
  { id: 'gini', title: '设施公平性', value: '—', unit: '基尼', percentage: null, icon: markRaw(Odometer) },
  { id: 'coverage', title: '生活圈覆盖', value: '—', unit: '%', percentage: null, icon: markRaw(DataLine) },
])

const trendBars = ref([8, 8, 8, 8, 8, 8])
const trendLabels = ref(['凌水', '软件园', '七贤岭', '学府', '河口', '黄浦路'])

const hasData = computed(() => metrics.value.some((m) => m.value !== '—'))

// 活力呼吸灯颜色 - 根据活力总分动态变化
const vitalityBreathClass = computed(() => {
  const vitalityMetric = metrics.value.find(m => m.id === 'vitality')
  const pct = vitalityMetric?.percentage
  if (pct === null || pct === undefined) return 'breath-neutral'
  if (pct <= 40) return 'breath-low'
  if (pct <= 70) return 'breath-mid'
  return 'breath-high'
})

let loadSeq = 0

const setMetric = (
  id: string,
  value: string,
  extra?: { level?: 'low' | 'mid' | 'high' | null; levelText?: string; percentage?: number }
) => {
  const row = metrics.value.find((m) => m.id === id)
  if (row) {
    row.value = value
    row.level = extra?.level ?? null
    row.levelText = extra?.levelText
    row.percentage = extra?.percentage ?? null
  }
}

const getStrokeOffset = (percentage: number) => {
  return circumference - (percentage / 100) * circumference
}

const ringColor = (percentage: number) => {
  if (percentage <= 40) return '#64748B'
  if (percentage <= 70) return '#FBBF24'
  return '#00B4D8'
}

const ringColorClass = (percentage: number) => {
  if (percentage <= 40) return 'ring-progress--low'
  if (percentage <= 70) return 'ring-progress--mid'
  return 'ring-progress--high'
}

const loadMetrics = async (bounds: MapBounds) => {
  const seq = ++loadSeq
  loading.value = true
  try {
    const vitalityList = await getVitalityMap(bounds)
    if (seq !== loadSeq) return

    const scores = vitalityList
      .map((v) => v.vitalityScore)
      .filter((s): s is number => s != null && !Number.isNaN(s))
      .map(normalizeVitalityScore)

    roadCount.value = scores.length

    if (scores.length > 0) {
      const avg = scores.reduce((a, b) => a + b, 0) / scores.length
      setMetric('vitality', avg.toFixed(1), {
        level: vitalityLevel(avg),
        levelText: vitalityLevelLabel(avg),
        percentage: avg,
      })

      const sorted = [...scores].sort((a, b) => a - b)
      const chunk = Math.max(1, Math.ceil(sorted.length / 6))
      const bars: number[] = []
      for (let i = 0; i < 6; i++) {
        const slice = sorted.slice(i * chunk, (i + 1) * chunk)
        const mean = slice.length ? slice.reduce((a, b) => a + b, 0) / slice.length : avg
        bars.push(Math.min(100, Math.max(8, mean)))
      }
      trendBars.value = bars
      hasChartData.value = true
    } else {
      setMetric('vitality', '—', { percentage: undefined })
      trendBars.value = [8, 8, 8, 8, 8, 8]
      hasChartData.value = false
      roadCount.value = 0
    }

    try {
      const fairness = await getFairnessReport('park')
      if (seq !== loadSeq) return
      if (fairness.giniCoefficient != null) {
        const giniPct = Math.min(100, fairness.giniCoefficient * 100)
        setMetric('gini', fairness.giniCoefficient.toFixed(2), { percentage: giniPct })
      }
      if (fairness.blindSpotRatio != null) {
        const coverage = Math.max(0, Math.min(100, (1 - fairness.blindSpotRatio) * 100))
        setMetric('coverage', coverage.toFixed(1), { percentage: coverage })
      }
    } catch {
      /* 公平性报告可能尚未生成 */
    }
  } catch {
    if (seq === loadSeq) {
      setMetric('vitality', '—', { percentage: undefined })
      hasChartData.value = false
    }
  } finally {
    if (seq === loadSeq) loading.value = false
  }
}

const applyScenarioMetrics = (avgGreenRatio?: number) => {
  if (avgGreenRatio != null && !Number.isNaN(avgGreenRatio)) {
    const pct = avgGreenRatio <= 1 ? avgGreenRatio * 100 : avgGreenRatio
    setMetric('green', pct.toFixed(1), { percentage: pct })
  }
}

const handleRefresh = () => {
  // 刷新功能，可连接地图边界重新加载
}

defineExpose({ loadMetrics, applyScenarioMetrics })
</script>

<style scoped>
.left-panel {
  height: 100%;
  position: relative;
  background: rgba(15, 23, 42, 0.8);
  backdrop-filter: blur(12px);
  border-radius: 16px;
  border: 1px solid rgba(0, 180, 255, 0.15);
  overflow: hidden;
}

.panel-glow {
  position: absolute;
  bottom: 0;
  left: 0;
  right: 0;
  height: 60%;
  background: linear-gradient(180deg, transparent 0%, rgba(0, 180, 255, 0.05) 100%);
  pointer-events: none;
}

.panel-edge-glow {
  position: absolute;
  top: 0;
  right: 0;
  bottom: 0;
  width: 1px;
  background: linear-gradient(180deg, transparent 0%, #00E5FF 50%, transparent 100%);
  box-shadow: 0 0 12px 1px rgba(0, 229, 255, 0.5);
  pointer-events: none;
}

/* ============================================
   左侧边缘呼吸灯线 - 颜色跟随活力状态
   使用方法: 颜色和速度可通过 CSS 变量调整
   ============================================ */
.left-edge-breath {
  position: absolute;
  left: 0;
  top: 0;
  bottom: 0;
  width: 2px;
  pointer-events: none;
  opacity: 0.7;
  transition: all 0.5s ease;
}

/* 默认中性色 - 无数据时 */
.left-edge-breath.breath-neutral {
  background: linear-gradient(180deg, transparent 0%, rgba(150, 170, 190, 0.6) 50%, transparent 100%);
  animation: edgeBreathNeutral 3s ease-in-out infinite;
}

/* 低活力 - 灰色/蓝灰色 */
.left-edge-breath.breath-low {
  background: linear-gradient(180deg, transparent 0%, rgba(100, 116, 139, 0.8) 50%, transparent 100%);
  animation: edgeBreathLow 2.5s ease-in-out infinite;
}

/* 中活力 - 琥珀色 */
.left-edge-breath.breath-mid {
  background: linear-gradient(180deg, transparent 0%, rgba(251, 191, 36, 0.9) 50%, transparent 100%);
  animation: edgeBreathMid 2s ease-in-out infinite;
}

/* 高活力 - 青蓝色 */
.left-edge-breath.breath-high {
  background: linear-gradient(180deg, transparent 0%, rgba(0, 180, 255, 0.9) 50%, transparent 100%);
  animation: edgeBreathHigh 1.8s ease-in-out infinite;
}

/* 呼吸灯关键帧 - 可调整 speed 调整节奏感 */
@keyframes edgeBreathNeutral {
  0%, 100% { opacity: 0.3; box-shadow: 0 0 8px rgba(150, 170, 190, 0.3); }
  50% { opacity: 0.6; box-shadow: 0 0 16px rgba(150, 170, 190, 0.5); }
}

@keyframes edgeBreathLow {
  0%, 100% { opacity: 0.35; box-shadow: 0 0 10px rgba(100, 116, 139, 0.4); }
  50% { opacity: 0.7; box-shadow: 0 0 20px rgba(100, 116, 139, 0.6); }
}

@keyframes edgeBreathMid {
  0%, 100% { opacity: 0.4; box-shadow: 0 0 12px rgba(251, 191, 36, 0.5); }
  50% { opacity: 0.8; box-shadow: 0 0 24px rgba(251, 191, 36, 0.7); }
}

@keyframes edgeBreathHigh {
  0%, 100% { opacity: 0.45; box-shadow: 0 0 14px rgba(0, 180, 255, 0.5); }
  50% { opacity: 0.9; box-shadow: 0 0 28px rgba(0, 180, 255, 0.8); }
}

.cockpit-panel__head {
  padding: 16px 20px;
  border-bottom: 1px solid rgba(0, 180, 255, 0.1);
}

.header-content {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 6px;
}

.cockpit-panel__title {
  font-size: 16px;
  font-weight: 700;
  background: linear-gradient(135deg, #00B4D8 0%, #93C5FD 100%);
  -webkit-background-clip: text;
  -webkit-text-fill-color: transparent;
  background-clip: text;
  margin: 0;
}

.refresh-btn {
  width: 32px;
  height: 32px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: rgba(0, 180, 255, 0.1);
  border: 1px solid rgba(0, 180, 255, 0.2);
  border-radius: 8px;
  color: #00B4D8;
  cursor: pointer;
  transition: all 0.3s ease;
}

.refresh-btn:hover {
  background: rgba(0, 180, 255, 0.2);
  box-shadow: 0 0 15px rgba(0, 180, 255, 0.3);
}

.refresh-btn.spinning .el-icon {
  animation: spin 1s linear infinite;
}

@keyframes spin {
  from { transform: rotate(0deg); }
  to { transform: rotate(360deg); }
}

.cockpit-panel__sub {
  font-size: 12px;
  color: rgba(180, 200, 220, 0.7);
}

.cockpit-panel__sub.is-loading {
  color: #00B4D8;
  animation: pulse-sub 1.2s ease-in-out infinite;
}

@keyframes pulse-sub {
  50% { opacity: 0.5; }
}

.cockpit-panel__body {
  padding: 16px 16px 20px;
}

.data-hint {
  display: flex;
  align-items: flex-start;
  gap: 10px;
  padding: 12px 14px;
  background: rgba(251, 191, 36, 0.1);
  border: 1px solid rgba(251, 191, 36, 0.25);
  border-radius: 10px;
  font-size: 12px;
  line-height: 1.5;
  color: rgba(251, 191, 36, 0.9);
  margin: 0 0 16px;
}

.hint-icon {
  flex-shrink: 0;
  margin-top: 1px;
}

/* 指标网格 */
.metrics-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 12px;
  margin-bottom: 20px;
}

.metric-card {
  background: rgba(10, 18, 35, 0.8);
  backdrop-filter: blur(8px);
  border: 1px solid rgba(0, 180, 255, 0.12);
  border-radius: 12px;
  padding: 14px;
  position: relative;
  overflow: hidden;
  transition: all 0.3s ease;
}

.metric-card:hover {
  border-color: rgba(0, 180, 255, 0.3);
  box-shadow: 0 0 20px rgba(0, 180, 255, 0.15);
}

.metric-card.is-empty {
  opacity: 0.5;
}

.card-inner {
  display: flex;
  flex-direction: column;
  align-items: center;
}

/* 环形进度条 */
.metric-ring {
  position: relative;
  width: 72px;
  height: 72px;
  margin-bottom: 10px;
}

.ring-svg {
  width: 100%;
  height: 100%;
  transform: rotate(-90deg);
}

.ring-progress {
  transition: stroke-dashoffset 0.8s ease;
}

.ring-empty {
  opacity: 0.6;
  animation: ringBreath 3s ease-in-out infinite;
}

/* 空状态环呼吸动画 - 暗示后台工作 */
@keyframes ringBreath {
  0%, 100% { opacity: 0.25; stroke-width: 8; }
  50% { opacity: 0.5; stroke-width: 9; }
}

.ring-hint {
  font-size: 9px;
  font-weight: 500;
  color: rgba(150, 170, 190, 0.45);
  letter-spacing: 0.3px;
  text-transform: uppercase;
}

.ring-empty-icon {
  font-size: 16px;
  color: rgba(150, 170, 190, 0.4);
  margin-bottom: 2px;
}

.ring-placeholder {
  font-size: 12px;
  font-weight: 500;
  color: rgba(150, 170, 190, 0.5);
  font-variant-numeric: tabular-nums;
}

.ring-progress--low {
  filter: drop-shadow(0 0 6px rgba(100, 116, 139, 0.6));
}

.ring-progress--mid {
  filter: drop-shadow(0 0 6px rgba(251, 191, 36, 0.6));
}

.ring-progress--high {
  filter: drop-shadow(0 0 6px rgba(0, 180, 255, 0.6));
}

.ring-content {
  position: absolute;
  inset: 0;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
}

.ring-value {
  font-size: 16px;
  font-weight: 700;
  color: rgba(220, 230, 240, 0.95);
  font-variant-numeric: tabular-nums;
}

.ring-unit {
  font-size: 10px;
  color: rgba(150, 170, 190, 0.7);
}

.metric-info {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 4px;
}

.metric-icon-wrap {
  width: 24px;
  height: 24px;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 6px;
  font-size: 12px;
}

.metric-card--vitality .metric-icon-wrap {
  background: rgba(0, 180, 255, 0.15);
  color: #00B4D8;
}

.metric-card--green .metric-icon-wrap {
  background: rgba(34, 197, 94, 0.15);
  color: #22C55E;
}

.metric-card--gini .metric-icon-wrap {
  background: rgba(251, 191, 36, 0.15);
  color: #FBBF24;
}

.metric-card--coverage .metric-icon-wrap {
  background: rgba(147, 197, 253, 0.15);
  color: #93C5FD;
}

.metric-label {
  font-size: 11px;
  color: rgba(180, 200, 220, 0.85);
  text-align: center;
}

.metric-level {
  position: absolute;
  top: 8px;
  right: 8px;
  font-size: 9px;
  font-weight: 600;
  padding: 2px 6px;
  border-radius: 4px;
}

.level--low {
  color: #94A3B8;
  background: rgba(100, 116, 139, 0.2);
}

.level--mid {
  color: #FBBF24;
  background: rgba(251, 191, 36, 0.15);
}

.level--high {
  color: #22C55E;
  background: rgba(34, 197, 94, 0.15);
}

/* 图表区域 */
.chart-block {
  padding-top: 16px;
  margin-top: 8px;
  border-top: 1px solid rgba(0, 180, 255, 0.1);
}

.cockpit-section-title {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 14px;
}

.section-title {
  font-size: 13px;
  font-weight: 600;
  color: rgba(220, 230, 240, 0.9);
}

.chart-period {
  font-size: 11px;
  color: rgba(150, 170, 190, 0.65);
}

.chart-bars {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 8px;
  height: 120px;
  padding-top: 20px;
}

.bar-col {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  height: 100%;
  min-width: 0;
  position: relative;
}

.bar-value {
  position: absolute;
  top: 0;
  font-size: 10px;
  color: rgba(180, 200, 220, 0.7);
  font-variant-numeric: tabular-nums;
}

.bar-track {
  width: 100%;
  max-width: 24px;
  height: calc(100% - 24px);
  background: rgba(0, 180, 255, 0.08);
  border-radius: 4px;
  overflow: hidden;
  display: flex;
  align-items: flex-end;
}

.bar-fill {
  width: 100%;
  border-radius: 4px;
  transition: height 0.5s ease;
  min-height: 4px;
}

.bar-fill {
  width: 100%;
  border-radius: 4px;
  transition: height 0.5s ease, background 0.3s ease;
  min-height: 4px;
  background: linear-gradient(180deg, #FBBF24 0%, #A855F7 50%, rgba(168, 85, 247, 0.3) 100%);
  box-shadow: 0 0 8px rgba(251, 191, 36, 0.3);
}

.bar-fill:hover {
  filter: brightness(1.15);
  box-shadow: 0 0 12px rgba(251, 191, 36, 0.5);
}

.bar-label {
  margin-top: 6px;
  font-size: 10px;
  color: rgba(150, 170, 190, 0.65);
}

.chart-empty {
  height: 100px;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 8px;
  background: rgba(10, 18, 35, 0.5);
  border: 1px dashed rgba(0, 180, 255, 0.15);
  border-radius: 10px;
  font-size: 12px;
  color: rgba(150, 170, 190, 0.5);
}

.empty-icon {
  font-size: 24px;
  color: rgba(100, 116, 139, 0.5);
}
</style>