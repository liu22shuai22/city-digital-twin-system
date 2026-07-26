<template>
  <div
    class="dashboard-stage bigscreen"
    :class="{
      'is-left-collapsed': !showLeft,
      'is-right-collapsed': !showRight,
    }"
  >
    <div class="bs-grid-bg" aria-hidden="true" />

    <!-- 顶部导航栏 -->
    <header class="bs-top-bar">
      <div class="top-bar-left">
        <div class="logo-wrap">
          <el-icon class="logo-icon"><Cpu /></el-icon>
          <span class="logo-text">数字孪生</span>
        </div>
      </div>
      <div class="top-bar-center">
        <span class="time-display">{{ currentTime }}</span>
      </div>
      <div class="top-bar-right">
        <el-dropdown trigger="click">
          <div class="user-avatar">
            <el-icon><User /></el-icon>
          </div>
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item>个人中心</el-dropdown-item>
              <el-dropdown-item>退出登录</el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>
      </div>
    </header>

    <aside class="panel-col panel-col--left">
      <button
        type="button"
        class="panel-fold panel-fold--left"
        :title="showLeft ? '收起左侧面板' : '展开左侧面板'"
        @click="showLeft = !showLeft"
      >
        <el-icon><component :is="showLeft ? DArrowLeft : DArrowRight" /></el-icon>
      </button>
      <LeftPanel v-show="showLeft" ref="leftRef" class="cockpit-dock" @highlight="handleHighlight" />
    </aside>

    <main class="map-col">
      <span class="bs-frame bs-frame--tl" aria-hidden="true" />
      <span class="bs-frame bs-frame--tr" aria-hidden="true" />
      <span class="bs-frame bs-frame--bl" aria-hidden="true" />
      <span class="bs-frame bs-frame--br" aria-hidden="true" />

      <!-- 顶部控制栏 -->
      <div class="map-control-bar">
        <div class="control-buttons">
          <button type="button" class="control-btn" :class="{ active: activeControl === 'demo' }" @click="activeControl = 'demo'">
            <el-icon><MapLocation /></el-icon>
            <span>演示区域</span>
          </button>
          <button type="button" class="control-btn" :class="{ active: activeControl === 'building' }" @click="activeControl = 'building'">
            <el-icon><Odometer /></el-icon>
            <span>建筑</span>
          </button>
          <button type="button" class="control-btn" :class="{ active: activeControl === 'measure' }" @click="activeControl = 'measure'">
            <el-icon><Rank /></el-icon>
            <span>测量</span>
          </button>
        </div>
      </div>

      <Suspense>
        <template #default>
          <AsyncMapContainer
            ref="mapRef"
            @bounds-change="onBoundsChange"
            @simulation-pick="onSimulationPick"
            @ready="onMapReady"
          />
        </template>
        <template #fallback>
          <MapLoading />
        </template>
      </Suspense>

      <!-- 底部图例 -->
      <footer class="bs-footer-legend" aria-label="道路活力图例">
        <span class="legend-label">道路活力</span>
        <div class="legend-items">
          <span class="legend-item">
            <i class="legend-line legend-line--low" />偏低
          </span>
          <span class="legend-item">
            <i class="legend-line legend-line--mid" />中等
          </span>
          <span class="legend-item">
            <i class="legend-line legend-line--high" />良好
          </span>
        </div>
      </footer>

      <!-- 地图数据水印 -->
      <div class="map-watermark" aria-hidden="true">天地图 · 数字孪生</div>
    </main>

    <aside class="panel-col panel-col--right">
      <button
        type="button"
        class="panel-fold panel-fold--right"
        :title="showRight ? '收起右侧面板' : '展开右侧面板'"
        @click="showRight = !showRight"
      >
        <el-icon><component :is="showRight ? DArrowRight : DArrowLeft" /></el-icon>
      </button>
      <RightPanel
        v-show="showRight"
        ref="rightRef"
        class="cockpit-dock"
        @simulate="handleSimulate"
      />
    </aside>

    <footer class="bs-footer-bar">
      <span>城市数字孪生实验室 · 数据实时汇聚</span>
    </footer>
  </div>
</template>

