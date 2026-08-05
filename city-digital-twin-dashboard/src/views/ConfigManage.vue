<template>
  <div class="config-center">
    <!-- 页面头部 -->
    <div class="header-section">
      <div class="header-left">
        <h1 class="main-title">
          <span class="title-icon">🎛️</span>
          城市活力调参台
        </h1>
        <p class="title-subtitle">实时调整城市运行参数，优化市民生活体验</p>
      </div>
      <div class="header-right">
        <div class="mode-toggle">
          <span class="toggle-label">滑块模式</span>
          <button 
            class="toggle-btn" 
            :class="{ active: sliderMode }"
            @click="sliderMode = !sliderMode"
          >
            <el-icon><Checked /></el-icon>
          </button>
        </div>
        <div class="header-actions">
          <el-dropdown @command="handleHeaderAction">
            <el-button icon="More">更多操作</el-button>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="export">导出配置</el-dropdown-item>
                <el-dropdown-item command="import">导入配置</el-dropdown-item>
                <el-dropdown-item command="reset" divided>恢复默认配置</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </div>
    </div>

    <!-- 主内容区域 -->
    <div class="main-content">
      <!-- 左侧：分组选项卡 + 表格 -->
      <div class="left-panel">
        <!-- 分组选项卡 -->
        <el-tabs v-model="activeGroup" class="group-tabs" type="card">
          <el-tab-pane label="⚖️ 活力权重" name="weight"></el-tab-pane>
          <el-tab-pane label="🚶 出行参数" name="walk"></el-tab-pane>
        </el-tabs>

        <!-- 搜索框 -->
        <div class="search-bar">
          <el-input
            v-model="searchKeyword"
            placeholder="搜索配置项 Key 或描述..."
            clearable
            @keyup.enter="handleSearch"
          >
            <template #prefix>
              <el-icon><Search /></el-icon>
            </template>
          </el-input>
        </div>

        <!-- 配置表格 -->
        <div class="table-wrapper">
          <el-table
            :data="filteredData"
            style="width: 100%"
            v-loading="loading"
            empty-text="暂无配置"
            :row-class-name="getRowClassName"
            @row-mouse-enter="handleRowHover"
            @row-mouse-leave="handleRowLeave"
          >
            <el-table-column prop="configKey" label="参数名称" min-width="180">
              <template #default="{ row }">
                <div class="name-cell">
                  <span class="name-text">{{ row.name }}</span>
                  <el-tooltip :content="getTooltipContent(row)" placement="top-start" :max-width="400">
                    <el-icon class="info-icon"><InfoFilled /></el-icon>
                  </el-tooltip>
                </div>
              </template>
            </el-table-column>
            <el-table-column prop="configValue" label="当前值" min-width="280">
              <template #default="{ row }">
                <div class="value-cell">
                  <template v-if="sliderMode">
                    <div class="slider-container">
                      <el-slider
                        :model-value="localValuesByKey[row.configKey]"
                        @update:model-value="(val: number) => updateLocalValue(row.configKey, val)"
                        :min="row.min || 0"
                        :max="row.max || 100"
                        :step="row.step || 1"
                        :show-input="true"
                        class="inline-slider"
                      />
                    </div>
                  </template>
                  <template v-else>
                    <el-input-number
                      v-if="row.type === 'integer' || row.type === 'float'"
                      :model-value="localValuesByKey[row.configKey]"
                      @update:model-value="(val: number | undefined) => updateLocalValue(row.configKey, val ?? 0)"
                      :min="row.min"
                      :max="row.max"
                      :step="row.step"
                      class="inline-input"
                    />
                    <el-input
                      v-else
                      :model-value="String(localValuesByKey[row.configKey] ?? '')"
                      @update:model-value="(val: string) => updateLocalValue(row.configKey, val)"
                      class="inline-input"
                    />
                  </template>
                  <span v-if="row.unit" class="value-unit">{{ row.unit }}</span>
                  <span v-if="hasLocalChange(row)" class="changed-badge">
                    <el-icon><Clock /></el-icon>
                    待保存
                  </span>
                </div>
              </template>
            </el-table-column>
            <el-table-column prop="defaultValue" label="默认值" width="100">
              <template #default="{ row }">
                <span class="default-value">{{ row.defaultValue }}{{ row.unit || '' }}</span>
              </template>
            </el-table-column>
            <el-table-column prop="category" label="分类" width="100">
              <template #default="{ row }">
                <span class="category-tag" :class="getCategoryClass(row.category)">{{ row.category }}</span>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="100">
              <template #default="{ row }">
                <div class="action-cell">
                  <el-button 
                    link 
                    size="small" 
                    @click="resetRow(row)"
                    :disabled="!hasLocalChange(row)"
                    class="reset-btn"
                    title="重置为默认"
                  >
                    <el-icon><RefreshLeft /></el-icon>
                  </el-button>
                </div>
              </template>
            </el-table-column>
          </el-table>
        </div>

        <!-- 底部工具栏 -->
        <div class="bottom-toolbar">
          <div class="toolbar-left">
            <span v-if="localChanges.length > 0" class="changes-info">
              <span class="changes-indicator"></span>
              <span class="changes-count">{{ localChanges.length }}</span> 项待保存
            </span>
            <span v-else class="changes-info">
              <span class="changes-indicator saved"></span>
              暂无修改
            </span>
          </div>
          <div class="toolbar-right">
            <el-button 
              icon="Undo" 
              @click="cancelAllChanges"
              :disabled="localChanges.length === 0"
              class="cancel-btn"
            >撤销修改</el-button>
            <el-button 
              type="primary" 
              icon="Save" 
              @click="openSaveModal"
              :disabled="localChanges.length === 0"
              class="save-btn"
            >
              <span class="btn-text">保存配置</span>
              <span v-if="localChanges.length > 0" class="btn-count">({{ localChanges.length }})</span>
            </el-button>
          </div>
        </div>

        <!-- 底部状态提示 -->
        <div class="status-bar">
          <span>共 {{ filteredData.length }} 项配置</span>
          <span class="status-divider">|</span>
          <span v-if="localChanges.length > 0" class="status-changed">{{ localChanges.length }} 项已修改</span>
          <span v-else class="status-saved">全部已保存</span>
          <span class="status-divider">|</span>
          <span>上次变更: {{ lastChangeTime }}</span>
        </div>
      </div>

      <!-- 右侧：预览面板 -->
      <div class="right-panel">
        <!-- 城市活力预览 -->
        <div class="vitality-panel">
          <div class="panel-header">
            <h3>🏙️ 城市活力预览</h3>
            <div class="live-indicator">
              <span class="live-dot"></span>
              <span class="live-text">实时</span>
            </div>
          </div>
          
          <!-- 雷达图 -->
          <div class="radar-container">
            <svg viewBox="0 0 220 220" class="radar-chart">
              <!-- 网格线 -->
              <polygon 
                v-for="level in 5" 
                :key="'grid-' + level"
                :points="getGridPoints(level * 20)"
                class="radar-grid"
              />
              <!-- 轴线 -->
              <line 
                v-for="(_, index) in vitalityAxes" 
                :key="'axis-' + index"
                x1="110" y1="110"
                :x2="getAxisPoint(index).x"
                :y2="getAxisPoint(index).y"
                class="radar-axis"
              />
              <!-- 数据多边形 -->
              <polygon :points="dataPoints" class="radar-data" />
              <!-- 中心点 -->
              <circle cx="110" cy="110" r="4" class="radar-center" />
              <!-- 标签 -->
              <text 
                v-for="(axis, index) in vitalityAxes" 
                :key="'label-' + index"
                :x="getLabelPoint(index).x"
                :y="getLabelPoint(index).y"
                :text-anchor="getLabelAnchor(index)"
                class="radar-label"
              >{{ axis.label }}</text>
              <!-- 数值标签 -->
              <text 
                v-for="(_, index) in vitalityAxes" 
                :key="'value-' + index"
                :x="getValuePoint(index).x"
                :y="getValuePoint(index).y"
                text-anchor="middle"
                class="radar-value"
              >{{ getAxisValue(index) }}</text>
            </svg>
          </div>

          <!-- 活力指标卡片 -->
          <div class="vitality-cards">
            <div class="vitality-card green" :class="{ active: isGreenChanged }">
              <div class="card-icon-wrapper">
                <span class="card-icon">🌿</span>
                <span v-if="isGreenChanged" class="card-pulse"></span>
              </div>
              <div class="card-content">
                <span class="card-label">绿视率权重</span>
                <span class="card-value">{{ formatWeightPercent('vitality.weight.green') }}</span>
              </div>
              <div v-if="isGreenChanged" class="card-change">
                <span :class="greenChangeClass">{{ greenChangeText }}</span>
              </div>
            </div>
            <div class="vitality-card blue" :class="{ active: isWalkChanged }">
              <div class="card-icon-wrapper">
                <span class="card-icon">🚶</span>
                <span v-if="isWalkChanged" class="card-pulse"></span>
              </div>
              <div class="card-content">
                <span class="card-label">步行速度</span>
                <span class="card-value">{{ getConfigNumber('walk.speed', 1.3) }} m/s</span>
              </div>
              <div v-if="isWalkChanged" class="card-change">
                <span :class="walkChangeClass">{{ walkChangeText }}</span>
              </div>
            </div>
            <div class="vitality-card orange" :class="{ active: isPoiChanged }">
              <div class="card-icon-wrapper">
                <span class="card-icon">📍</span>
                <span v-if="isPoiChanged" class="card-pulse"></span>
              </div>
              <div class="card-content">
                <span class="card-label">POI 混合度</span>
                <span class="card-value">{{ formatWeightPercent('vitality.weight.poi_mix') }}</span>
              </div>
              <div v-if="isPoiChanged" class="card-change">
                <span :class="poiChangeClass">{{ poiChangeText }}</span>
              </div>
            </div>
            <div class="vitality-card purple" :class="{ active: isComfortChanged }">
              <div class="card-icon-wrapper">
                <span class="card-icon">⭐</span>
                <span v-if="isComfortChanged" class="card-pulse"></span>
              </div>
              <div class="card-content">
                <span class="card-label">开敞度权重</span>
                <span class="card-value">{{ formatWeightPercent('vitality.weight.openness') }}</span>
              </div>
              <div v-if="isComfortChanged" class="card-change">
                <span :class="comfortChangeClass">{{ comfortChangeText }}</span>
              </div>
            </div>
          </div>

          <!-- 城市格子模拟器 -->
          <div class="city-grid-panel">
            <div class="panel-subheader">
              <span class="subheader-icon">🏘️</span>
              <span class="subheader-title">权重分布示意</span>
            </div>
            <div class="city-grid">
              <div 
                v-for="(cell, index) in cityGrid" 
                :key="index" 
                class="grid-cell"
                :class="cell.type"
                :style="{ opacity: cell.intensity }"
              >
                <span v-if="cell.type === 'green'" class="cell-icon">🌱</span>
                <span v-else-if="cell.type === 'building'" class="cell-icon">🏢</span>
                <span v-else-if="cell.type === 'road'" class="cell-icon">🛣️</span>
                <span v-else-if="cell.type === 'poi'" class="cell-icon">📍</span>
              </div>
            </div>
            <div class="grid-legend">
              <span class="legend-item"><span class="legend-dot green"></span> 绿地</span>
              <span class="legend-item"><span class="legend-dot building"></span> 建筑</span>
              <span class="legend-item"><span class="legend-dot road"></span> 道路</span>
              <span class="legend-item"><span class="legend-dot poi"></span> POI</span>
            </div>
          </div>
        </div>

        <!-- 变更时间线 -->
        <div class="timeline-panel">
          <div class="panel-header">
            <h3>📜 变更记录</h3>
            <el-button size="small" link @click="showFullHistory = true">查看全部</el-button>
          </div>
          <div class="timeline-list">
            <div 
              v-for="(change, index) in recentChanges.slice(0, 5)" 
              :key="index" 
              class="timeline-item"
            >
              <div class="timeline-line">
                <div class="timeline-dot" :class="getChangeClass(change)">
                  <el-icon v-if="change.newValue > change.oldValue"><TrendCharts /></el-icon>
                  <el-icon v-else><ArrowDown /></el-icon>
                </div>
                <div v-if="index < recentChanges.slice(0, 5).length - 1" class="timeline-connector"></div>
              </div>
              <div class="timeline-content">
                <div class="timeline-header">
                  <span class="timeline-name">{{ change.name }}</span>
                  <span :class="['timeline-badge', change.newValue > change.oldValue ? 'increase' : 'decrease']">
                    {{ change.newValue > change.oldValue ? '+' : '-' }}{{ Math.abs(change.newValue - change.oldValue) }}
                  </span>
                </div>
                <div class="timeline-details">
                  <span class="timeline-value">{{ change.oldValue }} → {{ change.newValue }}</span>
                  <span class="timeline-divider">|</span>
                  <span class="timeline-author">{{ change.author }}</span>
                  <span class="timeline-divider">|</span>
                  <span class="timeline-time">{{ formatTime(change.time) }}</span>
                </div>
              </div>
            </div>
          </div>
        </div>
      </div>

      <!-- 侧边栏：参数详情 -->
      <div class="sidebar-panel" v-if="hoveredRow">
        <div class="sidebar-header">
          <div class="sidebar-title-row">
            <span class="sidebar-title">{{ hoveredRow.name }}</span>
            <el-tag :type="getTagType(hoveredRow.category)" size="small">{{ hoveredRow.category }}</el-tag>
          </div>
          <span class="sidebar-type">{{ getTypeLabel(hoveredRow.type) }}</span>
        </div>
        <div class="sidebar-body">
          <div class="sidebar-section">
            <h4 class="section-title">
              <el-icon><Document /></el-icon>
              描述
            </h4>
            <p class="sidebar-desc">{{ hoveredRow.description }}</p>
          </div>
          
          <div class="sidebar-section">
            <h4 class="section-title">
              <el-icon><Setting /></el-icon>
              参数信息
            </h4>
            <div class="sidebar-info">
              <div class="info-row">
                <span class="info-label">当前值</span>
                <span class="info-value highlight">{{ hoveredRow.configValue }}{{ hoveredRow.unit || '' }}</span>
              </div>
              <div class="info-row">
                <span class="info-label">默认值</span>
                <span class="info-value">{{ hoveredRow.defaultValue }}{{ hoveredRow.unit || '' }}</span>
              </div>
              <div class="info-row">
                <span class="info-label">取值范围</span>
                <span class="info-value">{{ hoveredRow.min }} - {{ hoveredRow.max }}</span>
              </div>
              <div class="info-row">
                <span class="info-label">步长</span>
                <span class="info-value">{{ hoveredRow.step }}</span>
              </div>
            </div>
          </div>

          <div class="sidebar-section">
            <h4 class="section-title">
              <el-icon><Lightning /></el-icon>
              影响范围
            </h4>
            <div class="impact-tags">
              <span v-for="(item, index) in hoveredRow.impact" :key="index" class="impact-tag">
                <el-icon><Checked /></el-icon>
                {{ item }}
              </span>
            </div>
          </div>

          <div class="sidebar-section" v-if="hoveredRow.configKey && getFormula(hoveredRow.configKey)">
            <h4 class="section-title">
              <el-icon><PieChart /></el-icon>
              计算公式
            </h4>
            <div class="formula-box">
              {{ getFormula(hoveredRow.configKey) }}
            </div>
          </div>
        </div>
      </div>
      <div class="sidebar-panel empty" v-else>
        <div class="empty-hint">
          <div class="empty-icon">
            <el-icon><Mouse /></el-icon>
          </div>
          <p>悬停查看参数详情</p>
          <p class="empty-sub">了解参数的影响范围和计算公式</p>
        </div>
      </div>
    </div>

    <!-- 保存确认模态框 -->
    <el-dialog
      v-model="showSaveModal"
      title="确认保存配置变更"
      width="700px"
      :close-on-click-modal="false"
      @close="showSaveModal = false"
    >
      <div class="save-modal-content">
        <div class="modal-warning">
          <el-icon class="warning-icon"><WarningFilled /></el-icon>
          <div class="warning-text">
            <h3>即将应用 {{ localChanges.length }} 项配置变更</h3>
            <p>请确认以下修改内容，变更将立即生效到城市计算引擎</p>
          </div>
        </div>
        <div class="changes-summary">
          <div class="summary-stats">
            <div class="stat-item increase">
              <span class="stat-icon">↑</span>
              <span class="stat-value">{{ increasedCount }}</span>
              <span class="stat-label">参数上调</span>
            </div>
            <div class="stat-item decrease">
              <span class="stat-icon">↓</span>
              <span class="stat-value">{{ decreasedCount }}</span>
              <span class="stat-label">参数下调</span>
            </div>
          </div>
        </div>
        <div class="changes-table-wrapper">
          <el-table :data="localChanges" border class="changes-table">
            <el-table-column prop="name" label="参数名称" min-width="150" />
            <el-table-column prop="oldValue" label="原值">
              <template #default="{ row }">
                <span class="old-value">{{ row.oldValue }}{{ getUnit(row.key) }}</span>
              </template>
            </el-table-column>
            <el-table-column prop="newValue" label="新值">
              <template #default="{ row }">
                <span class="new-value">{{ row.newValue }}{{ getUnit(row.key) }}</span>
              </template>
            </el-table-column>
            <el-table-column prop="change" label="变化">
              <template #default="{ row }">
                <span :class="['change-badge', row.changeType]">
                  <el-icon v-if="row.changeType === 'increase'"><TrendCharts /></el-icon>
                  <el-icon v-else><ArrowDown /></el-icon>
                  {{ row.change }}
                </span>
              </template>
            </el-table-column>
          </el-table>
        </div>
      </div>
      <template #footer>
        <el-button @click="showSaveModal = false">取消</el-button>
        <el-button type="danger" @click="confirmSave" class="confirm-btn">
          <el-icon><CircleCheck /></el-icon>
          确认生效
        </el-button>
      </template>
    </el-dialog>

    <!-- 恢复默认确认模态框 -->
    <el-dialog
      v-model="showResetModal"
      title="⚠️ 危险操作"
      width="500px"
      :close-on-click-modal="false"
    >
      <div class="reset-modal-content">
        <div class="reset-warning">
          <el-icon class="reset-icon"><WarningFilled /></el-icon>
          <div class="reset-text">
            <h3>恢复默认配置</h3>
            <p>该操作将重置所有配置为出厂值，<strong>此操作不可逆</strong>！</p>
          </div>
        </div>
        <div class="reset-confirm">
          <p>请输入 <code>RESET</code> 确认此操作：</p>
          <el-input 
            v-model="resetConfirmCode" 
            placeholder="输入 RESET"
            class="confirm-input"
          />
          <div v-if="resetConfirmCode !== 'RESET'" class="confirm-hint">
            请输入正确的确认码
          </div>
        </div>
      </div>
      <template #footer>
        <el-button @click="showResetModal = false">取消</el-button>
        <el-button 
          type="danger" 
          @click="confirmReset"
          :disabled="resetConfirmCode !== 'RESET'"
        >
          确认重置
        </el-button>
      </template>
    </el-dialog>

    <!-- 历史记录抽屉 -->
    <el-drawer
      v-model="showFullHistory"
      title="完整变更历史"
      direction="rtl"
      size="400px"
    >
      <div class="history-drawer">
        <div class="history-filter">
          <el-input
            v-model="historyKeyword"
            placeholder="搜索变更记录..."
            clearable
          >
            <template #prefix>
              <el-icon><Search /></el-icon>
            </template>
          </el-input>
        </div>
        <div class="history-list">
          <div 
            v-for="(change, index) in filteredHistory" 
            :key="index" 
            class="history-item"
          >
            <div class="history-date">
              <span class="date-month">{{ formatHistoryDate(change.time).month }}</span>
              <span class="date-day">{{ formatHistoryDate(change.time).day }}</span>
            </div>
            <div class="history-content">
              <div class="history-header">
                <span class="history-name">{{ change.name }}</span>
                <span :class="['history-badge', change.newValue > change.oldValue ? 'increase' : 'decrease']">
                  {{ change.newValue > change.oldValue ? '+' : '-' }}{{ Math.abs(change.newValue - change.oldValue) }}
                </span>
              </div>
              <div class="history-details">
                <span>{{ change.author }} 修改了参数值</span>
                <span class="history-time">{{ formatHistoryTime(change.time) }}</span>
              </div>
              <div class="history-values">
                <span class="value-old">原值: {{ change.oldValue }}</span>
                <span class="value-arrow">→</span>
                <span class="value-new">新值: {{ change.newValue }}</span>
              </div>
            </div>
          </div>
        </div>
      </div>
    </el-drawer>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { getConfigs, updateConfig, getConfigHistory, resetConfigs } from '@/api/admin'
