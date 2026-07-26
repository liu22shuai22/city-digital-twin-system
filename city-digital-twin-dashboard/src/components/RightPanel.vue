<template>
  <aside class="cockpit-panel right-panel">
    <div class="panel-glow" aria-hidden="true" />
    <div class="panel-edge-glow" aria-hidden="true" />
    <button type="button" class="mini-refresh-btn" :class="{ spinning: saving }" title="刷新方案" @click="saveScheme">
      <el-icon><Refresh /></el-icon>
    </button>
    <el-tabs v-model="activeTab" class="panel-tabs">
      <el-tab-pane label="方案推演" name="simulation">
        <div class="tab-scroll">
          <div class="step-indicator">
            <div
              v-for="(step, index) in steps"
              :key="step.id"
              class="step-item"
              :class="{
                active: currentStep >= index,
                completed: currentStep > index,
              }"
            >
              <div class="step-bubble">
                <div class="step-inner" />
              </div>
              <div class="step-label">{{ step.label }}</div>
              <div v-if="index < steps.length - 1" class="step-line" :class="{ active: currentStep > index }" />
            </div>
          </div>

          <div class="field-block">
            <label class="field-label">当前方案</label>
            <el-select
              v-model="currentSchemeId"
              placeholder="选择推演方案"
              class="scheme-select"
              size="default"
              :loading="scenariosLoading"
              @change="onSchemeChange"
            >
              <el-option
                v-for="s in scenarios"
                :key="s.id"
                :label="s.name"
                :value="s.id"
              />
            </el-select>
          </div>

          <div class="field-block">
            <label class="field-label">干预工具</label>
            <div class="tools-grid">
              <button
                v-for="tool in tools"
                :key="tool.id"
                type="button"
                class="tool-btn"
                :class="{ active: activeTool === tool.id }"
                @click="useTool(tool)"
              >
                <div class="tool-icon-wrap">
                  <el-icon><component :is="tool.icon" /></el-icon>
                </div>
                <span class="tool-label">{{ tool.label }}</span>
              </button>
            </div>
          </div>

          <div class="field-block field-block--metrics">
            <label class="field-label">效果预览</label>
            <div class="metrics-dashboard">
              <div class="metric-main">
                <div class="metric-main-header">活力提升</div>
                <div class="metric-main-value">
                  <span class="value-prefix">+</span>
                  <span class="value-number">{{ animatedVitality }}</span>
                  <span class="value-unit">%</span>
                </div>
                <div class="metric-progress">
                  <div class="progress-track">
                    <div class="progress-fill primary" :style="{ width: `${Math.min(parseFloat(animatedVitality) * 10, 100)}%` }" />
                  </div>
                </div>
              </div>
              <!-- 微型雷达图 - 多维决策仪表盘 -->
              <div class="mini-radar">
                <svg class="radar-svg" viewBox="0 0 120 120">
                  <!-- 背景五边形网格 -->
                  <polygon
                    class="radar-grid"
                    :points="getRadarPoints(40)"
                    fill="none"
                    stroke="rgba(0, 180, 255, 0.08)"
                    stroke-width="1"
                  />
                  <polygon
                    class="radar-grid"
                    :points="getRadarPoints(60)"
                    fill="none"
                    stroke="rgba(0, 180, 255, 0.06)"
                    stroke-width="1"
                  />
                  <polygon
                    class="radar-grid"
                    :points="getRadarPoints(80)"
                    fill="none"
                    stroke="rgba(0, 180, 255, 0.04)"
                    stroke-width="1"
                  />
                  <!-- 中心十字线 -->
                  <line x1="60" y1="60" x2="60" y2="20" stroke="rgba(0, 180, 255, 0.06)" stroke-width="1" />
                  <line x1="60" y1="60" x2="100" y2="88" stroke="rgba(0, 180, 255, 0.06)" stroke-width="1" />
                  <line x1="60" y1="60" x2="20" y2="88" stroke="rgba(0, 180, 255, 0.06)" stroke-width="1" />
                  <line x1="60" y1="60" x2="25" y2="45" stroke="rgba(0, 180, 255, 0.06)" stroke-width="1" />
                  <line x1="60" y1="60" x2="95" y2="45" stroke="rgba(0, 180, 255, 0.06)" stroke-width="1" />
                  <!-- 雷达数据区域 -->
                  <polygon
                    class="radar-area"
                    :points="getRadarDataPoints()"
                    fill="rgba(0, 180, 255, 0.15)"
                    stroke="rgba(0, 180, 255, 0.5)"
                    stroke-width="1.5"
                  />
                  <!-- 数据点 -->
                  <circle
                    v-for="(point, i) in getRadarDataPointPositions()"
                    :key="i"
                    :cx="point.x"
                    :cy="point.y"
                    r="3"
                    fill="#00B4D8"
                    class="radar-dot"
                  />
                </svg>
                <div class="radar-labels">
                  <span class="radar-label" style="top: 8px; left: 50%; transform: translateX(-50%)">绿化</span>
                  <span class="radar-label" style="top: 38px; right: 2px">通行</span>
                  <span class="radar-label" style="bottom: 12px; right: 6px">设施</span>
                  <span class="radar-label" style="bottom: 12px; left: 6px">安全</span>
                </div>
              </div>
              <div class="metric-secondary-row">
                <div class="metric-secondary">
                  <span class="secondary-label">绿视提升</span>
                  <div class="secondary-value-wrap">
                    <span class="secondary-value green">+{{ animatedGreen }}%</span>
                  </div>
                  <div class="secondary-progress">
                    <div class="progress-track tiny">
                      <div class="progress-fill green" :style="{ width: `${Math.min(parseFloat(animatedGreen) * 10, 100)}%` }" />
                    </div>
                  </div>
                </div>
                <div class="metric-secondary">
                  <span class="secondary-label">影响点数</span>
                  <div class="secondary-value-wrap">
                    <span class="secondary-value cyan">{{ animatedCount }}</span>
                  </div>
                  <div class="secondary-progress">
                    <div class="progress-track tiny">
                      <div class="progress-fill cyan" :style="{ width: `${Math.min(parseInt(animatedCount) / 5 * 20, 100)}%` }" />
                    </div>
                  </div>
                </div>
              </div>
            </div>
          </div>
        </div>
      </el-tab-pane>

      <el-tab-pane label="反馈工单" name="feedback">
        <div class="tab-scroll tab-scroll--feedback" v-loading="feedbackLoading">
          <div class="feedback-list">
            <article
              v-for="item in feedbacks"
              :key="item.id"
              class="feedback-item"
            >
              <div class="fb-header">
                <span class="fb-user">{{ item.user }}</span>
                <span class="fb-time">{{ item.time }}</span>
              </div>
              <p class="fb-content">{{ item.content }}</p>
              <div class="fb-footer">
                <el-tag
                  size="small"
                  :type="item.statusType"
                  effect="dark"
                >
                  {{ item.status }}
                </el-tag>
                <el-button
                  v-if="item.statusRaw === 'open'"
                  size="small"
                  type="primary"
                  link
                  @click="goToFeedback"
                >
                  处理
                </el-button>
              </div>
            </article>
            <p v-if="!feedbackLoading && feedbacks.length === 0" class="empty-tip">暂无工单</p>
          </div>
          <el-button type="primary" link class="view-all" @click="goToFeedback">
            查看全部工单 →
          </el-button>
        </div>
      </el-tab-pane>
    </el-tabs>
  </aside>