<script setup lang="ts">
import { ref, defineAsyncComponent, onBeforeUnmount, onMounted } from 'vue'
import { DArrowLeft, DArrowRight, Cpu, User, MapLocation, Odometer, Rank } from '@element-plus/icons-vue'
import MapLoading from '@/components/MapLoading.vue'
import LeftPanel from '@/components/LeftPanel.vue'
import RightPanel from '@/components/RightPanel.vue'
import type { SimulationModeState } from '@/components/MapContainer.vue'
import { modifySimulation } from '@/api/admin'
import type { MapBounds } from '@/api/types'

const AsyncMapContainer = defineAsyncComponent({
  loader: () => import('@/components/MapContainer.vue'),
  delay: 80,
  timeout: 120000,
})

const mapRef = ref<{
  highlightFeature: (data: { id?: string }) => void
  startSimulationMode: (mode: SimulationModeState) => void
  refreshMapData: () => void
  getViewBounds: () => MapBounds | null
} | null>(null)
const leftRef = ref<InstanceType<typeof LeftPanel> | null>(null)
const rightRef = ref<InstanceType<typeof RightPanel> | null>(null)

const showLeft = ref(true)
const showRight = ref(true)
const activeControl = ref('demo')
const currentTime = ref('')

let metricsDebounce: number | null = null
let timeInterval: number | null = null

const updateTime = () => {
  const now = new Date()
  currentTime.value = now.toLocaleString('zh-CN', {
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit',
    second: '2-digit',
    hour12: false,
  })
}

const onBoundsChange = (bounds: MapBounds) => {
  if (metricsDebounce) clearTimeout(metricsDebounce)
  metricsDebounce = window.setTimeout(() => {
    leftRef.value?.loadMetrics(bounds)
  }, 400)
}

const onMapReady = () => {
  const runSidePanels = () => {
    rightRef.value?.activate?.()
    const bounds = mapRef.value?.getViewBounds?.()
    if (bounds) leftRef.value?.loadMetrics(bounds)
  }
  if ('requestIdleCallback' in window) {
    requestIdleCallback(runSidePanels, { timeout: 1500 })
  } else {
    setTimeout(runSidePanels, 300)
  }
}

const handleHighlight = (data: unknown) => {
  mapRef.value?.highlightFeature(data as { id?: string })
}

const handleSimulate = (payload: {
  toolId: string
  toolLabel: string
  actionType: string
  scenarioId: number
}) => {
  mapRef.value?.startSimulationMode({
    toolId: payload.toolId,
    toolLabel: payload.toolLabel,
    actionType: payload.actionType,
    scenarioId: payload.scenarioId,
  })
}

const onSimulationPick = async (payload: {
  lng: number
  lat: number
  mode: SimulationModeState
}) => {
  try {
    const result = await modifySimulation({
      scenarioId: payload.mode.scenarioId,
      actionType: payload.mode.actionType,
      lng: payload.lng,
      lat: payload.lat,
      radius: 120,
    })
    rightRef.value?.applySimulationResult(result, payload.lng, payload.lat)
    mapRef.value?.refreshMapData()
  } catch {
    /* request 层已提示 */
  }
}

const onScenarioGreen = (e: Event) => {
  const detail = (e as CustomEvent<{ avgGreenRatio?: number }>).detail
  leftRef.value?.applyScenarioMetrics(detail?.avgGreenRatio)
}

onMounted(() => {
  updateTime()
  timeInterval = window.setInterval(updateTime, 1000)
  window.addEventListener('cockpit-scenario-green', onScenarioGreen)
})

onBeforeUnmount(() => {
  window.removeEventListener('cockpit-scenario-green', onScenarioGreen)
  if (metricsDebounce) clearTimeout(metricsDebounce)
  if (timeInterval) clearInterval(timeInterval)
})
</script>

<style scoped>
.dashboard-stage {
  --panel-left-w: 320px;
  --panel-right-w: 360px;
  --footer-h: 28px;
  --header-h: 52px;
  position: relative;
  width: 100%;
  height: 100%;
  min-height: 0;
  display: grid;
  grid-template-columns: var(--panel-left-w) 1fr var(--panel-right-w);
  grid-template-rows: var(--header-h) 1fr var(--footer-h);
  grid-template-areas:
    'header header header'
    'left map right'
    'footer footer footer';
  background: #0b1120;
  overflow: hidden;
}