import type { SysConfigRow } from '@/api/types'
import { ElMessage } from 'element-plus'
import {
  Search,
  Checked,
  RefreshLeft,
  InfoFilled,
  WarningFilled,
  Mouse,
  Clock,
  TrendCharts,
  ArrowDown,
  Document,
  Setting,
  Lightning,
  CircleCheck,
  PieChart,
} from '@element-plus/icons-vue'

interface ConfigRow extends SysConfigRow {
  name?: string
  type?: string
  defaultValue?: number
  min?: number
  max?: number
  step?: number
  unit?: string
  group?: string
  category?: string
  description?: string
  impact?: string[]
  modifiedAt?: string
}

interface LocalChange {
  index: number
  key: string
  name: string
  oldValue: number
  newValue: number
  change: string
  changeType: 'increase' | 'decrease'
}

interface ChangeRecord {
  name: string
  oldValue: number
  newValue: number
  author: string
  time: Date
}

interface GridCell {
  type: 'empty' | 'green' | 'building' | 'road' | 'poi'
  intensity: number
}

// 状态
const loading = ref(false)
const tableData = ref<ConfigRow[]>([])
const localValuesByKey = ref<Record<string, number | string>>({})
const activeGroup = ref('weight')
const searchKeyword = ref('')
const sliderMode = ref(false)
const showSaveModal = ref(false)
const showResetModal = ref(false)
const showFullHistory = ref(false)
const hoveredRow = ref<ConfigRow | null>(null)
const resetConfirmCode = ref('')
const historyKeyword = ref('')