</template>

<script setup lang="ts">
import { ref, watch, onBeforeUnmount, computed } from 'vue'
import { useRouter } from 'vue-router'
import { PictureRounded, Guide, Place, Van, Refresh } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { stompClient } from '@/api/websocket'
import {
  getFeedbacks,
  getSimulationScenarios,
  getSimulationScenarioDetail,
  getSafetyScore,
} from '@/api/admin'
import type { ScenarioRow, SimulationResult } from '@/api/types'
import {
  SIM_TOOL_ACTION,
  feedbackStatusLabel,
  formatFeedbackTime,
} from '@/utils/mapData'

const emit = defineEmits<{
  simulate: [payload: { toolId: string; toolLabel: string; actionType: string; scenarioId: number }]
}>()

const router = useRouter()

const activeTab = ref('simulation')
const currentSchemeId = ref<number | null>(null)
const activeTool = ref<string | null>(null)
const scenarios = ref<ScenarioRow[]>([])
const scenariosLoading = ref(false)
const saving = ref(false)

const tools = [
  { id: 'tree', label: '种植行道树', icon: PictureRounded },
  { id: 'sidewalk', label: '拓宽人行道', icon: Guide },
  { id: 'facility', label: '口袋公园', icon: Place },
  { id: 'traffic', label: '移除障碍', icon: Van },
]