.dashboard-stage.is-left-collapsed {
  --panel-left-w: 40px;
}

.dashboard-stage.is-right-collapsed {
  --panel-right-w: 40px;
}

.bs-grid-bg {
  position: absolute;
  inset: 0;
  z-index: 0;
  pointer-events: none;
  background-image:
    linear-gradient(rgba(0, 180, 255, 0.02) 1px, transparent 1px),
    linear-gradient(90deg, rgba(0, 180, 255, 0.02) 1px, transparent 1px);
  background-size: 50px 50px;
  mask-image: radial-gradient(ellipse 80% 70% at 50% 50%, black 15%, transparent 70%);
}

/* 顶部导航栏 */
.bs-top-bar {
  grid-area: header;
  z-index: 50;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 24px;
  height: var(--header-h);
  background: rgba(15, 23, 42, 0.85);
  backdrop-filter: blur(12px);
  border-bottom: 1px solid rgba(0, 180, 255, 0.15);
}

.top-bar-left {
  display: flex;
  align-items: center;
}

.logo-wrap {
  display: flex;
  align-items: center;
  gap: 10px;
}

.logo-icon {
  width: 32px;
  height: 32px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(135deg, #00B4D8 0%, #3B82F6 100%);
  border-radius: 8px;
  color: #fff;
  font-size: 18px;
}

.logo-text {
  font-size: 16px;
  font-weight: 700;
  background: linear-gradient(135deg, #00B4D8 0%, #93C5FD 100%);
  -webkit-background-clip: text;
  -webkit-text-fill-color: transparent;
  background-clip: text;
}

.top-bar-center {
  flex: 1;
  text-align: center;
}

.time-display {
  font-size: 14px;
  font-weight: 500;
  color: rgba(200, 220, 240, 0.9);
  font-variant-numeric: tabular-nums;
}

.top-bar-right {
  display: flex;
  align-items: center;
}

.user-avatar {
  width: 36px;
  height: 36px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: rgba(0, 180, 255, 0.15);
  border-radius: 50%;
  color: #00B4D8;
  cursor: pointer;
  transition: all 0.3s ease;
}

.user-avatar:hover {
  background: rgba(0, 180, 255, 0.25);
  box-shadow: 0 0 20px rgba(0, 180, 255, 0.3);
}

/* 面板列 */
.panel-col {
  position: relative;
  z-index: 10;
  min-width: 0;
  min-height: 0;
  padding: 12px 8px;
  display: flex;
  flex-direction: column;
}

.panel-col--left {
  grid-area: left;
  padding-left: 12px;
}

.panel-col--right {
  grid-area: right;
  padding-right: 12px;
}

.cockpit-dock {
  flex: 1;
  min-height: 0;
}

/* 折叠按钮 */
.panel-fold {
  position: absolute;
  top: 60px;
  z-index: 12;
  width: 24px;
  height: 40px;
  display: flex;
  align-items: center;
  justify-content: center;
  border: 1px solid rgba(0, 180, 255, 0.3);
  background: rgba(15, 23, 42, 0.9);
  backdrop-filter: blur(8px);
  color: #00B4D8;
  cursor: pointer;
  padding: 0;
  border-radius: 0 8px 8px 0;
  transition: all 0.3s ease;
}

.panel-fold--left {
  right: 4px;
}

.panel-fold--right {
  left: 4px;
  border-radius: 8px 0 0 8px;
}

.panel-fold:hover {
  background: rgba(0, 180, 255, 0.2);
  box-shadow: 0 0 15px rgba(0, 180, 255, 0.3);
}

/* 地图区域 */
.map-col {
  grid-area: map;
  position: relative;
  min-width: 0;
  min-height: 0;
  z-index: 1;
  overflow: hidden;
}

/* 四角装饰 */
.bs-frame {
  position: absolute;
  width: 24px;
  height: 24px;
  z-index: 6;
  pointer-events: none;
  border-color: rgba(0, 180, 255, 0.6);
  opacity: 0.8;
}

.bs-frame--tl {
  top: 12px;
  left: 12px;
  border-top: 2px solid;
  border-left: 2px solid;
}

.bs-frame--tr {
  top: 12px;
  right: 12px;
  border-top: 2px solid;
  border-right: 2px solid;
}

.bs-frame--bl {
  bottom: calc(var(--footer-h) + 12px);
  left: 12px;
  border-bottom: 2px solid;
  border-left: 2px solid;
}

.bs-frame--br {
  bottom: calc(var(--footer-h) + 12px);
  right: 12px;
  border-bottom: 2px solid;
  border-right: 2px solid;
}

/* 地图控制栏 */
.map-control-bar {
  position: absolute;
  top: 16px;
  left: 50%;
  transform: translateX(-50%);
  z-index: 8;
}

.control-buttons {
  display: flex;
  gap: 12px;
  padding: 6px 10px;
  background: rgba(15, 23, 42, 0.5);
  backdrop-filter: blur(20px);
  border-radius: 24px;
  border: 1px solid rgba(0, 180, 255, 0.12);
}

.control-btn {
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 7px 16px;
  background: rgba(15, 23, 42, 0.45);
  border: 1px solid rgba(0, 180, 255, 0.08);
  border-radius: 20px;
  color: rgba(180, 200, 220, 0.65);
  font-size: 12px;
  cursor: pointer;
  transition: all 0.3s ease;
}

.control-btn:hover {
  background: rgba(0, 180, 255, 0.1);
  border-color: rgba(0, 180, 255, 0.25);
  color: #00B4D8;
}

.control-btn.active {
  background: rgba(0, 180, 255, 0.15);
  border-color: rgba(0, 180, 255, 0.4);
  color: #00B4D8;
  box-shadow: 0 0 14px rgba(0, 180, 255, 0.2), inset 0 0 10px rgba(0, 180, 255, 0.08);
}

.control-btn .el-icon {
  font-size: 14px;
}

/* 地图右下角数据水印 */
.map-watermark {
  position: absolute;
  bottom: calc(var(--footer-h) + 20px);
  right: 20px;
  z-index: 6;
  padding: 6px 12px;
  background: rgba(15, 23, 42, 0.6);
  backdrop-filter: blur(10px);
  border-radius: 8px;
  border: 1px solid rgba(0, 180, 255, 0.1);
  font-size: 10px;
  font-weight: 500;
  color: rgba(150, 170, 190, 0.5);
  letter-spacing: 1px;
  text-transform: uppercase;
  pointer-events: none;
  user-select: none;
}

/* 底部图例 */
.bs-footer-legend {
  position: absolute;
  bottom: calc(var(--footer-h) + 16px);
  left: 24px;
  z-index: 7;
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 8px 16px;
  background: rgba(15, 23, 42, 0.85);
  backdrop-filter: blur(12px);
  border-radius: 10px;
  border: 1px solid rgba(0, 180, 255, 0.2);
}

.legend-label {
  font-size: 12px;
  font-weight: 600;
  color: #00B4D8;
  letter-spacing: 0.5px;
}

.legend-items {
  display: flex;
  gap: 16px;
}

.legend-item {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 11px;
  color: rgba(180, 200, 220, 0.8);
}

.legend-line {
  display: inline-block;
  width: 24px;
  height: 4px;
  border-radius: 2px;
}

.legend-line--low {
  background: linear-gradient(90deg, #64748B 0%, #94A3B8 100%);
}

.legend-line--mid {
  background: linear-gradient(90deg, #FBBF24 0%, #FCD34D 100%);
}

.legend-line--high {
  background: linear-gradient(90deg, #22C55E 0%, #4ADE80 100%);
}

/* 底部状态栏 */
.bs-footer-bar {
  grid-area: footer;
  z-index: 5;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 11px;
  color: rgba(120, 140, 160, 0.5);
  letter-spacing: 1px;
  background: rgba(15, 23, 42, 0.95);
  backdrop-filter: blur(8px);
  border-top: 1px solid rgba(0, 180, 255, 0.1);
}
</style>