// 雷达图维度（与 sys_config 实际字段对应）
const vitalityAxes = [
  { label: '绿视率', key: 'vitality.weight.green' },
  { label: '开敞度', key: 'vitality.weight.openness' },
  { label: 'POI混合', key: 'vitality.weight.poi_mix' },
  { label: '签到热度', key: 'vitality.weight.sign' },
  { label: '围合度', key: 'vitality.weight.enclosure' },
  { label: '步行速度', key: 'walk.speed' },
]

// 变更记录（来自后端 admin_operation_log）
const recentChanges = ref<ChangeRecord[]>([])

const DEFAULT_CONFIG_VALUES: Record<string, number> = {
  'vitality.weight.green': 0.3,
  'vitality.weight.openness': 0.15,
  'vitality.weight.poi_mix': 0.2,
  'vitality.weight.sign': 0.2,
  'vitality.weight.enclosure': 0.15,
  'walk.speed': 1.3,
  'walk.max_minutes': 15,
}

const getConfigNumber = (configKey: string, fallback = 0): number => {
  const raw = localValuesByKey.value[configKey]
  if (raw !== undefined) {
    const parsed = parseFloat(String(raw))
    if (!isNaN(parsed)) return parsed
  }
  const row = tableData.value.find((r) => r.configKey === configKey)
  if (row) {
    const parsed = parseFloat(String(row.configValue))
    if (!isNaN(parsed)) return parsed
  }
  return fallback
}

const formatWeightPercent = (configKey: string): string => {
  return `${Math.round(getConfigNumber(configKey, 0) * 100)}%`
}

const toRadarPercent = (configKey: string, fallback: number): number => {
  const value = getConfigNumber(configKey, fallback)
  if (configKey === 'walk.speed') {
    return Math.min(100, Math.round((value / 2.6) * 100))
  }
  if (configKey === 'walk.max_minutes') {
    return Math.min(100, Math.round((value / 30) * 100))
  }
  return Math.min(100, Math.round(value * 100))
}

const radarValues = computed(() =>
  vitalityAxes.map((axis) => toRadarPercent(axis.key, DEFAULT_CONFIG_VALUES[axis.key] ?? 0))
)

// 计算属性
const filteredData = computed(() => {
  let data = tableData.value.filter(item => item.group === activeGroup.value)
  if (searchKeyword.value) {
    const keyword = searchKeyword.value.toLowerCase()
    data = data.filter(item => 
      item.configKey.toLowerCase().includes(keyword) ||
      (item.name && item.name.toLowerCase().includes(keyword)) ||
      (item.description && item.description.toLowerCase().includes(keyword))
    )
  }
  return data
})

const localChanges = computed(() => {
  const changes: LocalChange[] = []
  tableData.value.forEach((row, index) => {
    const original = parseFloat(String(row.configValue))
    const current = parseFloat(String(localValuesByKey.value[row.configKey] ?? row.configValue))
    if (!isNaN(original) && !isNaN(current) && original !== current) {
      const diff = original === 0 ? '100' : ((Math.abs(current - original) / Math.abs(original)) * 100).toFixed(1)
      changes.push({
        index,
        key: row.configKey,
        name: row.name || row.configKey,
        oldValue: original,
        newValue: current,
        change: `${diff}%`,
        changeType: current > original ? 'increase' : 'decrease',
      })
    }
  })
  return changes
})