const steps = [
  { id: 'select', label: '选择方案', desc: 'Step 1' },
  { id: 'tool', label: '选择工具', desc: 'Step 2' },
  { id: 'map', label: '地图操作', desc: 'Step 3' },
]

const simMetrics = ref({
  vitalityInc: 0,
  greenInc: 0,
  affectedCount: 0,
})

const animatedVitality = ref('0.0')
const animatedGreen = ref('0.0')
const animatedCount = ref('0')
const currentSafetyScore = ref(0.5)

const currentStep = computed(() => {
  if (simMetrics.value.affectedCount > 0) return 2
  if (activeTool.value != null) return 1
  if (currentSchemeId.value != null) return 0
  return -1
})

// 微型雷达图计算函数
// 雷达图有4个维度：绿化(0)、通行(1)、设施(2)、安全(3)
// 中心点 (60, 60)，半径可调整
const RADAR_CENTER = 60
const RADAR_MAX_RADIUS = 45

// 4个维度的角度（从顶部开始，顺时针）
// 绿化: -90°, 通行: 18°, 设施: 126°, 安全: 198°
const RADAR_ANGLES = [-90, 18, 126, 198]

const getRadarPoints = (radius: number) => {
  return RADAR_ANGLES.map((angle) => {
    const rad = (angle * Math.PI) / 180
    const x = RADAR_CENTER + radius * Math.cos(rad)
    const y = RADAR_CENTER + radius * Math.sin(rad)
    return `${x},${y}`
  }).join(' ')
}

// 根据当前数据计算雷达数据点位置
const getRadarDataPointPositions = () => {
  // 基于活力、绿视、影响点数计算各维度值（归一化到0-1）
  const greenFactor = Math.min(parseFloat(animatedGreen.value) / 30, 1) // 绿化维度
  const vitalityFactor = Math.min(parseFloat(animatedVitality.value) / 20, 1) // 通行维度（用活力模拟）
  const coverageFactor = Math.min(simMetrics.value.affectedCount / 20, 1) // 设施维度（用影响点模拟）
  const safetyFactor = currentSafetyScore.value // 安全维度：使用后端评估接口返回的动态评分

  const factors = [greenFactor, vitalityFactor, coverageFactor, safetyFactor]

  return RADAR_ANGLES.map((angle, i) => {
    const rad = (angle * Math.PI) / 180
    const radius = factors[i] * RADAR_MAX_RADIUS
    const x = RADAR_CENTER + radius * Math.cos(rad)
    const y = RADAR_CENTER + radius * Math.sin(rad)
    return { x, y }
  })
}

const getRadarDataPoints = () => {
  return getRadarDataPointPositions()
    .map((p) => `${p.x},${p.y}`)
    .join(' ')
}

const animateNumber = (target: { value: string }, newValue: number, decimals = 1) => {
  const startValue = parseFloat(target.value) || 0
  const endValue = newValue
  const duration = 600
  const startTime = performance.now()
  
  const animate = (currentTime: number) => {
    const elapsed = currentTime - startTime
    const progress = Math.min(elapsed / duration, 1)
    const eased = 1 - Math.pow(1 - progress, 3)
    const current = startValue + (endValue - startValue) * eased
    
    if (decimals > 0) {
      target.value = current.toFixed(decimals)
    } else {
      target.value = Math.round(current).toString()
    }
    
    if (progress < 1) {
      requestAnimationFrame(animate)
    }
  }
  
  requestAnimationFrame(animate)
}

