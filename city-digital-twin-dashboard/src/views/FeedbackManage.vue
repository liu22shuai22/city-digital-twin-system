<template>
  <div class="feedback-page">
    <!-- 页面标题 -->
    <div class="page-header">
      <div class="header-left">
        <h2>反馈工单管理</h2>
        <p class="page-subtitle">智能处理用户反馈，共建美好城市</p>
      </div>
    </div>

    <!-- 统计卡片 -->
    <div class="stats-cards">
      <div 
        class="stat-card" 
        @click="filterByCard('all')"
      >
        <div class="stat-icon-wrapper total-bg">
          <span class="stat-emoji">📋</span>
        </div>
        <div class="stat-content">
          <div class="stat-value" :class="{ zero: statistics.total === 0 }">
            {{ statistics.total === 0 ? '-' : statistics.total }}
          </div>
          <div class="stat-label">总工单数</div>
          <div class="stat-trend" :class="trendClass(statistics.totalTrend)">
            <span class="trend-icon">{{ getTrendIcon(statistics.totalTrend) }}</span>
            <span>{{ statistics.totalTrend > 0 ? '+' : '' }}{{ statistics.totalTrend }}%</span>
          </div>
        </div>
      </div>
      <div 
        class="stat-card pending highlight-card" 
        @click="filterByCard('open')"
      >
        <div class="stat-icon-wrapper pending-bg">
          <span class="stat-emoji pulse">⏳</span>
        </div>
        <div class="stat-content">
          <div class="stat-value" :class="{ zero: statistics.pending === 0 }">
            {{ statistics.pending === 0 ? '-' : statistics.pending }}
          </div>
          <div class="stat-label">待处理</div>
          <div class="stat-trend" :class="trendClass(statistics.pendingTrend)">
            <span class="trend-icon">{{ getTrendIcon(statistics.pendingTrend) }}</span>
            <span>{{ statistics.pendingTrend > 0 ? '+' : '' }}{{ statistics.pendingTrend }}%</span>
          </div>
        </div>
      </div>
      <div 
        class="stat-card resolved" 
        @click="filterByCard('reviewed')"
      >
        <div class="stat-icon-wrapper resolved-bg">
          <span class="stat-emoji">✅</span>
        </div>
        <div class="stat-content">
          <div class="stat-value" :class="{ zero: statistics.resolved === 0 }">
            {{ statistics.resolved === 0 ? '-' : statistics.resolved }}
          </div>
          <div class="stat-label">已处理</div>
          <div class="stat-trend positive">
            <span class="trend-icon">✓</span>
            <span>{{ statistics.resolvedRate }}% 解决率</span>
          </div>
        </div>
      </div>
      <div 
        class="stat-card new-today" 
        @click="filterByCard('today')"
      >
        <div class="stat-icon-wrapper newtoday-bg">
          <span class="stat-emoji">✨</span>
        </div>
        <div class="stat-content">
          <div class="stat-value" :class="{ zero: statistics.newToday === 0 }">
            {{ statistics.newToday === 0 ? '-' : statistics.newToday }}
          </div>
          <div class="stat-label">今日新增</div>
          <div class="stat-trend" :class="statistics.newToday > 0 ? 'positive' : 'neutral'">
            <span class="trend-icon">{{ statistics.newToday > 0 ? '+' : '' }}</span>
            <span>{{ statistics.newToday }}</span>
          </div>
        </div>
      </div>
    </div>

    <!-- 筛选搜索区 -->
    <div class="filter-section">
      <div class="filter-row-main">
        <el-input
          v-model="searchKeyword"
          placeholder="搜索工单内容、用户或位置..."
          class="search-input"
          clearable
          @keyup.enter="fetchData"
        >
          <template #prefix>
            <el-icon><Search /></el-icon>
          </template>
        </el-input>
        <div class="filter-actions">
          <el-button type="primary" @click="fetchData" size="small">
            <el-icon><Search /></el-icon>
            查询
          </el-button>
          <el-button @click="resetFilters" size="small">
            <el-icon><Refresh /></el-icon>
            重置
          </el-button>
        </div>
        <el-button text class="export-btn" @click="exportExcel">
          <el-icon><Download /></el-icon>
          导出
        </el-button>
      </div>
      
      <div class="filter-toggle" @click="showAdvancedFilters = !showAdvancedFilters">
        <span class="toggle-text">{{ showAdvancedFilters ? '收起筛选' : '展开筛选' }}</span>
        <el-icon :class="{ rotated: showAdvancedFilters }"><ArrowDown /></el-icon>
      </div>
      
      <div class="filter-row-secondary" v-show="showAdvancedFilters">
        <el-select v-model="filterCategory" placeholder="所有分类" clearable size="small">
          <el-option label="所有分类" value="" />
          <el-option label="建议" value="suggestion" />
          <el-option label="Bug反馈" value="bug" />
          <el-option label="咨询" value="consult" />
          <el-option label="投诉" value="complaint" />
        </el-select>
        <el-select v-model="filterStatus" placeholder="全部状态" clearable size="small">
          <el-option label="全部状态" value="" />
          <el-option label="待处理" value="open" />
          <el-option label="已处理" value="reviewed" />
          <el-option label="已关闭" value="closed" />
        </el-select>
        <el-date-picker
          v-model="dateRange"
          type="daterange"
          range-separator="至"
          start-placeholder="开始日期"
          end-placeholder="结束日期"
          value-format="yyyy-MM-dd"
          style="width: 240px"
          size="small"
        />
      </div>
    </div>

    <!-- 主内容区 -->
    <div class="main-content">
      <!-- 表格区域 -->
      <div class="table-section">
        <div class="table-wrapper">
          <!-- 工具栏 -->
          <div class="toolbar" v-if="selectedRows.length > 0">
            <div class="selected-info">
              <span class="selected-badge">{{ selectedRows.length }}</span>
              <span>项已选中</span>
            </div>
            <div class="toolbar-actions">
              <el-button type="primary" @click="batchProcess">
                <el-icon><Operation /></el-icon>
                批量处理
              </el-button>
            </div>
          </div>

          <!-- 表格 -->
          <el-table
            :data="tableData"
            style="width: 100%"
            v-loading="loading"
            empty-text="暂无工单"
            :row-class-name="tableRowClassName"
            @selection-change="handleSelectionChange"
          >
            <el-table-column type="selection" width="48" />
            <el-table-column prop="id" label="ID" width="72" align="center">
              <template #default="{ row }">
                <span 
                  class="id-link" 
                  @click="openDetailDrawer(row)"
                >#{{ row.id }}</span>
              </template>
            </el-table-column>
            <el-table-column prop="userToken" label="用户" width="120" show-overflow-tooltip />
            <el-table-column prop="category" label="分类" width="100" align="center">
              <template #default="{ row }">
                <span class="category-tag">{{ categoryLabel(row.category) }}</span>
              </template>
            </el-table-column>
            <el-table-column prop="address" label="位置" width="200">
              <template #default="{ row }">
                <div class="location-cell">
                  <el-icon class="location-icon"><Location /></el-icon>
                  <span class="location-text">{{ row.address || '未填写' }}</span>
                  <el-popover
                    placement="top"
                    width="320"
                    trigger="hover"
                    :content="getMapPreview(row)"
                  >
                    <template #reference>
                      <el-button text class="map-preview-btn">
                        <el-icon><MapLocation /></el-icon>
                        <span class="preview-text">预览</span>
                      </el-button>
                    </template>
                  </el-popover>
                </div>
              </template>
            </el-table-column>
            <el-table-column prop="content" label="反馈内容" width="320">
              <template #default="{ row }">
                <div class="content-wrapper">
                  <div v-if="expandedContent.includes(row.id)" class="content-full">
                    {{ row.content }}
                  </div>
                  <div v-else class="content-summary">
                    <span class="summary-text">{{ getSummary(row) }}</span>
                    <el-button 
                      text 
                      size="small" 
                      class="expand-btn"
                      @click="toggleExpand(row.id)"
                    >
                      <el-icon><component :is="icons.ArrowDown" /></el-icon>
                      展开
                    </el-button>
                  </div>
                </div>
              </template>
            </el-table-column>
            <el-table-column prop="createdAt" label="提交时间" width="160" align="center" />
            <el-table-column prop="status" label="状态" width="100" align="center">
              <template #default="{ row }">
                <el-tag
                  :type="statusTagType(row.status)"
                  class="status-tag"
                  effect="light"
                >
                  <el-icon class="tag-icon"><component :is="statusIcon(row.status)" /></el-icon>
                  {{ statusLabel(row.status) }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="140" align="center" fixed="right">
              <template #default="{ row }">
                <div class="action-buttons">
                  <el-tooltip content="查看详情" placement="top">
                    <el-button
                      text
                      type="primary"
                      class="action-btn"
                      @click="openDetailDrawer(row)"
                    >
                      <el-icon :size="16"><View /></el-icon>
                    </el-button>
                  </el-tooltip>
                  <el-tooltip content="AI拟稿" placement="top">
                    <el-button
                      text
                      type="warning"
                      class="action-btn ai-btn"
                      @click="generateAIReply(row)"
                      :loading="aiLoading === row.id"
                    >
                      <span class="ai-icon">🤖</span>
                    </el-button>
                  </el-tooltip>
                  <el-popover
                    placement="bottom"
                    trigger="click"
                    :content="getQuickMenu(row)"
                  >
                    <template #reference>
                      <el-button text class="action-btn">
                        <el-icon :size="16"><MoreFilled /></el-icon>
                      </el-button>
                    </template>
                  </el-popover>
                </div>
              </template>
            </el-table-column>
          </el-table>
        </div>

        <!-- 分页器 -->
        <div class="pagination-wrapper">
          <div class="pagination-info">
            共 <span class="total-num">{{ total }}</span> 条记录
          </div>
          <el-pagination
            v-model:current-page="currentPage"
            v-model:page-size="pageSize"
            :total="total"
            :page-sizes="[10, 20, 50, 100]"
            :pager-count="5"
            layout="prev, pager, next, sizes"
            @size-change="fetchData"
            @current-change="fetchData"
          />
        </div>
      </div>

      <!-- 趋势图区域 -->
      <div v-if="total <= 5 || showTrend" class="trend-section">
        <div class="trend-card">
          <div class="trend-header">
            <div class="trend-title-wrapper">
              <h3 class="trend-title">
                <el-icon><TrendCharts /></el-icon>
                空间趋势分析
              </h3>
              <span class="data-range-tag">
                <el-icon><MapLocation /></el-icon>
                全量数据趋势
              </span>
            </div>
            <p class="trend-desc">最近7天工单数量变化趋势</p>
          </div>
          
          <!-- 图表区域 -->
          <div class="chart-container" v-if="weeklyTotal > 0">
            <div class="mini-chart">
              <div class="chart-bars">
                <div 
                  v-for="(item, index) in trendData" 
                  :key="index"
                  class="bar-wrapper"
                >
                  <div 
                    class="bar-container"
                  >
                    <div 
                      class="bar" 
                      :style="{ height: (item.value / maxTrendValue * 100) + '%' }"
                      :class="{ highlight: item.isToday }"
                    >
                      <span class="bar-value">{{ item.value }}</span>
                    </div>
                  </div>
                  <span class="bar-label">{{ item.label }}</span>
                </div>
              </div>
              <div class="chart-grid">
                <span>{{ maxTrendValue }}</span>
                <span>{{ Math.round(maxTrendValue * 0.75) }}</span>
                <span>{{ Math.round(maxTrendValue * 0.5) }}</span>
                <span>{{ Math.round(maxTrendValue * 0.25) }}</span>
                <span>0</span>
              </div>
            </div>
          </div>
          
          <!-- 空数据提示 -->
          <div v-else class="empty-chart">
            <div class="empty-icon">📊</div>
            <p class="empty-text">暂无趋势数据</p>
            <p class="empty-hint">数据积累中，明日查看趋势</p>
          </div>
          
          <!-- 底部统计卡片 -->
          <div class="trend-summary">
            <div class="summary-card">
              <div class="summary-icon" style="background: rgba(66, 153, 225, 0.15);">📋</div>
              <div class="summary-content">
                <span class="summary-label">本周工单</span>
                <div class="summary-value-row">
                  <span class="summary-value">{{ weeklyTotal }}</span>
                  <span class="summary-trend positive">↑</span>
                </div>
              </div>
            </div>
            <div class="summary-card">
              <div class="summary-icon" style="background: rgba(52, 211, 153, 0.15);">📈</div>
              <div class="summary-content">
                <span class="summary-label">日均工单</span>
                <div class="summary-value-row">
                  <span class="summary-value">{{ dailyAvg }}</span>
                  <span class="summary-trend positive">↑</span>
                </div>
              </div>
            </div>
            <div class="summary-card">
              <div class="summary-icon" style="background: rgba(251, 146, 60, 0.15);">🔥</div>
              <div class="summary-content">
                <span class="summary-label">峰值日</span>
                <div class="summary-value-row">
                  <span class="summary-value">{{ peakDate }}</span>
                  <span class="summary-trend neutral">-</span>
                </div>
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>

    <!-- 详情侧边栏 -->
    <el-drawer
      v-model="drawerVisible"
      title="工单详情"
      direction="rtl"
      size="420px"
      class="detail-drawer"
    >
      <div v-if="currentRow" class="drawer-content">
        <!-- 头部信息 -->
        <div class="drawer-header">
          <div class="drawer-title">
            <span class="drawer-id">#{{ currentRow.id }}</span>
            <el-tag :type="statusTagType(currentRow.status)" effect="dark">
              {{ statusLabel(currentRow.status) }}
            </el-tag>
          </div>
          <div class="drawer-meta">
            <span class="meta-item">
              <el-icon><User /></el-icon>
              {{ currentRow.userToken || '匿名用户' }}
            </span>
            <span class="meta-item">
              <el-icon><Calendar /></el-icon>
              {{ formatDate(currentRow.createdAt) }}
            </span>
          </div>
        </div>

        <!-- 工单信息 -->
        <div class="drawer-section">
          <div class="section-row">
            <span class="section-label">分类</span>
            <span class="category-tag">{{ categoryLabel(currentRow.category) }}</span>
          </div>
          <div class="section-row">
            <span class="section-label">位置</span>
            <span class="location-value">
              <el-icon><Location /></el-icon>
              {{ currentRow.address || '未填写' }}
            </span>
          </div>
          <div class="section-row">
            <span class="section-label">反馈内容</span>
            <div class="content-box">{{ currentRow.content }}</div>
          </div>
          <div v-if="currentRow.imageUrl" class="section-row">
            <span class="section-label">图片</span>
            <el-image
              :src="imageUrl(currentRow.imageUrl)"
              fit="contain"
              class="drawer-image"
            />
          </div>
        </div>

        <!-- 处理日志 -->
        <div class="drawer-section">
          <div class="section-header">
            <h4>
              <el-icon><Message /></el-icon>
              处理日志
            </h4>
          </div>
          <div class="timeline-container">
            <el-timeline>
              <el-timeline-item
                v-for="(log, index) in processingLogs"
                :key="index"
                :timestamp="log.time"
                :type="log.type"
              >
                <div class="log-content">
                  <span class="log-actor">{{ log.actor }}</span>
                  <span class="log-text">{{ log.text }}</span>
                </div>
              </el-timeline-item>
            </el-timeline>
          </div>
        </div>

        <!-- AI 回复草稿 -->
        <div v-if="aiReply" class="ai-reply-box">
          <div class="ai-header">
            <span class="ai-badge">🤖 AI 建议回复</span>
            <el-button text size="small" @click="aiReply = ''">关闭</el-button>
          </div>
          <div class="ai-content">{{ aiReply }}</div>
          <div class="ai-actions">
            <el-button type="primary" @click="sendAIReply">确认发送</el-button>
            <el-button @click="regenerateAIReply">重新生成</el-button>
          </div>
        </div>

        <!-- 快捷回复输入 -->
        <div class="reply-input">
          <textarea
            v-model="replyContent"
            placeholder="输入处理意见..."
            rows="3"
            class="reply-textarea"
          />
          <div class="reply-actions">
            <el-button text icon="Paperclip">附件</el-button>
            <el-button type="primary" @click="submitReply">提交处理</el-button>
          </div>
        </div>
      </div>
    </el-drawer>

    <!-- 批量处理弹窗 -->
    <el-dialog
      v-model="batchDialogVisible"
      title="批量处理"
      width="400px"
    >
      <div class="batch-content">
        <div class="batch-icon">
          <el-icon :size="48" color="#409eff"><Operation /></el-icon>
        </div>
        <p class="batch-title">确认批量处理 {{ selectedRows.length }} 条工单？</p>
        <p class="batch-desc">请选择要执行的操作</p>
        <el-radio-group v-model="batchStatus" class="batch-radio-group">
          <el-radio value="reviewed">标记为已处理</el-radio>
          <el-radio value="closed">标记为已关闭</el-radio>
        </el-radio-group>
      </div>
      <template #footer>
        <el-button @click="batchDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="confirmBatchProcess">确认处理</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted, computed } from 'vue'
import { getFeedbacks, updateFeedback, generateAIReply as generateAIReplyApi } from '@/api/admin'
import type { PublicFeedbackRow } from '@/api/types'
import { ElMessage } from 'element-plus'
import {
  DataBoard,
  Clock,
  CircleCheck,
  TrendCharts,
  Search,
  Refresh,
  Download,
  Location,
  MapLocation,
  View,
  Check,
  WarningFilled,
  CollectionTag,
  Calendar,
  User,
  Document,
  Picture,
  Close,
  ArrowRight,
  ArrowDown,
  Operation,
  Message,
  MoreFilled,
} from '@element-plus/icons-vue'

const icons = {
  DataBoard,
  Clock,
  CircleCheck,
  TrendCharts,
  Search,
  Refresh,
  Download,
  Location,
  MapLocation,
  View,
  Check,
  WarningFilled,
  CollectionTag,
  Calendar,
  User,
  Document,
  Picture,
  Close,
  ArrowRight,
  ArrowDown,
  Operation,
  Message,
  MoreFilled,
}

// 状态
const loading = ref(false)
const aiLoading = ref<number | null>(null)
const searchKeyword = ref('')
const showTrend = ref(true)
const showAdvancedFilters = ref(true)
const filterCategory = ref('')
const filterStatus = ref('')
const dateRange = ref<string[]>([])
const tableData = ref<PublicFeedbackRow[]>([])
const currentPage = ref(1)
const pageSize = ref(10)
const total = ref(0)
const selectedRows = ref<PublicFeedbackRow[]>([])
const expandedContent = ref<number[]>([])

// 侧边栏
const drawerVisible = ref(false)
const currentRow = ref<PublicFeedbackRow | null>(null)
const replyContent = ref('')
const aiReply = ref('')

// 统计数据
const statistics = reactive({
  total: 0,
  pending: 0,
  resolved: 0,
  newToday: 0,
  totalTrend: 12,
  pendingTrend: -5,
  resolvedRate: 78,
})

// 趋势数据
const trendData = ref([
  { label: '周一', value: 12, isToday: false },
  { label: '周二', value: 8, isToday: false },
  { label: '周三', value: 15, isToday: false },
  { label: '周四', value: 6, isToday: false },
  { label: '周五', value: 18, isToday: false },
  { label: '周六', value: 9, isToday: false },
  { label: '周日', value: 14, isToday: true },
])

// 处理日志
const processingLogs = ref([
  { actor: '系统', text: '工单已创建，等待处理', time: '2026-06-01 14:30', type: 'primary' },
  { actor: '管理员A', text: '已查看工单，标记为待处理', time: '2026-06-02 10:00', type: 'success' },
  { actor: '系统', text: '工单已转交至绿化组', time: '2026-06-02 10:30', type: 'info' },
])

const batchDialogVisible = ref(false)
const batchStatus = ref('reviewed')

// 计算属性
const maxTrendValue = computed(() => Math.max(...trendData.value.map((d) => d.value)))
const weeklyTotal = computed(() => trendData.value.reduce((sum, d) => sum + d.value, 0))
const dailyAvg = computed(() => Math.round(weeklyTotal.value / 7))
const peakDate = computed(() => {
  const max = trendData.value.reduce((prev, curr) => (prev.value > curr.value ? prev : curr))
  return max.label
})

// 方法
const statusLabel = (status: string) => {
  if (status === 'reviewed') return '已处理'
  if (status === 'closed') return '已关闭'
  return '待处理'
}

const statusTagType = (status: string) => {
  if (status === 'reviewed') return 'success'
  if (status === 'closed') return 'info'
  return 'danger'
}

const statusIcon = (status: string) => {
  if (status === 'reviewed') return CircleCheck
  if (status === 'closed') return Close
  return WarningFilled
}

const categoryLabel = (category: string) => {
  const labels: Record<string, string> = {
    suggestion: '建议',
    bug: 'Bug反馈',
    consult: '咨询',
    complaint: '投诉',
  }
  return labels[category] || category
}

const imageUrl = (url: string) => {
  if (!url) return ''
  if (url.startsWith('http')) return url
  return url.startsWith('/') ? url : `/${url}`
}

const formatDate = (dateStr: string) => {
  if (!dateStr) return ''
  const date = new Date(dateStr)
  return date.toLocaleString('zh-CN', {
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit',
  })
}

const trendClass = (value: number) => {
  if (value > 0) return 'positive'
  if (value < 0) return 'negative'
  return 'neutral'
}

const getTrendIcon = (value: number) => {
  if (value > 0) return '↑'
  if (value < 0) return '↓'
  return '→'
}

const filterByCard = (type: string) => {
  if (type === 'all') {
    filterStatus.value = ''
  } else if (type === 'today') {
    const today = new Date().toISOString().split('T')[0]
    dateRange.value = [today, today]
  } else {
    filterStatus.value = type
  }
  currentPage.value = 1
  fetchData()
}

const tableRowClassName = ({ rowIndex }: { rowIndex: number }) => {
  return rowIndex % 2 === 0 ? 'even-row' : 'odd-row'
}

// AI摘要生成
const getSummary = (row: PublicFeedbackRow) => {
  if (!row.content || row.content.length <= 30) return row.content
  return row.content.slice(0, 30) + '...'
}

const toggleExpand = (id: number) => {
  const index = expandedContent.value.indexOf(id)
  if (index > -1) {
    expandedContent.value.splice(index, 1)
  } else {
    expandedContent.value.push(id)
  }
}

const getMapPreview = (row: PublicFeedbackRow) => {
  return `<div style="width: 300px; height: 200px; background: #f5f7fa; border-radius: 8px; display: flex; align-items: center; justify-content: center; color: #606266; font-size: 14px;">
    <div style="text-align: center;">
      <div style="font-size: 32px; margin-bottom: 8px;">🗺️</div>
      <div>${row.address || '位置信息'}</div>
      <div style="font-size: 12px; color: #909399; margin-top: 4px;">点击查看详情</div>
    </div>
  </div>`
}

const getQuickMenu = (row: PublicFeedbackRow) => {
  return `<div style="padding: 8px;">
    <button style="display: block; width: 100%; padding: 8px 12px; text-align: left; border: none; background: transparent; cursor: pointer; color: #606266;" 
            onclick="document.dispatchEvent(new CustomEvent('quickProcess', { detail: ${row.id} }))">
      <span style="margin-right: 8px;">✓</span>标记已处理
    </button>
    <button style="display: block; width: 100%; padding: 8px 12px; text-align: left; border: none; background: transparent; cursor: pointer; color: #606266;" 
            onclick="document.dispatchEvent(new CustomEvent('quickClose', { detail: ${row.id} }))">
      <span style="margin-right: 8px;">✕</span>关闭工单
    </button>
  </div>`
}

// AI拟稿
const generateAIReply = async (row: PublicFeedbackRow) => {
  aiLoading.value = row.id
  try {
    const res = await generateAIReplyApi(row.id)
    aiReply.value = res.content
    ElMessage.success('AI回复已生成')
  } catch (error) {
    ElMessage.error('生成失败，请重试')
    console.error('AI生成失败:', error)
  } finally {
    aiLoading.value = null
  }
}

const regenerateAIReply = () => {
  if (currentRow.value) {
    generateAIReply(currentRow.value)
  }
}

const sendAIReply = () => {
  if (!currentRow.value || !aiReply.value.trim()) return
  processingLogs.value.push({
    actor: '系统',
    text: `AI回复已发送：${aiReply.value.slice(0, 20)}...`,
    time: new Date().toLocaleString('zh-CN'),
    type: 'success',
  })
  updateFeedback(currentRow.value.id, { status: 'reviewed', resultDesc: aiReply.value })
  aiReply.value = ''
  ElMessage.success('回复已发送')
  fetchData()
}

// 详情侧边栏
const openDetailDrawer = (row: PublicFeedbackRow) => {
  currentRow.value = row
  drawerVisible.value = true
}

const submitReply = () => {
  if (!replyContent.value.trim() || !currentRow.value) return
  processingLogs.value.push({
    actor: '当前管理员',
    text: replyContent.value,
    time: new Date().toLocaleString('zh-CN'),
    type: 'success',
  })
  updateFeedback(currentRow.value.id, { status: 'reviewed', resultDesc: replyContent.value })
  replyContent.value = ''
  ElMessage.success('处理意见已记录')
  fetchData()
}

// 数据获取
const fetchData = async () => {
  loading.value = true
  try {
    const res = await getFeedbacks({
      page: currentPage.value,
      size: pageSize.value,
      status: filterStatus.value || undefined,
    })
    tableData.value = res.records || []
    total.value = res.total || 0
    updateStatistics(res.records || [])
  } catch {
    tableData.value = []
    total.value = 0
  } finally {
    loading.value = false
  }
}

const updateStatistics = (data: PublicFeedbackRow[]) => {
  statistics.total = total.value
  statistics.pending = data.filter((r) => r.status === 'open').length
  statistics.resolved = data.filter((r) => r.status === 'reviewed').length
  const today = new Date().toDateString()
  statistics.newToday = data.filter(
    (r) => new Date(r.createdAt).toDateString() === today
  ).length
}

const resetFilters = () => {
  searchKeyword.value = ''
  filterCategory.value = ''
  filterStatus.value = ''
  dateRange.value = []
  currentPage.value = 1
  fetchData()
}

const handleSelectionChange = (val: PublicFeedbackRow[]) => {
  selectedRows.value = val
}

const quickProcess = async (id: number) => {
  try {
    await updateFeedback(id, { status: 'reviewed' })
    ElMessage.success('已标记为已处理')
    fetchData()
  } catch {
    ElMessage.error('操作失败')
  }
}

const batchProcess = () => {
  if (selectedRows.value.length === 0) return
  batchDialogVisible.value = true
}

const confirmBatchProcess = async () => {
  if (selectedRows.value.length === 0) return
  try {
    for (const row of selectedRows.value) {
      await updateFeedback(row.id, { status: batchStatus.value })
    }
    ElMessage.success(`已批量处理 ${selectedRows.value.length} 条工单`)
    batchDialogVisible.value = false
    selectedRows.value = []
    fetchData()
  } catch {
    ElMessage.error('批量处理失败')
  }
}

const exportExcel = () => {
  ElMessage.info('导出功能开发中')
}

// 监听快捷操作
onMounted(() => {
  fetchData()
  
  document.addEventListener('quickProcess', (e: Event) => {
    const detail = (e as CustomEvent).detail
    quickProcess(detail)
  })
  
  document.addEventListener('quickClose', (e: Event) => {
    const detail = (e as CustomEvent).detail
    updateFeedback(detail, { status: 'closed' })
    fetchData()
  })
})
</script>

<style scoped>
.feedback-page {
  padding: 24px;
  background: #f5f7fa;
  min-height: calc(100vh - 60px);
  transition: padding 0.3s ease;
}

/* 页面标题 */
.page-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  margin-bottom: 20px;
}