const increasedCount = computed(() => localChanges.value.filter(c => c.changeType === 'increase').length)
const decreasedCount = computed(() => localChanges.value.filter(c => c.changeType === 'decrease').length)

const dataPoints = computed(() => {
  const centerX = 110
  const centerY = 110
  const radius = 90
  return radarValues.value.map((value, index) => {
    const angle = (Math.PI * 2 * index) / 6 - Math.PI / 2
    const x = centerX + radius * (value / 100) * Math.cos(angle)
    const y = centerY + radius * (value / 100) * Math.sin(angle)
    return `${x},${y}`
  }).join(' ')
})

const cityGrid = computed(() => {
  const green = getConfigNumber('vitality.weight.green', 0.3)
  const poi = getConfigNumber('vitality.weight.poi_mix', 0.2)
  const openness = getConfigNumber('vitality.weight.openness', 0.15)
  const grid: GridCell[] = []
  const gridSize = 25

  for (let i = 0; i < gridSize; i++) {
    const t = ((i * 17 + 3) % 100) / 100
    let type: GridCell['type'] = 'empty'
    let intensity = 0.55

    if (t < green * 0.9) {
      type = 'green'
      intensity = 0.65 + t * 0.3
    } else if (t < green * 0.9 + openness * 0.45) {
      type = 'road'
      intensity = 0.72
    } else if (t < green * 0.9 + openness * 0.45 + 0.22) {
      type = 'building'
      intensity = 0.58
    } else if (t < green * 0.9 + openness * 0.45 + 0.22 + poi) {
      type = 'poi'
      intensity = 0.82
    }

    grid.push({ type, intensity: Math.min(1, intensity) })
  }

  return grid
})

const isGreenChanged = computed(() =>
  localChanges.value.some((c) => c.key === 'vitality.weight.green')
)
const isWalkChanged = computed(() =>
  localChanges.value.some((c) => c.key === 'walk.speed' || c.key === 'walk.max_minutes')
)
const isPoiChanged = computed(() =>
  localChanges.value.some((c) => c.key === 'vitality.weight.poi_mix')
)
const isComfortChanged = computed(() =>
  localChanges.value.some((c) => c.key === 'vitality.weight.openness' || c.key === 'vitality.weight.enclosure')
)

const changeTextFor = (keys: string[]) => {
  const change = localChanges.value.find((c) => keys.includes(c.key))
  if (!change) return ''
  return change.changeType === 'increase' ? '↑ 提升中' : '↓ 下降中'
}

const changeClassFor = (keys: string[]) => {
  const change = localChanges.value.find((c) => keys.includes(c.key))
  return change?.changeType || ''
}

const greenChangeText = computed(() => changeTextFor(['vitality.weight.green']))
const greenChangeClass = computed(() => changeClassFor(['vitality.weight.green']))
const walkChangeText = computed(() => changeTextFor(['walk.speed', 'walk.max_minutes']))
const walkChangeClass = computed(() => changeClassFor(['walk.speed', 'walk.max_minutes']))
const poiChangeText = computed(() => changeTextFor(['vitality.weight.poi_mix']))
const poiChangeClass = computed(() => changeClassFor(['vitality.weight.poi_mix']))
const comfortChangeText = computed(() =>
  changeTextFor(['vitality.weight.openness', 'vitality.weight.enclosure'])
)
const comfortChangeClass = computed(() =>
  changeClassFor(['vitality.weight.openness', 'vitality.weight.enclosure'])
)

const lastChangeTime = computed(() => {
  if (recentChanges.value.length === 0) return '从未修改'
  const latest = recentChanges.value[0]
  const diff = Date.now() - latest.time.getTime()
  const minutes = Math.floor(diff / 60000)
  if (minutes < 1) return '刚刚'
  if (minutes < 60) return `${minutes}分钟前`
  const hours = Math.floor(minutes / 60)
  if (hours < 24) return `${hours}小时前`
  return `${Math.floor(hours / 24)}天前`
})

const filteredHistory = computed(() => {
  if (!historyKeyword.value) return recentChanges.value
  const keyword = historyKeyword.value.toLowerCase()
  return recentChanges.value.filter(c => 
    c.name.toLowerCase().includes(keyword) ||
    c.author.toLowerCase().includes(keyword)
  )
})

// 方法
const loadConfigHistory = async () => {
  try {
    const list = await getConfigHistory()
    recentChanges.value = (list || []).map((item) => ({
      name: formatName(item.configKey),
      oldValue: parseFloat(item.oldValue) || 0,
      newValue: parseFloat(item.newValue) || 0,
      author: item.modifyBy || 'Admin',
      time: new Date(item.modifyTime),
    }))
  } catch {
    recentChanges.value = []
  }
}

const fetchData = async () => {
  loading.value = true
  try {
    const list = await getConfigs()
    tableData.value = (list || []).map((item) => {
      const config = item as ConfigRow
      if (!config.type) config.type = inferType(config.configValue)
      if (!config.group) config.group = inferGroup(config.configKey)
      if (!config.category) config.category = inferCategory(config.group)
      if (!config.name) config.name = formatName(config.configKey)
      if (!config.description) config.description = getDescription(config.configKey)
      if (!config.impact) config.impact = getImpact(config.configKey)
      if (config.defaultValue == null && DEFAULT_CONFIG_VALUES[config.configKey] != null) {
        config.defaultValue = DEFAULT_CONFIG_VALUES[config.configKey]
      }
      config.min = getMin(config)
      config.max = getMax(config)
      config.step = getStep(config)
      if (!config.unit) config.unit = getUnitForKey(config.configKey)
      return config
    })
    syncLocalValues()
  } catch {
    ElMessage.error('加载配置失败，请确认后端已启动')
    tableData.value = []
    syncLocalValues()
  } finally {
    loading.value = false
  }
}

const syncLocalValues = () => {
  const next: Record<string, number | string> = { ...localValuesByKey.value }
  tableData.value.forEach((row) => {
    const numValue = parseFloat(row.configValue)
    next[row.configKey] = isNaN(numValue) ? row.configValue : numValue
  })
  localValuesByKey.value = next
}

const inferType = (value: string): string => {
  if (/^\d+$/.test(value)) return 'integer'
  if (/^\d+\.\d+$/.test(value)) return 'float'
  if (value === 'true' || value === 'false') return 'boolean'
  return 'string'
}

const inferGroup = (key: string): string => {
  if (key.toLowerCase().includes('weight')) return 'weight'
  if (key.toLowerCase().includes('walk') || key.toLowerCase().includes('speed') || key.toLowerCase().includes('radius') || key.toLowerCase().includes('delay')) return 'walk'
  if (key.toLowerCase().includes('poi')) return 'poi'
  if (key.toLowerCase().includes('threshold') || key.toLowerCase().includes('limit')) return 'threshold'
  return 'weight'
}

const inferCategory = (group: string): string => {
  const categories: Record<string, string> = {
    weight: '权重指标',
    walk: '出行参数',
    poi: '商业指标',
    threshold: '阈值配置',
  }
  return categories[group] || '其他'
}

const formatName = (key: string): string => {
  const names: Record<string, string> = {
    'vitality.weight.green': '绿视率权重',
    'vitality.weight.openness': '开敞度权重',
    'vitality.weight.poi_mix': 'POI混合度权重',
    'vitality.weight.sign': '签到热度权重',
    'vitality.weight.enclosure': '围合度权重',
    'walk.speed': '步行速度',
    'walk.max_minutes': '15分钟生活圈阈值',
    greenWeight: '绿地率权重',
    walkWeight: '步行友好权重',
    poiWeight: 'POI密度权重',
    trafficWeight: '交通流量权重',
    populationWeight: '人口密度权重',
    walkSpeed: '平均步行速度',
    walkRadius: '步行可达半径',
    crossingDelay: '路口等待时间',
    poiDensityThreshold: 'POI密度阈值',
    poiCategoryWeight: 'POI分类权重',
    comfortThreshold: '舒适度阈值',
    congestionThreshold: '拥堵阈值',
  }
  return names[key] || key
}