const feedbackLoading = ref(false)
const feedbacks = ref<
  Array<{
    id: number
    user: string
    time: string
    content: string
    status: string
    statusRaw: string
    statusType: 'danger' | 'success' | 'info'
  }>
>([])

const loadScenarios = async () => {
  scenariosLoading.value = true
  try {
    const list = await getSimulationScenarios()
    scenarios.value = list || []
    if (scenarios.value.length && currentSchemeId.value == null) {
      const baseline = scenarios.value.find((s) => s.isBaseline === 1) || scenarios.value[0]
      currentSchemeId.value = baseline.id
      await loadSchemeDetail(baseline.id)
    }
  } catch {
    scenarios.value = []
  } finally {
    scenariosLoading.value = false
  }
}

const loadSchemeDetail = async (id: number) => {
  try {
    const detail = await getSimulationScenarioDetail(id)
    const features = detail.snapshotGeoJson?.features || []
    if (features.length) {
      const greens = features
        .map((f) => f.properties?.greenRatio)
        .filter((g): g is number => g != null)
      if (greens.length) {
        const avg = greens.reduce((a, b) => a + b, 0) / greens.length
        emitScenarioGreen(avg)
      }

      // 初始加载方案时，根据方案第一个点的位置获取安全性评分
      const firstFeature = features[0]
      if (firstFeature?.geometry && typeof firstFeature.geometry === 'object') {
        const geom = firstFeature.geometry as { coordinates?: [number, number] }
        if (geom.coordinates) {
          getSafetyScore(geom.coordinates[0], geom.coordinates[1]).then(res => {
            currentSafetyScore.value = res.score
          }).catch(() => {})
        }
      }
    }
    if (currentSchemeId.value != null) {
      stompClient.subscribeScenario(String(currentSchemeId.value))
    }
  } catch {
    /* 快照可能为空 */
  }
}

const emitScenarioGreen = (avgGreenRatio: number) => {
  // 由 MainDashboard 转发给 LeftPanel
  window.dispatchEvent(
    new CustomEvent('cockpit-scenario-green', { detail: { avgGreenRatio } })
  )
}

const onSchemeChange = (id: number) => {
  currentSchemeId.value = id
  simMetrics.value = { vitalityInc: 0, greenInc: 0, affectedCount: 0 }
  loadSchemeDetail(id)
}

const loadFeedbacks = async () => {
  feedbackLoading.value = true
  try {
    const res = await getFeedbacks({ page: 1, size: 5, status: 'open' })
    const rows = res.records || []
    feedbacks.value = rows.map((r) => ({
      id: r.id,
      user: r.userToken || `用户#${r.userId ?? r.id}`,
      time: formatFeedbackTime(r.createdAt),
      content: r.content,
      status: feedbackStatusLabel(r.status),
      statusRaw: r.status,
      statusType: r.status === 'open' ? 'danger' : r.status === 'reviewed' ? 'success' : 'info',
    }))
  } catch {
    feedbacks.value = []
  } finally {
    feedbackLoading.value = false
  }
}

let activated = false
let wsConnected = false

const ensureWs = () => {
  if (wsConnected) return
  wsConnected = true
  stompClient.connect()
  stompClient.onMessage((data) => {
    if (data?.features && Array.isArray(data.features)) {
      ElMessage.success('推演结果已通过 WebSocket 推送')
    }
  })
}

const activate = () => {
  if (activated) return
  activated = true
  loadScenarios()
}

watch(activeTab, (tab) => {
  if (tab === 'feedback' && feedbacks.value.length === 0 && !feedbackLoading.value) {
    loadFeedbacks()
  }
})

onBeforeUnmount(() => {
  if (wsConnected) stompClient.close()
})