.header-left h2 {
  font-size: 24px;
  font-weight: 600;
  margin: 0 0 4px 0;
  color: #1a1a1a;
}

.page-subtitle {
  color: #8c8c8c;
  font-size: 14px;
  margin: 0;
}

/* 统计卡片 */
.stats-cards {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 16px;
  margin-bottom: 20px;
}

.stat-card {
  background: #fff;
  border-radius: 16px;
  padding: 24px;
  display: flex;
  align-items: center;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.04);
  transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
  cursor: pointer;
  position: relative;
  overflow: hidden;
}

.stat-card:hover {
  transform: translateY(-4px);
  box-shadow: 0 8px 24px rgba(0, 0, 0, 0.12);
}

.stat-card:active {
  transform: translateY(-2px);
}

/* 待处理卡片高亮 */
.stat-card.highlight-card {
  background: linear-gradient(135deg, #fff5f5 0%, #fff 100%);
  border-left: 4px solid #ff9a9e;
}

.stat-icon-wrapper {
  width: 56px;
  height: 56px;
  border-radius: 16px;
  display: flex;
  align-items: center;
  justify-content: center;
  margin-right: 20px;
  flex-shrink: 0;
  backdrop-filter: blur(8px);
}

/* 总工单数 - 深蓝色底衬 */
.stat-icon-wrapper.total-bg {
  background: rgba(66, 103, 178, 0.18);
}

/* 待处理 - 橙色/琥珀色底衬 */
.stat-icon-wrapper.pending-bg {
  background: rgba(251, 146, 60, 0.18);
}

/* 已处理 - 薄荷绿/翠绿色底衬 */
.stat-icon-wrapper.resolved-bg {
  background: rgba(52, 211, 153, 0.18);
}

/* 今日新增 - 淡紫色/青色底衬 */
.stat-icon-wrapper.newtoday-bg {
  background: rgba(139, 92, 246, 0.18);
}

.stat-emoji {
  font-size: 28px;
  line-height: 1;
}

.stat-emoji.pulse {
  animation: pulse 2s ease-in-out infinite;
}

@keyframes pulse {
  0%, 100% { transform: scale(1); opacity: 1; }
  50% { transform: scale(1.1); opacity: 0.85; }
}

.stat-content {
  flex: 1;
  display: flex;
  flex-direction: column;
}

.stat-value {
  font-size: 36px;
  font-weight: 700;
  color: #1a1a1a;
  line-height: 1.1;
  margin-bottom: 4px;
  transition: all 0.3s ease;
}

.stat-value.zero {
  font-size: 18px;
  font-weight: 400;
  color: #909399;
}

.stat-label {
  font-size: 12px;
  color: #8c8c8c;
  margin-bottom: 6px;
  text-transform: capitalize;
}

.stat-trend {
  display: flex;
  align-items: center;
  gap: 4px;
  font-size: 12px;
}

.trend-icon {
  font-size: 10px;
}

.stat-trend.positive {
  color: #67c23a;
}

.stat-trend.positive .trend-icon {
  color: #67c23a;
}

.stat-trend.negative {
  color: #f56c6c;
}

.stat-trend.negative .trend-icon {
  color: #f56c6c;
}

.stat-trend.neutral {
  color: #909399;
}

/* 筛选区 */
.filter-section {
  background: #fafafa;
  border-radius: 12px;
  padding: 12px 16px;
  margin-bottom: 16px;
  border: 1px solid #f0f0f0;
}

.filter-row-main {
  display: flex;
  gap: 12px;
  align-items: center;
}

.search-input {
  flex: 1;
  max-width: 600px;
}

.filter-actions {
  display: flex;
  gap: 8px;
}

.export-btn {
  margin-left: auto;
  color: #606266;
}

/* 收起/展开切换 */
.filter-toggle {
  display: flex;
  align-items: center;
  justify-content: flex-end;
  gap: 6px;
  padding: 8px 0 4px;
  margin-top: 4px;
  color: #606266;
  font-size: 12px;
  cursor: pointer;
  transition: color 0.2s;
}

.filter-toggle:hover {
  color: #409eff;
}

.toggle-text {
  font-size: 12px;
}

.filter-toggle .rotated {
  transform: rotate(180deg);
  transition: transform 0.2s;
}

.filter-row-secondary {
  display: flex;
  gap: 12px;
  align-items: center;
  padding-top: 8px;
  border-top: 1px dashed #e8e8e8;
  margin-top: 4px;
}

.filter-row-secondary :deep(.el-select) {
  width: 140px;
}

/* 主内容区 */
.main-content {
  display: grid;
  gap: 16px;
}

.table-section {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.table-wrapper {
  background: #fff;
  border-radius: 12px;
  overflow: hidden;
  box-shadow: 0 1px 4px rgba(0, 0, 0, 0.04);
}

/* 工具栏 */
.toolbar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 12px 20px;
  background: #ecf5ff;
  border-bottom: 1px solid #d9ecff;
}

.selected-info {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 14px;
  color: #409eff;
}

.selected-badge {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-width: 24px;
  height: 24px;
  padding: 0 8px;
  background: #409eff;
  color: #fff;
  border-radius: 12px;
  font-size: 13px;
  font-weight: 600;
}

/* 表格样式 */
:deep(.el-table__header th) {
  background: #fafafa !important;
  color: #606266;
  font-weight: 600;
  font-size: 13px;
}

:deep(.el-table__row:hover) {
  background: #f5f7fa !important;
}

:deep(.el-table .cell) {
  padding: 10px 12px;
}

.id-link {
  color: #409eff;
  cursor: pointer;
  font-weight: 600;
}

.id-link:hover {
  text-decoration: underline;
}

.category-tag {
  display: inline-block;
  padding: 2px 10px;
  background: #ecf5ff;
  color: #409eff;
  border-radius: 4px;
  font-size: 12px;
}

.location-cell {
  display: flex;
  align-items: center;
  gap: 6px;
  overflow: hidden;
}

.location-icon {
  color: #f56c6c;
  font-size: 14px;
  flex-shrink: 0;
}

.location-text {
  flex: 1;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.map-preview-btn {
  flex-shrink: 0;
  padding: 0;
  margin-left: 4px;
}

.preview-text {
  font-size: 12px;
  margin-left: 2px;
}

.content-wrapper {
  display: flex;
  flex-direction: column;
}

.content-summary {
  display: flex;
  align-items: center;
  gap: 8px;
}

.summary-text {
  flex: 1;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-size: 13px;
  color: #606266;
}

.expand-btn {
  flex-shrink: 0;
  padding: 0;
}

.content-full {
  font-size: 13px;
  color: #606266;
  line-height: 1.6;
  white-space: pre-wrap;
}

.status-tag {
  display: inline-flex;
  align-items: center;
  gap: 4px;
}

.action-buttons {
  display: flex;
  gap: 4px;
  justify-content: center;
}

.action-btn {
  padding: 4px;
}

.ai-btn {
  font-size: 16px;
}

.ai-icon {
  font-size: 16px;
}

/* 分页 */
.pagination-wrapper {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 16px 20px;
  background: #fff;
  border-radius: 12px;
  box-shadow: 0 1px 4px rgba(0, 0, 0, 0.04);
}

.pagination-info {
  color: #606266;
  font-size: 14px;
}

.total-num {
  font-weight: 600;
  color: #409eff;
}

/* 趋势图区域 */
.trend-section {
  margin-top: -16px;
}

.trend-card {
  background: #fff;
  border-radius: 12px;
  padding: 20px;
  box-shadow: 0 1px 4px rgba(0, 0, 0, 0.04);
}

.trend-header {
  margin-bottom: 20px;
}

.trend-title-wrapper {
  display: flex;
  align-items: center;
  gap: 12px;
}

.trend-title {
  font-size: 16px;
  font-weight: 600;
  color: #1a1a1a;
  margin: 0;
}

.data-range-tag {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  padding: 4px 10px;
  background: rgba(66, 103, 178, 0.1);
  color: #4267b2;
  border-radius: 12px;
  font-size: 12px;
}

.trend-desc {
  font-size: 13px;
  color: #8c8c8c;
  margin: 4px 0 0 0;
}

.mini-chart {
  display: flex;
  gap: 16px;
  padding-bottom: 20px;
  border-bottom: 1px solid #f0f0f0;
}

.chart-grid {
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  font-size: 10px;
  color: #c0c4cc;
  min-width: 30px;
}

.chart-bars {
  flex: 1;
  display: flex;
  justify-content: space-around;
  align-items: flex-end;
  height: 140px;
  padding-left: 10px;
}

.bar-wrapper {
  display: flex;
  flex-direction: column;
  align-items: center;
  flex: 1;
}

.bar-container {
  display: flex;
  flex-direction: column;
  align-items: center;
  height: 100%;
  justify-content: flex-end;
}

.bar {
  width: 32px;
  background: linear-gradient(180deg, #667eea 0%, #764ba2 100%);
  border-radius: 6px 6px 0 0;
  position: relative;
  transition: all 0.3s ease;
  min-height: 4px;
}

.bar.highlight {
  background: linear-gradient(180deg, #43e97b 0%, #38f9d7 100%);
}

.bar:hover {
  opacity: 0.8;
  transform: scaleX(1.1);
}

.bar-value {
  position: absolute;
  top: -24px;
  left: 50%;
  transform: translateX(-50%);
  font-size: 11px;
  font-weight: 600;
  color: #606266;
  white-space: nowrap;
}

.bar-label {
  font-size: 12px;
  color: #8c8c8c;
  margin-top: 10px;
}

/* 空图表状态 */
.empty-chart {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 40px 0;
  border-bottom: 1px solid #f0f0f0;
}

.empty-icon {
  font-size: 48px;
  margin-bottom: 12px;
  opacity: 0.6;
}

.empty-text {
  font-size: 14px;
  color: #606266;
  margin: 0 0 4px 0;
}

.empty-hint {
  font-size: 12px;
  color: #c0c4cc;
  margin: 0;
}

/* 底部统计卡片 */
.trend-summary {
  display: flex;
  justify-content: space-between;
  padding-top: 20px;
  gap: 16px;
}

.summary-card {
  flex: 1;
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 14px 16px;
  background: #fafafa;
  border-radius: 10px;
  transition: all 0.2s ease;
}

.summary-card:hover {
  background: #f5f7fa;
  transform: translateY(-2px);
}

.summary-icon {
  width: 40px;
  height: 40px;
  border-radius: 10px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 20px;
}

.summary-content {
  flex: 1;
  display: flex;
  flex-direction: column;
}

.summary-label {
  font-size: 12px;
  color: #8c8c8c;
}

.summary-value-row {
  display: flex;
  align-items: baseline;
  gap: 6px;
  margin-top: 2px;
}

.summary-value {
  font-size: 24px;
  font-weight: 700;
  color: #1a1a1a;
}

.summary-trend {
  font-size: 14px;
  font-weight: 600;
}

.summary-trend.positive {
  color: #67c23a;
}

.summary-trend.negative {
  color: #f56c6c;
}

.summary-trend.neutral {
  color: #909399;
}

/* 侧边栏 */
.detail-drawer {
  padding: 20px;
}

.drawer-header {
  padding-bottom: 20px;
  border-bottom: 1px solid #f0f0f0;
  margin-bottom: 20px;
}

.drawer-title {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 12px;
}

.drawer-id {
  font-size: 20px;
  font-weight: 700;
  color: #1a1a1a;
}

.drawer-meta {
  display: flex;
  gap: 20px;
}

.meta-item {
  display: flex;
  align-items: center;
  gap: 6px;
  color: #8c8c8c;
  font-size: 13px;
}

.drawer-section {
  margin-bottom: 20px;
}

.section-header {
  margin-bottom: 12px;
}

.section-header h4 {
  font-size: 14px;
  font-weight: 600;
  color: #606266;
  margin: 0;
}

.section-row {
  margin-bottom: 16px;
}

.section-label {
  font-size: 12px;
  color: #8c8c8c;
  margin-bottom: 4px;
  display: block;
}

.location-value {
  display: flex;
  align-items: center;
  gap: 6px;
}

.content-box {
  background: #f9f9f9;
  padding: 12px;
  border-radius: 8px;
  font-size: 14px;
  line-height: 1.6;
  color: #333;
}

.drawer-image {
  max-width: 100%;
  max-height: 200px;
  border-radius: 8px;
}

.timeline-container {
  max-height: 200px;
  overflow-y: auto;
}

.log-content {
  display: flex;
  gap: 8px;
}

.log-actor {
  font-weight: 600;
  color: #409eff;
}

.log-text {
  color: #606266;
}

/* AI回复框 */
.ai-reply-box {
  background: #f6ffed;
  border: 1px solid #b7eb8f;
  border-radius: 8px;
  padding: 12px;
  margin-bottom: 20px;
}

.ai-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 8px;
}

.ai-badge {
  font-size: 12px;
  color: #52c41a;
}

.ai-content {
  font-size: 14px;
  color: #333;
  line-height: 1.6;
  margin-bottom: 12px;
}

.ai-actions {
  display: flex;
  gap: 8px;
  justify-content: flex-end;
}

/* 回复输入 */
.reply-input {
  background: #fafafa;
  padding: 16px;
  border-radius: 8px;
}

.reply-textarea {
  width: 100%;
  border: none;
  background: #fff;
  border-radius: 6px;
  padding: 10px;
  resize: none;
  font-size: 14px;
}

.reply-actions {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
  margin-top: 12px;
}
</style>