const getDescription = (key: string): string => {
  const descriptions: Record<string, string> = {
    'vitality.weight.green': '街景绿视率在综合活力评分中的权重，影响生态与宜居维度',
    'vitality.weight.openness': '街景开敞度权重，反映空间通透感与视觉舒适度',
    'vitality.weight.poi_mix': 'POI 功能混合度权重，衡量商业与生活服务多样性',
    'vitality.weight.sign': '市民签到热度权重，反映真实人流活跃度',
    'vitality.weight.enclosure': '空间围合度权重，过高围合可能降低步行体验',
    'walk.speed': '步行可达性计算中的平均步行速度，用于估算出行时间',
    'walk.max_minutes': '15分钟生活圈判定阈值，超过此时长的设施不计入可达范围',
    greenWeight: '城市绿地覆盖率在综合评估中的权重占比，影响城市生态评分和宜居指数',
    walkWeight: '步行便利性在综合评估中的权重占比，影响出行便利度和低碳出行率',
    poiWeight: '兴趣点密度在综合评估中的权重占比，影响商业活跃度和城市吸引力',
    trafficWeight: '交通流量在综合评估中的权重占比，影响拥堵指数和通行效率',
    populationWeight: '人口密度在综合评估中的权重占比，影响服务需求和资源分配',
    walkSpeed: '市民平均步行速度，用于出行时间预估和路径规划计算',
    walkRadius: '市民日常步行可达范围，用于服务覆盖分析和设施布局优化',
    crossingDelay: '平均路口等待时间，影响出行体验评估和路径选择',
    poiDensityThreshold: '判定为高密度区域的POI数量阈值，用于区域分类和热点识别',
    poiCategoryWeight: '不同类型POI的重要性权重，影响POI评分和推荐排序',
    comfortThreshold: '判定为舒适区域的最低舒适度分数，用于区域评级和宜居推荐',
    congestionThreshold: '判定为拥堵的流量阈值，用于路况预警和疏导策略',
  }
  return descriptions[key] || '暂无描述'
}

const getImpact = (key: string): string[] => {
  const impacts: Record<string, string[]> = {
    'vitality.weight.green': ['道路活力评分', '绿视率热力图', '宜居推荐'],
    'vitality.weight.openness': ['道路活力评分', '舒适度评估', '街景分析'],
    'vitality.weight.poi_mix': ['商业活跃度', '生活圈丰富度', '活力评分'],
    'vitality.weight.sign': ['真实人流热度', '活力评分', '热点识别'],
    'vitality.weight.enclosure': ['步行体验', '安全感评估', '活力评分'],
    'walk.speed': ['可达性计算', '生活圈半径', '路径规划'],
    'walk.max_minutes': ['15分钟生活圈', '设施覆盖分析', '公平性报告'],
    greenWeight: ['城市活力评分', '宜居指数', '绿色空间评估', '生态环境'],
    walkWeight: ['出行便利度', '低碳出行率', '城市活力评分', '健康指数'],
    poiWeight: ['商业活跃度', '城市吸引力', '活力评分', '消费指数'],
    trafficWeight: ['拥堵指数', '通行效率', '城市运行', '碳排放'],
    populationWeight: ['服务需求', '资源分配', '城市规划', '设施布局'],
    walkSpeed: ['可达性计算', '路径规划', '出行时间预估', '导航服务'],
    walkRadius: ['服务覆盖范围', '设施布局', '可达性分析', '生活圈评估'],
    crossingDelay: ['出行时间', '步行体验', '路径选择', '路口优化'],
    poiDensityThreshold: ['区域分类', '热点识别', '商业分析', '选址决策'],
    poiCategoryWeight: ['POI评分', '推荐排序', '服务质量', '搜索推荐'],
    comfortThreshold: ['区域评级', '宜居推荐', '规划决策', '政策制定'],
    congestionThreshold: ['路况预警', '疏导策略', '信号优化', '交通管理'],
  }
  return impacts[key] || []
}

const getFormula = (key: string): string => {
  const formulas: Record<string, string> = {
    greenWeight: '绿地覆盖率 = 绿地面积 / 城市总面积 × 权重系数',
    walkWeight: '步行指数 = Σ(道路可达性 × 权重) / 道路总数',
    poiWeight: 'POI密度 = POI数量 / 区域面积 × 权重',
    trafficWeight: '交通指数 = 流量 / 道路容量 × 权重',
    populationWeight: '人口权重 = 人口密度 / 平均密度 × 权重',
    walkSpeed: '出行时间 = 距离 / 步行速度',
    walkRadius: '服务覆盖 = π × 步行半径² × 覆盖率',
  }
  return formulas[key] || ''
}

const getMin = (config: ConfigRow): number => {
  if (config.configKey.startsWith('vitality.weight.')) return 0
  if (config.configKey === 'walk.speed') return 0.5
  if (config.configKey === 'walk.max_minutes') return 5
  if (config.type === 'integer') return 0
  if (config.type === 'float') return 0
  return 0
}

const getMax = (config: ConfigRow): number => {
  if (config.configKey.startsWith('vitality.weight.')) return 1
  if (config.configKey === 'walk.speed') return 3
  if (config.configKey === 'walk.max_minutes') return 60
  if (config.type === 'integer') return 100
  if (config.type === 'float') return 1
  return 100
}

const getStep = (config: ConfigRow): number => {
  if (config.configKey.startsWith('vitality.weight.')) return 0.01
  if (config.configKey === 'walk.speed') return 0.1
  if (config.configKey === 'walk.max_minutes') return 1
  if (config.type === 'integer') return 1
  if (config.type === 'float') return 0.01
  return 1
}

const getTypeLabel = (type?: string): string => {
  const labels: Record<string, string> = {
    integer: '整数',
    float: '小数',
    boolean: '布尔',
    string: '字符串',
  }
  return labels[type || 'string'] || '未知'
}

const getTagType = (category?: string): string => {
  const types: Record<string, string> = {
    '权重指标': 'primary',
    '出行参数': 'success',
    '商业指标': 'warning',
    '阈值配置': 'info',
  }
  return types[category || ''] || 'default'
}

const getCategoryClass = (category?: string): string => {
  const classes: Record<string, string> = {
    '权重指标': 'category-weight',
    '出行参数': 'category-walk',
    '商业指标': 'category-poi',
    '阈值配置': 'category-threshold',
  }
  return classes[category || ''] || ''
}

const getRowClassName = ({ row }: { row: ConfigRow; $index: number }) => {
  return hasLocalChange(row) ? 'modified-row' : ''
}

const hasLocalChange = (row: ConfigRow): boolean => {
  const original = parseFloat(String(row.configValue))
  const current = parseFloat(String(localValuesByKey.value[row.configKey] ?? row.configValue))
  return !isNaN(original) && !isNaN(current) && original !== current
}

const updateLocalValue = (configKey: string, value: number | string) => {
  localValuesByKey.value = { ...localValuesByKey.value, [configKey]: value }
}

const resetRow = (row: ConfigRow) => {
  const fallback = row.defaultValue ?? DEFAULT_CONFIG_VALUES[row.configKey]
  const resetValue = fallback != null ? fallback : parseFloat(String(row.configValue)) || row.configValue
  localValuesByKey.value = { ...localValuesByKey.value, [row.configKey]: resetValue }
  ElMessage.success('已重置为默认值')
}

const cancelAllChanges = () => {
  syncLocalValues()
  ElMessage.info('已撤销所有修改')
}

const handleSearch = () => {
  // 搜索仅过滤展示，不重置本地编辑值
}

const handleRowHover = ({ row }: { row: ConfigRow }) => {
  hoveredRow.value = row
}

const handleRowLeave = () => {
  hoveredRow.value = null
}

const handleHeaderAction = (command: string) => {
  switch (command) {
    case 'export':
      exportConfigs()
      break
    case 'import':
      ElMessage.info('导入功能开发中')
      break
    case 'reset':
      showResetModal.value = true
      break
  }
}

const getTooltipContent = (row: ConfigRow): string => {
  return `描述: ${row.description}\n类型: ${getTypeLabel(row.type)}\n范围: ${row.min} - ${row.max}`
}

const getGridPoints = (radius: number): string => {
  const centerX = 110
  const centerY = 110
  const points = []
  for (let i = 0; i < 6; i++) {
    const angle = (Math.PI * 2 * i) / 6 - Math.PI / 2
    const x = centerX + radius * Math.cos(angle)
    const y = centerY + radius * Math.sin(angle)
    points.push(`${x},${y}`)
  }
  return points.join(' ')
}

const getAxisPoint = (index: number) => {
  const centerX = 110
  const centerY = 110
  const radius = 90
  const angle = (Math.PI * 2 * index) / 6 - Math.PI / 2
  return {
    x: centerX + radius * Math.cos(angle),
    y: centerY + radius * Math.sin(angle),
  }
}

const getLabelPoint = (index: number) => {
  const centerX = 110
  const centerY = 110
  const radius = 105
  const angle = (Math.PI * 2 * index) / 6 - Math.PI / 2
  return {
    x: centerX + radius * Math.cos(angle),
    y: centerY + radius * Math.sin(angle),
  }
}