const useTool = (tool: { id: string; label: string }) => {
  if (currentSchemeId.value == null) {
    ElMessage.warning('请先选择推演方案')
    return
  }
  const actionType = SIM_TOOL_ACTION[tool.id]
  if (!actionType) return

  activeTool.value = tool.id
  ensureWs()
  ElMessage.info('请在地图上点击目标位置')
  emit('simulate', {
    toolId: tool.id,
    toolLabel: tool.label,
    actionType,
    scenarioId: currentSchemeId.value,
  })
}

const applySimulationResult = async (result: SimulationResult, lng?: number, lat?: number) => {
  const points = result.affectedPoints || []
  let vitalityDelta = 0
  let greenDelta = 0
  for (const p of points) {
    vitalityDelta += (p.newVitalityScore ?? 0) - (p.oldVitalityScore ?? 0)
    greenDelta += ((p.newGreenRatio ?? 0) - (p.oldGreenRatio ?? 0)) * 100
  }
  const n = Math.max(1, points.length)
  simMetrics.value.affectedCount += result.affectedPointsCount ?? points.length
  simMetrics.value.vitalityInc += vitalityDelta / n
  simMetrics.value.greenInc += greenDelta / n
  
  animateNumber(animatedVitality, simMetrics.value.vitalityInc)
  animateNumber(animatedGreen, simMetrics.value.greenInc)
  animateNumber(animatedCount, simMetrics.value.affectedCount, 0)
  
  // 动态获取街道安全性评分
  if (lng != null && lat != null) {
    try {
      const safetyRes = await getSafetyScore(lng, lat)
      currentSafetyScore.value = safetyRes.score
    } catch (e) {
      console.error('获取安全性评分失败:', e)
      // 异常场景兜底：保持原有分值或设置一个默认中位值
      if (currentSafetyScore.value === 0.3) {
        currentSafetyScore.value = 0.5 
      }
    }
  }

  if (result.scenarioId) {
    stompClient.subscribeScenario(String(result.scenarioId))
  }
  ElMessage.success(result.message || '推演已应用')
}

const saveScheme = async () => {
  saving.value = true
  try {
    await loadScenarios()
    ElMessage.success('方案列表已刷新')
  } finally {
    saving.value = false
  }
}

const goToFeedback = () => {
  router.push('/feedbacks')
}

defineExpose({
  activate,
  getScenarioId: () => currentSchemeId.value,
  applySimulationResult,
  reloadFeedbacks: loadFeedbacks,
})
</script>

<style scoped>
.right-panel {
  height: 100%;
  padding: 0;
  position: relative;
}

.panel-glow {
  position: absolute;
  inset: 0;
  background: linear-gradient(180deg, rgba(0, 180, 255, 0.08) 0%, transparent 40%, rgba(61, 255, 168, 0.04) 100%);
  pointer-events: none;
  z-index: 1;
}