const getValuePoint = (index: number) => {
  const centerX = 110
  const centerY = 110
  const radius = 90
  const value = radarValues.value[index] || 0
  const angle = (Math.PI * 2 * index) / 6 - Math.PI / 2
  return {
    x: centerX + radius * (value / 100) * Math.cos(angle),
    y: centerY + radius * (value / 100) * Math.sin(angle) - 8,
  }
}

const getAxisValue = (index: number): number => {
  return radarValues.value[index] || 0
}

const getLabelAnchor = (index: number): string => {
  const angle = (Math.PI * 2 * index) / 6 - Math.PI / 2
  const x = Math.cos(angle)
  if (x < -0.1) return 'end'
  if (x > 0.1) return 'start'
  return 'middle'
}

const getChangeClass = (change: ChangeRecord): string => {
  return change.newValue > change.oldValue ? 'increase' : 'decrease'
}

const formatTime = (date: Date): string => {
  const now = new Date()
  const diff = now.getTime() - date.getTime()
  const minutes = Math.floor(diff / 60000)
  if (minutes < 1) return '刚刚'
  if (minutes < 60) return `${minutes}分钟前`
  const hours = Math.floor(minutes / 60)
  if (hours < 24) return `${hours}小时前`
  return `${Math.floor(hours / 24)}天前`
}

const formatHistoryDate = (date: Date) => {
  return {
    month: ['Jan', 'Feb', 'Mar', 'Apr', 'May', 'Jun', 'Jul', 'Aug', 'Sep', 'Oct', 'Nov', 'Dec'][date.getMonth()],
    day: date.getDate()
  }
}

const formatHistoryTime = (date: Date) => {
  return date.toLocaleTimeString('zh-CN', { hour: '2-digit', minute: '2-digit' })
}

const getUnitForKey = (key: string): string => {
  if (key.startsWith('vitality.weight.')) return ''
  if (key === 'walk.speed') return ' m/s'
  if (key === 'walk.max_minutes') return ' 分钟'
  return ''
}

const getUnit = (key: string): string => {
  const row = tableData.value.find((r) => r.configKey === key)
  return row?.unit || getUnitForKey(key)
}

const openSaveModal = () => {
  showSaveModal.value = true
}

const confirmSave = async () => {
  try {
    for (const change of localChanges.value) {
      await updateConfig({
        configKey: change.key,
        configValue: String(change.newValue),
      })
    }
    
    localChanges.value.forEach(change => {
      const row = tableData.value.find(r => r.configKey === change.key)
      if (row) {
        row.configValue = String(change.newValue)
        row.modifiedAt = new Date().toISOString()
      }
    })

    syncLocalValues()
    await loadConfigHistory()

    showSaveModal.value = false
    ElMessage.success('配置保存成功，已同步到城市计算引擎')
  } catch {
    ElMessage.error('保存失败，请重试')
  }
}

const confirmReset = async () => {
  if (resetConfirmCode.value !== 'RESET') return
  try {
    await resetConfigs()
    await fetchData()
    await loadConfigHistory()
    showResetModal.value = false
    resetConfirmCode.value = ''
    ElMessage.success('已恢复所有配置为默认值')
  } catch {
    ElMessage.error('重置失败，请重试')
  }
}

const exportConfigs = () => {
  const data = JSON.stringify(tableData.value, null, 2)
  const blob = new Blob([data], { type: 'application/json' })
  const url = URL.createObjectURL(blob)
  const a = document.createElement('a')
  a.href = url
  a.download = `config-backup-${new Date().toISOString().split('T')[0]}.json`
  a.click()
  URL.revokeObjectURL(url)
  ElMessage.success('导出成功')
}

onMounted(() => {
  fetchData()
  loadConfigHistory()
})
</script>

<style scoped>
.config-center {
  min-height: 100vh;
  background: linear-gradient(135deg, #f0f4f8 0%, #e8eef4 100%);
  padding: 24px;
}

/* 头部 */
.header-section {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 24px;
  padding: 24px 32px;
  background: linear-gradient(135deg, #0f172a 0%, #1e293b 50%, #0f172a 100%);
  border-radius: 20px;
  color: white;
  box-shadow: 0 8px 32px rgba(0, 0, 0, 0.15);
}

.header-left {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.main-title {
  margin: 0;
  font-size: 28px;
  font-weight: 700;
  display: flex;
  align-items: center;
  gap: 14px;
}

.title-icon {
  font-size: 32px;
  animation: iconPulse 3s ease-in-out infinite;
}

@keyframes iconPulse {
  0%, 100% { transform: scale(1); }
  50% { transform: scale(1.05); }
}

.title-subtitle {
  margin: 0;
  font-size: 14px;
  color: rgba(255, 255, 255, 0.65);
}

.header-right {
  display: flex;
  align-items: center;
  gap: 20px;
}

.mode-toggle {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 10px 20px;
  background: rgba(255, 255, 255, 0.1);
  border-radius: 10px;
  backdrop-filter: blur(10px);
}

.toggle-label {
  font-size: 13px;
  color: rgba(255, 255, 255, 0.8);
  font-weight: 500;
}

.toggle-btn {
  width: 40px;
  height: 40px;
  border: none;
  border-radius: 8px;
  background: rgba(255, 255, 255, 0.15);
  cursor: pointer;
  color: rgba(255, 255, 255, 0.8);
  transition: all 0.3s ease;
  display: flex;
  align-items: center;
  justify-content: center;
}

.toggle-btn:hover {
  background: rgba(255, 255, 255, 0.25);
}

.toggle-btn.active {
  background: linear-gradient(135deg, #4ade80 0%, #22c55e 100%);
  color: white;
  box-shadow: 0 4px 15px rgba(74, 222, 128, 0.4);
}

.header-actions {
  display: flex;
  gap: 12px;
}

/* 主内容 */
.main-content {
  display: grid;
  grid-template-columns: 1fr 360px 280px;
  gap: 20px;
}

/* 左侧面板 */
.left-panel {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.group-tabs {
  --el-tabs-card-border-color: transparent;
  --el-tabs-active-color: #1e40af;
  --el-tabs-bg-color: white;
}

.group-tabs .el-tabs__header {
  margin: 0;
  background: white;
  padding: 4px;
  border-radius: 12px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.04);
}

.group-tabs .el-tabs__item {
  border-radius: 8px;
  font-size: 14px;
  font-weight: 500;
  padding: 10px 24px;
  margin: 0 4px;
}

.group-tabs .el-tabs__item.is-active {
  background: linear-gradient(135deg, #1e40af 0%, #3b82f6 100%);
  color: white;
}

.search-bar {
  background: white;
  border-radius: 12px;
  padding: 6px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.04);
}

.search-bar .el-input {
  width: 100%;
}

.table-wrapper {
  background: white;
  border-radius: 12px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.06);
  overflow: hidden;
  flex: 1;
}

.table-wrapper .el-table {
  --el-table-header-text-color: #475569;
}

.table-wrapper .el-table th {
  background: #f8fafc;
  font-weight: 600;
  font-size: 13px;
  padding: 14px 16px;
}

.table-wrapper .el-table td {
  padding: 14px 16px;
}

.table-wrapper .el-table__row:hover {
  background: #f8fafc;
}

.modified-row {
  background: #fffbeb !important;
}

.modified-row:hover {
  background: #fef3c7 !important;
}

.name-cell {
  display: flex;
  align-items: center;
  gap: 8px;
}

.name-text {
  font-weight: 500;
  color: #1e293b;
}

.info-icon {
  color: #94a3b8;
  font-size: 14px;
  opacity: 0.6;
  cursor: help;
  transition: opacity 0.2s;
}

.info-icon:hover {
  opacity: 1;
}

.value-cell {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
}

.slider-container {
  flex: 1;
  min-width: 200px;
}

.inline-slider {
  width: 100%;
}

.inline-input {
  width: 120px;
}

.value-unit {
  font-size: 12px;
  color: #94a3b8;
  font-weight: 500;
}

.changed-badge {
  display: flex;
  align-items: center;
  gap: 4px;
  background: #f59e0b;
  color: white;
  font-size: 11px;
  padding: 3px 8px;
  border-radius: 6px;
  animation: badgePulse 2s ease-in-out infinite;
}

@keyframes badgePulse {
  0%, 100% { opacity: 1; }
  50% { opacity: 0.7; }
}

.category-tag {
  padding: 3px 10px;
  border-radius: 6px;
  font-size: 12px;
  font-weight: 500;
}

.category-weight {
  background: #dbeafe;
  color: #1d4ed8;
}

.category-walk {
  background: #dcfce7;
  color: #166534;
}

.category-poi {
  background: #fef3c7;
  color: #b45309;
}

.category-threshold {
  background: #e0e7ff;
  color: #4338ca;
}

.action-cell {
  display: flex;
  gap: 8px;
}

.reset-btn {
  color: #6366f1;
}

.reset-btn:disabled {
  color: #cbd5e1;
}

/* 底部工具栏 */
.bottom-toolbar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 18px 24px;
  background: white;
  border-radius: 12px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.06);
}

.toolbar-left {
  display: flex;
  align-items: center;
}

.changes-info {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 14px;
  color: #64748b;
}

.changes-indicator {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: #f59e0b;
  animation: indicatorPulse 2s ease-in-out infinite;
}

.changes-indicator.saved {
  background: #22c55e;
  animation: none;
}

@keyframes indicatorPulse {
  0%, 100% { box-shadow: 0 0 0 0 rgba(245, 158, 11, 0.4); }
  50% { box-shadow: 0 0 0 6px rgba(245, 158, 11, 0); }
}

.changes-count {
  font-size: 20px;
  font-weight: 700;
  color: #d97706;
}

.toolbar-right {
  display: flex;
  gap: 12px;
}

.cancel-btn {
  background: #f1f5f9;
  color: #64748b;
  border: none;
}

.cancel-btn:hover:not(:disabled) {
  background: #e2e8f0;
}

.save-btn {
  background: linear-gradient(135deg, #1e40af 0%, #3b82f6 100%);
  border: none;
  padding: 10px 24px;
  font-weight: 600;
  display: flex;
  align-items: center;
  gap: 8px;
}

.save-btn:disabled {
  background: #94a3b8 !important;
}

.btn-text {
  font-size: 14px;
}

.btn-count {
  background: rgba(255, 255, 255, 0.2);
  padding: 2px 8px;
  border-radius: 10px;
  font-size: 12px;
}

/* 状态栏 */
.status-bar {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 12px;
  padding: 12px;
  background: rgba(30, 64, 175, 0.05);
  border-radius: 8px;
  font-size: 13px;
  color: #64748b;
}

.status-divider {
  color: #cbd5e1;
}

.status-changed {
  color: #d97706;
  font-weight: 500;
}

.status-saved {
  color: #22c55e;
  font-weight: 500;
}

/* 右侧面板 */
.right-panel {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.vitality-panel, .timeline-panel {
  background: linear-gradient(135deg, #0f172a 0%, #1e293b 100%);
  border-radius: 16px;
  padding: 20px;
  color: white;
}

.panel-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 16px;
}

.panel-header h3 {
  margin: 0;
  font-size: 16px;
  font-weight: 600;
}

.live-indicator {
  display: flex;
  align-items: center;
  gap: 6px;
}

.live-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: #22c55e;
  animation: livePulse 2s ease-in-out infinite;
}

@keyframes livePulse {
  0%, 100% { box-shadow: 0 0 0 0 rgba(34, 197, 94, 0.4); }
  50% { box-shadow: 0 0 0 6px rgba(34, 197, 94, 0); }
}

.live-text {
  font-size: 12px;
  color: rgba(255, 255, 255, 0.7);
}

/* 雷达图 */
.radar-container {
  display: flex;
  justify-content: center;
  margin-bottom: 16px;
}

.radar-chart {
  width: 100%;
  max-width: 220px;
  height: auto;
}

.radar-grid {
  fill: none;
  stroke: rgba(255, 255, 255, 0.08);
  stroke-width: 1;
}

.radar-axis {
  stroke: rgba(255, 255, 255, 0.15);
  stroke-width: 1;
}

.radar-data {
  fill: rgba(74, 222, 128, 0.25);
  stroke: #4ade80;
  stroke-width: 2.5;
  transition: all 0.4s ease;
}

.radar-center {
  fill: #4ade80;
}

.radar-label {
  font-size: 11px;
  fill: rgba(255, 255, 255, 0.8);
}

.radar-value {
  font-size: 10px;
  fill: #4ade80;
  font-weight: 600;
}

/* 活力指标卡片 */
.vitality-cards {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 10px;
}

.vitality-card {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 14px;
  border-radius: 12px;
  transition: all 0.3s ease;
  position: relative;
}

.vitality-card.active {
  transform: scale(1.02);
  box-shadow: 0 4px 20px rgba(74, 222, 128, 0.3);
}

.vitality-card.green {
  background: rgba(74, 222, 128, 0.12);
  border: 1px solid rgba(74, 222, 128, 0.2);
}

.vitality-card.blue {
  background: rgba(66, 153, 225, 0.12);
  border: 1px solid rgba(66, 153, 225, 0.2);
}

.vitality-card.orange {
  background: rgba(251, 146, 60, 0.12);
  border: 1px solid rgba(251, 146, 60, 0.2);
}

.vitality-card.purple {
  background: rgba(168, 85, 247, 0.12);
  border: 1px solid rgba(168, 85, 247, 0.2);
}

.card-icon-wrapper {
  position: relative;
}

.card-icon {
  width: 40px;
  height: 40px;
  border-radius: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 20px;
  background: rgba(255, 255, 255, 0.1);
}

.card-pulse {
  position: absolute;
  top: -2px;
  right: -2px;
  width: 12px;
  height: 12px;
  border-radius: 50%;
  background: #f59e0b;
  animation: cardPulse 1.5s ease-in-out infinite;
}

@keyframes cardPulse {
  0%, 100% { transform: scale(1); opacity: 1; }
  50% { transform: scale(1.3); opacity: 0.5; }
}

.card-content {
  display: flex;
  flex-direction: column;
  flex: 1;
}

.card-label {
  font-size: 11px;
  color: rgba(255, 255, 255, 0.5);
}

.card-value {
  font-size: 18px;
  font-weight: 700;
}

.card-change {
  font-size: 11px;
  font-weight: 600;
}

.card-change.increase {
  color: #4ade80;
}

.card-change.decrease {
  color: #f87171;
}

/* 城市格子模拟器 */
.city-grid-panel {
  margin-top: 16px;
  padding-top: 16px;
  border-top: 1px solid rgba(255, 255, 255, 0.1);
}

.panel-subheader {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 12px;
}

.subheader-icon {
  font-size: 16px;
}

.subheader-title {
  font-size: 13px;
  font-weight: 500;
  color: rgba(255, 255, 255, 0.8);
}

.city-grid {
  display: grid;
  grid-template-columns: repeat(5, 1fr);
  gap: 4px;
  aspect-ratio: 1;
}

.grid-cell {
  border-radius: 4px;
  display: flex;
  align-items: center;
  justify-content: center;
  transition: all 0.3s ease;
}

.grid-cell.empty {
  background: rgba(255, 255, 255, 0.02);
}

.grid-cell.green {
  background: rgba(74, 222, 128, 0.3);
}

.grid-cell.building {
  background: rgba(148, 163, 184, 0.3);
}

.grid-cell.road {
  background: rgba(100, 116, 139, 0.4);
}

.grid-cell.poi {
  background: rgba(251, 146, 60, 0.3);
}

.cell-icon {
  font-size: 12px;
}

.grid-legend {
  display: flex;
  justify-content: center;
  gap: 16px;
  margin-top: 12px;
}

.legend-item {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 11px;
  color: rgba(255, 255, 255, 0.6);
}

.legend-dot {
  width: 8px;
  height: 8px;
  border-radius: 2px;
}

.legend-dot.green {
  background: rgba(74, 222, 128, 0.6);
}

.legend-dot.building {
  background: rgba(148, 163, 184, 0.6);
}

.legend-dot.road {
  background: rgba(100, 116, 139, 0.8);
}

.legend-dot.poi {
  background: rgba(251, 146, 60, 0.6);
}

/* 时间线 */
.timeline-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.timeline-item {
  display: flex;
  gap: 14px;
}

.timeline-line {
  display: flex;
  flex-direction: column;
  align-items: center;
  width: 28px;
}

.timeline-dot {
  width: 28px;
  height: 28px;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.1);
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 12px;
  flex-shrink: 0;
}

.timeline-dot.increase {
  background: rgba(34, 197, 94, 0.2);
  color: #22c55e;
}

.timeline-dot.decrease {
  background: rgba(248, 113, 113, 0.2);
  color: #f87171;
}

.timeline-connector {
  flex: 1;
  width: 2px;
  background: rgba(255, 255, 255, 0.1);
  margin: 4px 0;
}

.timeline-content {
  flex: 1;
  padding-bottom: 12px;
  border-bottom: 1px solid rgba(255, 255, 255, 0.08);
}

.timeline-content:last-child {
  border-bottom: none;
}

.timeline-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 4px;
}

.timeline-name {
  font-size: 14px;
  font-weight: 500;
}