.panel-edge-glow {
  position: absolute;
  bottom: 0;
  left: 0;
  right: 0;
  height: 1px;
  background: linear-gradient(90deg, transparent 0%, #00E5FF 50%, transparent 100%);
  box-shadow: 0 0 12px 1px rgba(0, 229, 255, 0.6);
  pointer-events: none;
  z-index: 3;
}

.mini-refresh-btn {
  position: absolute;
  top: 12px;
  right: 12px;
  z-index: 10;
  width: 32px;
  height: 32px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: rgba(15, 23, 42, 0.85);
  backdrop-filter: blur(8px);
  border: 1px solid rgba(0, 180, 255, 0.25);
  border-radius: 50%;
  color: #00B4D8;
  cursor: pointer;
  transition: all 0.3s ease;
}

.mini-refresh-btn:hover {
  background: rgba(0, 180, 255, 0.15);
  border-color: rgba(0, 180, 255, 0.5);
  box-shadow: 0 0 16px rgba(0, 180, 255, 0.4);
  transform: scale(1.05);
}

.mini-refresh-btn.spinning .el-icon {
  animation: spin 1s linear infinite;
}

@keyframes spin {
  from { transform: rotate(0deg); }
  to { transform: rotate(360deg); }
}

.panel-tabs {
  height: 100%;
  display: flex;
  flex-direction: column;
  position: relative;
  z-index: 2;
}

.panel-tabs :deep(.el-tabs__header) {
  margin: 0;
  padding: 10px 16px 0;
  background: rgba(15, 23, 42, 0.6);
  backdrop-filter: blur(10px);
}

.panel-tabs :deep(.el-tabs__content) {
  flex: 1;
  min-height: 0;
}

.panel-tabs :deep(.el-tab-pane) {
  height: 100%;
}

.panel-tabs :deep(#pane-simulation) {
  display: flex;
  flex-direction: column;
  height: 100%;
}

.tab-scroll {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  padding: 14px 14px 8px;
}

.tab-scroll--feedback {
  padding-bottom: 14px;
}

.step-indicator {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 18px;
  padding: 14px 16px;
  background: rgba(15, 23, 42, 0.75);
  backdrop-filter: blur(10px);
  border-radius: 12px;
  border: 1px solid rgba(0, 180, 255, 0.12);
}

.step-item {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 6px;
  position: relative;
  flex: 1;
}

.step-bubble {
  position: relative;
  width: 28px;
  height: 28px;
  display: flex;
  align-items: center;
  justify-content: center;
  transition: all 0.3s ease;
}

.step-inner {
  width: 12px;
  height: 12px;
  border-radius: 50%;
  background: rgba(100, 116, 139, 0.4);
  border: 2px solid rgba(100, 116, 139, 0.3);
  transition: all 0.3s ease;
}

.step-item.active .step-inner {
  background: rgba(0, 180, 255, 0.3);
  border-color: #00B4D8;
  box-shadow: 0 0 16px rgba(0, 180, 255, 0.6), 0 0 24px rgba(0, 180, 255, 0.3);
  transform: scale(1.2);
  animation: stepHeartbeat 2s ease-in-out infinite;
}

.step-item.completed .step-inner {
  background: rgba(61, 255, 168, 0.3);
  border-color: #3dffa8;
  box-shadow: 0 0 12px rgba(61, 255, 168, 0.5);
}

/* 当前步骤心跳脉冲动画 */
@keyframes stepHeartbeat {
  0%, 100% {
    box-shadow: 0 0 12px rgba(0, 180, 255, 0.5), 0 0 20px rgba(0, 180, 255, 0.25);
    transform: scale(1.15);
  }
  15% {
    box-shadow: 0 0 18px rgba(0, 180, 255, 0.7), 0 0 30px rgba(0, 180, 255, 0.4);
    transform: scale(1.25);
  }
  30% {
    box-shadow: 0 0 12px rgba(0, 180, 255, 0.5), 0 0 20px rgba(0, 180, 255, 0.25);
    transform: scale(1.15);
  }
  45% {
    box-shadow: 0 0 16px rgba(0, 180, 255, 0.6), 0 0 26px rgba(0, 180, 255, 0.35);
    transform: scale(1.22);
  }
}

.step-label {
  font-size: 11px;
  font-weight: 500;
  color: rgba(150, 170, 190, 0.6);
  transition: color 0.3s;
  text-align: center;
}

.step-item.active .step-label {
  color: #00B4D8;
}

.step-item.completed .step-label {
  color: #3dffa8;
}

.step-line {
  position: absolute;
  top: 14px;
  left: calc(50% + 16px);
  width: calc(100% - 32px);
  height: 2px;
  background: rgba(100, 116, 139, 0.2);
  transition: all 0.3s;
}

.step-line.active {
  background: linear-gradient(90deg, #00B4D8, #3dffa8);
  box-shadow: 0 0 8px rgba(0, 180, 255, 0.5);
}

.field-block {
  margin-bottom: 20px;
}

.field-block--metrics {
  margin-bottom: 8px;
}

.field-label {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 13px;
  color: rgba(200, 220, 240, 0.9);
  margin-bottom: 10px;
  font-weight: 500;
}

.scheme-select {
  width: 100%;
}

.scheme-select :deep(.el-select__wrapper) {
  background: rgba(15, 23, 42, 0.75) !important;
  backdrop-filter: blur(10px) !important;
  border-radius: 12px !important;
  border: 1px solid rgba(0, 180, 255, 0.15) !important;
}

.tools-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 10px;
}

.tool-btn {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 8px;
  padding: 16px 12px;
  background: rgba(15, 23, 42, 0.75);
  backdrop-filter: blur(10px);
  border: 1px solid rgba(0, 180, 255, 0.15);
  border-radius: 12px;
  color: rgba(200, 220, 240, 0.85);
  font-size: 12px;
  cursor: pointer;
  transition: all 0.3s ease;
  position: relative;
  overflow: visible;
}

.tool-btn::before {
  content: '';
  position: absolute;
  inset: -2px;
  background: radial-gradient(circle at center, rgba(0, 180, 255, 0.3) 0%, transparent 70%);
  border-radius: 14px;
  opacity: 0;
  transform: scale(0.8);
  transition: all 0.4s ease;
  z-index: -1;
}

.tool-btn::after {
  content: '';
  position: absolute;
  inset: 0;
  background: linear-gradient(135deg, rgba(0, 180, 255, 0.15) 0%, transparent 50%);
  border-radius: 12px;
  opacity: 0;
  transition: opacity 0.3s;
}

.tool-btn:hover,
.tool-btn.active {
  border-color: rgba(0, 180, 255, 0.5);
  color: #00B4D8;
  transform: translateY(-4px) scale(1.05);
  box-shadow:
    0 12px 32px rgba(0, 180, 255, 0.25),
    0 0 20px rgba(0, 180, 255, 0.15);
}

.tool-btn:hover::before,
.tool-btn.active::before {
  opacity: 1;
  transform: scale(1);
}

.tool-btn:hover::after,
.tool-btn.active::after {
  opacity: 1;
}

.tool-icon-wrap {
  width: 44px;
  height: 44px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: rgba(0, 180, 255, 0.1);
  border-radius: 12px;
  transition: all 0.3s ease;
  position: relative;
  z-index: 1;
}

.tool-btn:hover .tool-icon-wrap,
.tool-btn.active .tool-icon-wrap {
  background: rgba(0, 180, 255, 0.25);
  box-shadow:
    0 0 20px rgba(0, 180, 255, 0.4),
    inset 0 0 12px rgba(0, 180, 255, 0.1);
  transform: scale(1.1);
}

.tool-btn .el-icon {
  font-size: 26px;
  transition: transform 0.3s;
}

.tool-btn:hover .el-icon {
  transform: scale(1.15);
}

.tool-label {
  font-weight: 500;
  position: relative;
  z-index: 1;
}

.metrics-dashboard {
  background: rgba(15, 23, 42, 0.75);
  backdrop-filter: blur(10px);
  border: 1px solid rgba(0, 180, 255, 0.12);
  border-radius: 14px;
  padding: 16px;
}

/* ============================================
   微型雷达图样式 - 多维决策仪表盘
   可通过修改 CSS 变量调整颜色和大小
   ============================================ */
.mini-radar {
  position: relative;
  width: 100%;
  height: 100px;
  margin: 8px 0 12px;
  display: flex;
  justify-content: center;
  align-items: center;
}

.radar-svg {
  width: 100px;
  height: 100px;
}

.radar-area {
  transition: all 0.6s ease;
}

.radar-dot {
  transition: all 0.4s ease;
}

.radar-dot:hover {
  r: 5;
  filter: drop-shadow(0 0 6px rgba(0, 180, 255, 0.8));
}

.radar-labels {
  position: absolute;
  inset: 0;
  pointer-events: none;
}

.radar-label {
  position: absolute;
  font-size: 9px;
  font-weight: 500;
  color: rgba(150, 170, 190, 0.6);
  text-transform: uppercase;
  letter-spacing: 0.3px;
}

.metric-main {
  margin-bottom: 14px;
  padding-bottom: 14px;
  border-bottom: 1px solid rgba(0, 180, 255, 0.08);
}

.metric-main-header {
  font-size: 11px;
  font-weight: 500;
  color: rgba(150, 170, 190, 0.7);
  margin-bottom: 6px;
  text-transform: uppercase;
  letter-spacing: 0.5px;
}

.metric-main-value {
  display: flex;
  align-items: baseline;
  gap: 2px;
  margin-bottom: 10px;
}

.value-prefix {
  font-size: 18px;
  font-weight: 600;
  color: #00B4D8;
}

.value-number {
  font-family: ui-monospace, 'DIN Alternate', monospace;
  font-size: 36px;
  font-weight: 700;
  color: #00B4D8;
  text-shadow: 0 0 20px rgba(0, 180, 255, 0.5);
  line-height: 1;
  transition: all 0.6s ease;
}

.value-unit {
  font-size: 14px;
  font-weight: 500;
  color: rgba(150, 170, 190, 0.6);
  margin-left: 2px;
}

.metric-progress {
  margin-top: 4px;
}

.progress-track {
  height: 6px;
  background: rgba(0, 180, 255, 0.1);
  border-radius: 3px;
  overflow: hidden;
}

.progress-track.tiny {
  height: 3px;
}

.progress-fill {
  height: 100%;
  border-radius: 3px;
  transition: width 0.6s ease;
}

.progress-fill.primary {
  background: linear-gradient(90deg, #00B4D8 0%, #22d3ee 50%, #3dffa8 100%);
  box-shadow: 0 0 10px rgba(0, 180, 255, 0.5);
}

.progress-fill.green {
  background: linear-gradient(90deg, rgba(61, 255, 168, 0.6) 0%, #3dffa8 100%);
  box-shadow: 0 0 8px rgba(61, 255, 168, 0.4);
}

.progress-fill.cyan {
  background: linear-gradient(90deg, rgba(0, 180, 255, 0.6) 0%, #00B4D8 100%);
  box-shadow: 0 0 8px rgba(0, 180, 255, 0.4);
}

.metric-secondary-row {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 12px;
}

.metric-secondary {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.secondary-label {
  font-size: 10px;
  color: rgba(150, 170, 190, 0.6);
  text-transform: uppercase;
  letter-spacing: 0.3px;
}

.secondary-value-wrap {
  display: flex;
  align-items: baseline;
  gap: 2px;
}

.secondary-value {
  font-family: ui-monospace, 'DIN Alternate', monospace;
  font-size: 18px;
  font-weight: 700;
  line-height: 1.2;
}

.secondary-value.green {
  color: #3dffa8;
  text-shadow: 0 0 12px rgba(61, 255, 168, 0.4);
}

.secondary-value.cyan {
  color: #00B4D8;
  text-shadow: 0 0 12px rgba(0, 180, 255, 0.4);
}

.secondary-progress {
  margin-top: 4px;
}

.feedback-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.feedback-item {
  background: rgba(15, 23, 42, 0.75);
  backdrop-filter: blur(10px);
  border: 1px solid rgba(0, 180, 255, 0.15);
  border-radius: 12px;
  padding: 14px;
}

.fb-header {
  display: flex;
  justify-content: space-between;
  margin-bottom: 6px;
}

.fb-user {
  font-size: 13px;
  font-weight: 600;
  color: #e8f0f8;
}

.fb-time {
  font-size: 11px;
  color: rgba(150, 170, 190, 0.7);
}

.fb-content {
  margin: 0 0 8px;
  font-size: 13px;
  line-height: 1.5;
  color: rgba(200, 215, 230, 0.9);
}

.fb-footer {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.empty-tip {
  text-align: center;
  color: rgba(150, 170, 190, 0.7);
  font-size: 13px;
  margin: 12px 0;
}

.view-all {
  display: block;
  width: 100%;
  margin-top: 8px;
  text-align: center;
}
</style>