.timeline-badge {
  font-size: 11px;
  padding: 2px 8px;
  border-radius: 10px;
  font-weight: 600;
}

.timeline-badge.increase {
  background: rgba(34, 197, 94, 0.2);
  color: #22c55e;
}

.timeline-badge.decrease {
  background: rgba(248, 113, 113, 0.2);
  color: #f87171;
}

.timeline-details {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 12px;
  color: rgba(255, 255, 255, 0.5);
  flex-wrap: wrap;
}

.timeline-value {
  font-weight: 600;
  color: rgba(255, 255, 255, 0.8);
}

.timeline-divider {
  color: rgba(255, 255, 255, 0.2);
}

/* 侧边栏 */
.sidebar-panel {
  background: white;
  border-radius: 12px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.06);
  padding: 20px;
  display: flex;
  flex-direction: column;
  max-height: calc(100vh - 200px);
  overflow-y: auto;
}

.sidebar-panel.empty {
  display: flex;
  align-items: center;
  justify-content: center;
  min-height: 200px;
}

.empty-hint {
  text-align: center;
  color: #94a3b8;
}

.empty-icon {
  font-size: 48px;
  margin-bottom: 12px;
  color: #cbd5e1;
}

.empty-hint p {
  margin: 0;
  font-size: 14px;
}

.empty-sub {
  font-size: 12px !important;
  margin-top: 4px !important;
  color: #cbd5e1;
}

.sidebar-header {
  margin-bottom: 16px;
  padding-bottom: 12px;
  border-bottom: 1px solid #f1f5f9;
}

.sidebar-title-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 4px;
}

.sidebar-title {
  font-size: 16px;
  font-weight: 600;
  color: #1e293b;
}

.sidebar-type {
  font-size: 12px;
  color: #94a3b8;
}

.sidebar-body {
  font-size: 13px;
}

.sidebar-section {
  margin-bottom: 20px;
}

.sidebar-section:last-child {
  margin-bottom: 0;
}

.section-title {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 13px;
  font-weight: 600;
  color: #64748b;
  margin: 0 0 10px 0;
}

.sidebar-desc {
  color: #64748b;
  line-height: 1.6;
  margin: 0;
}

.sidebar-info {
  margin-bottom: 16px;
}

.info-row {
  display: flex;
  justify-content: space-between;
  padding: 10px 0;
  border-bottom: 1px solid #f5f5f5;
}

.info-label {
  color: #94a3b8;
}

.info-value {
  color: #334155;
  font-weight: 500;
}

.info-value.highlight {
  color: #1e40af;
  font-size: 16px;
  font-weight: 600;
}

.impact-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.impact-tag {
  display: flex;
  align-items: center;
  gap: 4px;
  padding: 5px 12px;
  background: #f0fdf4;
  color: #166534;
  border-radius: 6px;
  font-size: 12px;
}

.formula-box {
  padding: 12px;
  background: #f8fafc;
  border-radius: 8px;
  font-family: monospace;
  font-size: 12px;
  color: #64748b;
  border-left: 3px solid #3b82f6;
}

/* 保存模态框 */
.save-modal-content {
  padding: 12px;
}

.modal-warning {
  display: flex;
  gap: 16px;
  padding: 16px;
  background: #fffbeb;
  border-radius: 10px;
  margin-bottom: 16px;
}

.warning-icon {
  font-size: 36px;
  color: #d97706;
}

.warning-text h3 {
  margin: 0 0 4px 0;
  font-size: 16px;
  color: #b45309;
}

.warning-text p {
  margin: 0;
  font-size: 13px;
  color: #92400e;
}

.changes-summary {
  margin-bottom: 16px;
}

.summary-stats {
  display: flex;
  gap: 24px;
}

.stat-item {
  display: flex;
  flex-direction: column;
  align-items: center;
  padding: 12px 24px;
  border-radius: 10px;
}

.stat-item.increase {
  background: #f0fdf4;
}

.stat-item.decrease {
  background: #fef2f2;
}

.stat-icon {
  font-size: 20px;
  font-weight: 700;
}

.stat-item.increase .stat-icon,
.stat-item.increase .stat-value {
  color: #16a34a;
}

.stat-item.decrease .stat-icon,
.stat-item.decrease .stat-value {
  color: #dc2626;
}

.stat-value {
  font-size: 28px;
  font-weight: 700;
}

.stat-label {
  font-size: 12px;
  color: #64748b;
}

.changes-table-wrapper {
  max-height: 320px;
  overflow-y: auto;
}

.changes-table {
  font-size: 13px;
}

.changes-table th {
  background: #f8fafc;
}

.changes-table .old-value {
  color: #94a3b8;
}

.changes-table .new-value {
  color: #1e40af;
  font-weight: 600;
}

.change-badge {
  display: flex;
  align-items: center;
  gap: 4px;
  padding: 3px 10px;
  border-radius: 6px;
  font-size: 12px;
  font-weight: 600;
}

.change-badge.increase {
  background: #f0fdf4;
  color: #16a34a;
}

.change-badge.decrease {
  background: #fef2f2;
  color: #dc2626;
}

.confirm-btn {
  background: linear-gradient(135deg, #16a34a 0%, #15803d 100%);
  border: none;
}

/* 重置模态框 */
.reset-modal-content {
  padding: 12px;
}

.reset-warning {
  display: flex;
  gap: 16px;
  padding: 20px;
  background: #fff2f0;
  border-radius: 10px;
  margin-bottom: 20px;
}

.reset-icon {
  font-size: 40px;
  color: #dc2626;
}

.reset-text h3 {
  margin: 0 0 6px 0;
  font-size: 16px;
  color: #991b1b;
}

.reset-text p {
  margin: 0;
  font-size: 13px;
  color: #b91c1c;
}

.reset-confirm {
  padding: 16px;
  background: #fafafa;
  border-radius: 8px;
}

.reset-confirm p {
  margin: 0 0 12px 0;
  font-size: 14px;
  color: #64748b;
}

.reset-confirm code {
  background: #f1f5f9;
  padding: 2px 8px;
  border-radius: 4px;
  color: #dc2626;
  font-weight: 600;
}

.confirm-input {
  width: 100%;
  margin-bottom: 8px;
}

.confirm-hint {
  font-size: 12px;
  color: #dc2626;
}

/* 历史记录抽屉 */
.history-drawer {
  height: 100%;
  display: flex;
  flex-direction: column;
}

.history-filter {
  margin-bottom: 16px;
}

.history-list {
  flex: 1;
  overflow-y: auto;
}

.history-item {
  display: flex;
  gap: 16px;
  padding: 16px 0;
  border-bottom: 1px solid #f1f5f9;
}

.history-item:last-child {
  border-bottom: none;
}

.history-date {
  display: flex;
  flex-direction: column;
  align-items: center;
  width: 50px;
}

.date-month {
  font-size: 10px;
  color: #94a3b8;
  text-transform: uppercase;
}

.date-day {
  font-size: 24px;
  font-weight: 700;
  color: #1e293b;
}

.history-content {
  flex: 1;
}

.history-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 6px;
}

.history-name {
  font-size: 14px;
  font-weight: 600;
  color: #1e293b;
}

.history-badge {
  font-size: 11px;
  padding: 2px 8px;
  border-radius: 10px;
  font-weight: 600;
}

.history-badge.increase {
  background: #dcfce7;
  color: #166534;
}

.history-badge.decrease {
  background: #fee2e2;
  color: #991b1b;
}

.history-details {
  font-size: 12px;
  color: #64748b;
  margin-bottom: 6px;
}

.history-time {
  margin-left: 8px;
  color: #94a3b8;
}

.history-values {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 12px;
}

.value-old {
  color: #94a3b8;
}

.value-arrow {
  color: #cbd5e1;
}

.value-new {
  color: #1e40af;
  font-weight: 600;
}

/* 响应式 */
@media (max-width: 1400px) {
  .main-content {
    grid-template-columns: 1fr 320px 260px;
  }
}

@media (max-width: 1200px) {
  .main-content {
    grid-template-columns: 1fr 320px;
  }
  
  .sidebar-panel {
    display: none;
  }
}

@media (max-width: 768px) {
  .config-center {
    padding: 12px;
  }
  
  .header-section {
    flex-direction: column;
    gap: 16px;
    padding: 16px;
  }
  
  .main-content {
    grid-template-columns: 1fr;
  }
  
  .vitality-cards {
    grid-template-columns: 1fr;
  }
  
  .bottom-toolbar {
    flex-direction: column;
    gap: 12px;
  }
  
  .status-bar {
    flex-wrap: wrap;
  }
}
</style>