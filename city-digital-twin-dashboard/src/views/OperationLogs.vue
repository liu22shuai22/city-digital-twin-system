<template>
  <div class="admin-page">
    <div class="page-header">操作日志管理</div>

    <!-- 1. 顶部数据统计卡片组（增强筛选交互） -->
    <el-row :gutter="20" class="stat-cards">
      <el-col :span="8" v-for="item in statConfig" :key="item.key">
        <el-card 
          shadow="hover" 
          :class="['stat-card', currentFilter === item.key ? 'is-active' : '']"
          @click="handleStatCardClick(item.key)"
        >
          <div class="stat-header">
            <span class="stat-title">{{ item.title }}</span>
            <el-tag v-if="currentFilter === item.key" size="small" effect="dark">当前筛选</el-tag>
          </div>
          <div class="stat-body">
            <div :class="['stat-value', item.type === 'danger' ? 'danger-text' : '']">
              {{ stats[item.key] || 0 }}
            </div>
            <div class="stat-trend" v-if="item.trend">
              <span :class="['trend-tag', item.trend > 0 ? 'up' : 'down']">
                <el-icon><component :is="item.trend > 0 ? 'CaretTop' : 'CaretBottom'" /></el-icon>
                {{ Math.abs(item.trend) }}%
              </span>
            </div>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <!-- 2. 高级筛选区域 -->
    <el-card shadow="never" class="filter-card">
      <el-form :model="queryParams" label-width="80px">
        <el-row :gutter="20">
          <el-col :span="6">
            <el-form-item label="操作人">
              <el-select v-model="queryParams.adminUser" placeholder="选择操作人" clearable class="w-full">
                <el-option v-for="user in userOptions" :key="user" :label="user" :value="user" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="6">
            <el-form-item label="操作类型">
              <el-select v-model="queryParams.operation" placeholder="选择类型" clearable class="w-full">
                <el-option label="数据导入" value="TRIGGER_DATA_IMPORT" />
                <el-option label="状态更新" value="UPDATE_FEEDBACK_STATUS" />
                <el-option label="配置修改" value="UPDATE_CONFIG" />
                <el-option label="异常操作" value="ERROR" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="时间范围">
              <div class="flex items-center gap-2">
                <el-date-picker
                  v-model="dateRange"
                  type="datetimerange"
                  range-separator="至"
                  start-placeholder="开始"
                  end-placeholder="结束"
                  value-format="YYYY-MM-DD HH:mm:ss"
                  style="width: 340px"
                />
                <el-radio-group v-model="timeQuickType" size="small" @change="handleTimeQuickChange">
                  <el-radio-button label="7d">近7天</el-radio-button>
                  <el-radio-button label="30d">近30天</el-radio-button>
                  <el-radio-button label="week">本周</el-radio-button>
                  <el-radio-button label="month">本月</el-radio-button>
                </el-radio-group>
              </div>
            </el-form-item>
          </el-col>
        </el-row>

        <el-row :gutter="20" class="mt-4">
          <el-col :span="12">
            <el-form-item label="关键词">
              <el-input 
                v-model="queryParams.keyword" 
                placeholder="搜索目标ID或详情内容" 
                clearable 
                :prefix-icon="Search"
                @keyup.enter="handleQuery"
              />
            </el-form-item>
          </el-col>
          <el-col :span="12" class="flex justify-end items-center">
            <el-button type="primary" :icon="Search" @click="handleQuery">查询</el-button>
            <el-button :icon="Refresh" @click="resetQuery">重置筛选</el-button>
          </el-col>
        </el-row>
      </el-form>
    </el-card>

    <!-- 3. 表格工具栏 -->
    <div class="table-toolbar">
      <div class="toolbar-left">
        <span class="selection-count">已选 {{ selection.length }} 项</span>
        <div class="batch-actions">
          <el-button 
            type="primary" 
            plain 
            size="small" 
            :icon="Download" 
            :disabled="selection.length === 0"
            v-show="selection.length > 0"
            @click="handleBatchExport"
          >
            批量导出选中
          </el-button>
          <el-button 
            type="danger" 
            plain 
            size="small" 
            :icon="Delete" 
            :disabled="selection.length === 0"
            v-show="selection.length > 0"
            @click="handleBatchDelete"
          >
            批量删除
          </el-button>
        </div>
      </div>
      <div class="toolbar-right">
        <el-button-group>
          <el-button type="success" :icon="Download" @click="handleExport">导出 Excel</el-button>
          <el-button :icon="RefreshRight" @click="fetchData" />
          <el-popover placement="bottom" title="列设置" :width="200" trigger="click">
            <template #reference>
              <el-button :icon="Setting" />
            </template>
            <div class="column-setting-list">
              <el-checkbox-group v-model="visibleColumns" @change="saveColumnConfig">
                <div v-for="col in allColumns" :key="col.prop" class="column-setting-item">
                  <el-checkbox :label="col.label" :value="col.prop">{{ col.label }}</el-checkbox>
                </div>
              </el-checkbox-group>
            </div>
          </el-popover>
        </el-button-group>
      </div>
    </div>

    <!-- 4. 数据表格展示 -->
    <el-table
      v-loading="loading"
      :data="tableData"
      style="width: 100%"
      @selection-change="handleSelectionChange"
      row-key="id"
      :expand-row-keys="expandRowKeys"
      @expand-change="handleExpandChange"
      class="log-table"
      header-cell-class-name="table-header-cell"
    >
      <el-table-column type="selection" width="50" align="center" />
      
      <el-table-column type="expand" width="50">
        <template #default="{ row }">
          <div class="log-expand-panel">
            <div class="expand-header">
              <span class="expand-title">日志元数据详情</span>
              <el-button link type="primary" @click="copyDetails(row.details)">复制 JSON</el-button>
            </div>
            <div class="expand-body">
              <template v-if="isJson(row.details)">
                <pre class="json-viewer"><code>{{ formatJson(row.details) }}</code></pre>
              </template>
              <template v-else>
                <div class="text-viewer">{{ row.details }}</div>
              </template>
            </div>
          </div>
        </template>
      </el-table-column>

      <el-table-column v-if="isColumnVisible('id')" prop="id" label="ID" width="80" align="center" />
      <el-table-column v-if="isColumnVisible('adminUser')" prop="adminUser" label="操作人" width="120" />
      <el-table-column v-if="isColumnVisible('operation')" prop="operation" label="操作类型" width="180">
        <template #default="{ row }">
          <el-tag :type="getOperationTag(row.operation)" effect="light">
            {{ formatOperation(row.operation) }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column v-if="isColumnVisible('target')" label="目标" width="180">
        <template #default="{ row }">
          <el-link type="primary" :underline="false" @click="handleTargetClick(row)">
            {{ row.targetType }}{{ row.targetId ? ` #${row.targetId}` : '' }}
          </el-link>
        </template>
      </el-table-column>
      <el-table-column v-if="isColumnVisible('createdAt')" prop="createdAt" label="时间" width="180">
        <template #default="{ row }">
          <span class="time-text">{{ dayjs(row.createdAt).format('YYYY-MM-DD HH:mm:ss') }}</span>
        </template>
      </el-table-column>
      <el-table-column v-if="isColumnVisible('details')" label="详情摘要" min-width="250">
        <template #default="{ row }">
          <span class="summary-text">{{ getSummary(row.details) }}</span>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="100" fixed="right" align="center">
        <template #default="{ row }">
          <el-button link type="primary" @click="viewDetail(row)">查看详情</el-button>
        </template>
      </el-table-column>
    </el-table>

    <!-- 5. 分页与底部工具 -->
    <div class="pagination-container">
      <div class="pagination-left">
        <span class="total-text">共 {{ total }} 条记录</span>
        <el-button 
          v-if="isAdmin"
          type="danger" 
          link 
          class="clear-all-btn"
          @click="handleClearAll"
        >
          清空所有日志
        </el-button>
      </div>
      <el-pagination
        v-model:current-page="queryParams.page"
        v-model:page-size="queryParams.size"
        :total="total"
        :page-sizes="[10, 20, 50, 100]"
        layout="prev, pager, next, sizes"
        prev-icon="ArrowLeft"
        next-icon="ArrowRight"
        @size-change="handleSizeChange"
        @current-change="handleCurrentChange"
      />
    </div>

    <!-- 日志详情抽屉 -->
    <el-drawer
      v-model="drawerVisible"
      title="日志详细信息"
      size="45%"
      destroy-on-close
    >
      <div v-if="selectedRow" class="drawer-content">
        <el-descriptions :column="1" border size="default">
          <el-descriptions-item label="操作 ID">{{ selectedRow.id }}</el-descriptions-item>
          <el-descriptions-item label="执行人员">{{ selectedRow.adminUser }}</el-descriptions-item>
          <el-descriptions-item label="操作类型">{{ formatOperation(selectedRow.operation) }}</el-descriptions-item>
          <el-descriptions-item label="关联对象">{{ selectedRow.targetType }} #{{ selectedRow.targetId }}</el-descriptions-item>
          <el-descriptions-item label="创建时间">{{ selectedRow.createdAt }}</el-descriptions-item>
        </el-descriptions>

        <div class="detail-section">
          <div class="section-header">原始详情数据</div>
          <div class="json-container">
            <pre v-if="isJson(selectedRow.details)">{{ formatJson(selectedRow.details) }}</pre>
            <div v-else class="raw-text">{{ selectedRow.details }}</div>
          </div>
        </div>
      </div>
    </el-drawer>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted, watch, computed } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { 
  Search, Refresh, Download, CaretTop, CaretBottom, 
  Delete, RefreshRight, ArrowLeft, ArrowRight, Setting 
} from '@element-plus/icons-vue'
import { getOperationLogs, deleteOperationLogs, clearAllOperationLogs } from '@/api/admin'
import type { AdminOperationLogRow } from '@/api/types'
import { getAdminRole } from '@/utils/token'
import dayjs from 'dayjs'
import * as XLSX from 'xlsx'
import { ElMessage, ElMessageBox } from 'element-plus'

const router = useRouter()
const route = useRoute()

// --- 状态定义 ---
const loading = ref(false)
const tableData = ref<AdminOperationLogRow[]>([])
const total = ref(0)
const userOptions = ref<string[]>(['admin', 'editor', 'system'])
const selection = ref<AdminOperationLogRow[]>([])
const timeQuickType = ref('')
const currentFilter = ref('total')
const expandRowKeys = ref<string[]>([])

// 权限判定
const isAdmin = computed(() => getAdminRole() === 'admin' || getAdminRole() === 'super_admin')

// 列配置
const allColumns = [
  { label: 'ID', prop: 'id' },
  { label: '操作人', prop: 'adminUser' },
  { label: '操作类型', prop: 'operation' },
  { label: '目标', prop: 'target' },
  { label: '时间', prop: 'createdAt' },
  { label: '详情摘要', prop: 'details' }
]
const visibleColumns = ref<string[]>([])

const loadColumnConfig = () => {
  const saved = localStorage.getItem('log_table_columns')
  if (saved) {
    try {
      visibleColumns.value = JSON.parse(saved)
    } catch {
      visibleColumns.value = allColumns.map(c => c.prop)
    }
  } else {
    visibleColumns.value = allColumns.map(c => c.prop)
  }
}

const saveColumnConfig = () => {
  localStorage.setItem('log_table_columns', JSON.stringify(visibleColumns.value))
}

const isColumnVisible = (prop: string) => visibleColumns.value.includes(prop)

// 查询参数
const queryParams = reactive({
  page: Number(route.query.page) || 1,
  size: Number(route.query.size) || 10,
  adminUser: (route.query.adminUser as string) || '',
  operation: (route.query.operation as string) || '',
  keyword: (route.query.keyword as string) || '',
  startTime: (route.query.startTime as string) || '',
  endTime: (route.query.endTime as string) || ''
})

const dateRange = ref<[string, string] | []>(
  queryParams.startTime && queryParams.endTime ? [queryParams.startTime, queryParams.endTime] : []
)

// 统计配置
const statConfig = [
  { key: 'total', title: '总操作数', type: 'primary', trend: 12 },
  { key: 'today', title: '今日新增', type: 'success', trend: 5 },
  { key: 'error', title: '异常操作', type: 'danger', trend: -2 }
]

const stats = reactive<Record<string, string | number>>({
  total: '1,284',
  today: '42',
  error: '3'
})

// 详情抽屉
const drawerVisible = ref(false)
const selectedRow = ref<AdminOperationLogRow | null>(null)

// --- 逻辑处理 ---

// 手风琴效果：只允许展开一行
const handleExpandChange = (row: AdminOperationLogRow, expandedRows: AdminOperationLogRow[]) => {
  if (expandedRows.length > 1) {
    expandRowKeys.value = [String(row.id)]
  } else {
    expandRowKeys.value = expandedRows.map(r => String(r.id))
  }
}

// 监听查询参数并同步 URL
watch(() => queryParams, (newParams) => {
  const query = { ...newParams }
  Object.keys(query).forEach(key => {
    if (!query[key as keyof typeof query]) delete query[key as keyof typeof query]
  })
  router.replace({ query })
}, { deep: true })

// 监听日期变化
watch(dateRange, (val) => {
  if (val && val.length === 2) {
    queryParams.startTime = val[0]
    queryParams.endTime = val[1]
  } else {
    queryParams.startTime = ''
    queryParams.endTime = ''
    timeQuickType.value = ''
  }
})

const fetchData = async () => {
  loading.value = true
  try {
    const res = await getOperationLogs({
      page: queryParams.page,
      size: queryParams.size,
      adminUser: queryParams.adminUser || undefined,
      startTime: queryParams.startTime || undefined,
      endTime: queryParams.endTime || undefined
    })
    tableData.value = res.records || []
    total.value = res.total || 0
  } catch (error) {
    console.error('Fetch logs failed:', error)
    ElMessage.error('获取日志列表失败')
  } finally {
    loading.value = false
  }
}

const handleQuery = () => {
  queryParams.page = 1
  fetchData()
}

const resetQuery = () => {
  queryParams.adminUser = ''
  queryParams.operation = ''
  queryParams.keyword = ''
  queryParams.startTime = ''
  queryParams.endTime = ''
  dateRange.value = []
  timeQuickType.value = ''
  currentFilter.value = 'total'
  handleQuery()
}

const handleStatCardClick = (key: string) => {
  currentFilter.value = key
  resetQuery()
  
  const now = dayjs()
  if (key === 'today') {
    dateRange.value = [
      now.format('YYYY-MM-DD 00:00:00'),
      now.format('YYYY-MM-DD 23:59:59')
    ]
  } else if (key === 'error') {
    queryParams.operation = 'ERROR'
  }
  handleQuery()
}

const handleTimeQuickChange = (type: string) => {
  const now = dayjs()
  let start = now
  let end = now

  switch (type) {
    case '7d': start = now.subtract(7, 'day'); break
    case '30d': start = now.subtract(30, 'day'); break
    case 'week': start = now.startOf('week'); break
    case 'month': start = now.startOf('month'); break
  }
  
  dateRange.value = [
    start.format('YYYY-MM-DD 00:00:00'),
    end.format('YYYY-MM-DD 23:59:59')
  ]
  handleQuery()
}

const handleSizeChange = (val: number) => {
  queryParams.size = val
  fetchData()
}

const handleCurrentChange = (val: number) => {
  queryParams.page = val
  fetchData()
}

const handleSelectionChange = (val: AdminOperationLogRow[]) => {
  selection.value = val
}

const getOperationTag = (op: string) => {
  const map: Record<string, string> = {
    'TRIGGER_DATA_IMPORT': 'primary',
    'UPDATE_FEEDBACK_STATUS': 'warning',
    'UPDATE_CONFIG': 'success',
    'ERROR': 'danger'
  }
  return map[op] || 'info'
}

const formatOperation = (op: string) => {
  const map: Record<string, string> = {
    'TRIGGER_DATA_IMPORT': '数据导入',
    'UPDATE_FEEDBACK_STATUS': '反馈状态更新',
    'UPDATE_CONFIG': '系统配置修改',
    'ERROR': '异常操作'
  }
  return map[op] || op
}

const getSummary = (details?: string) => {
  if (!details) return '-'
  return details.length > 50 ? details.substring(0, 50) + '...' : details
}

const handleTargetClick = (row: AdminOperationLogRow) => {
  if (row.targetType === 'public_feedback' && row.targetId) {
    router.push(`/admin/feedbacks?id=${row.targetId}`)
  } else if (row.targetType === 'sys_config') {
    router.push('/admin/config')
  }
}

const viewDetail = (row: AdminOperationLogRow) => {
  selectedRow.value = row
  drawerVisible.value = true
}

const isJson = (str?: string) => {
  if (!str) return false
  try {
    const obj = JSON.parse(str)
    return typeof obj === 'object' && obj !== null
  } catch { return false }
}

const formatJson = (str?: string) => {
  try { return JSON.stringify(JSON.parse(str!), null, 2) }
  catch { return str }
}

const copyDetails = (text?: string) => {
  if (!text) return
  navigator.clipboard.writeText(text).then(() => {
    ElMessage.success('已复制到剪贴板')
  })
}

const handleExport = () => {
  doExport(tableData.value, '全量日志')
}

const handleBatchExport = () => {
  doExport(selection.value, '选中日志')
}

const doExport = (data: AdminOperationLogRow[], filename: string) => {
  if (data.length === 0) {
    ElMessage.warning('没有可导出的数据')
    return
  }
  const exportData = data.map(row => ({
    'ID': row.id,
    '操作人': row.adminUser,
    '操作类型': formatOperation(row.operation),
    '目标': `${row.targetType} #${row.targetId}`,
    '详情': row.details,
    '时间': row.createdAt
  }))
  
  const ws = XLSX.utils.json_to_sheet(exportData)
  const wb = XLSX.utils.book_new()
  XLSX.utils.book_append_sheet(wb, ws, '操作日志')
  XLSX.writeFile(wb, `${filename}_${dayjs().format('YYYYMMDDHHmmss')}.xlsx`)
  ElMessage.success('导出成功')
}

const handleBatchDelete = () => {
  const ids = selection.value.map(row => row.id)
  ElMessageBox.confirm(
    `确定删除选中的 ${ids.length} 条日志吗？此操作不可恢复。`,
    '批量删除确认',
    { confirmButtonText: '确定', cancelButtonText: '取消', type: 'warning' }
  ).then(async () => {
    loading.value = true
    try {
      await deleteOperationLogs(ids)
      ElMessage.success('删除成功')
      fetchData()
    } catch {
      ElMessage.error('删除失败')
    } finally {
      loading.value = false
    }
  }).catch(() => {})
}

const handleClearAll = () => {
  ElMessageBox.confirm(
    '确定清空所有操作日志吗？此操作不可恢复！',
    '危险操作提示',
    {
      confirmButtonText: '确定清空',
      cancelButtonText: '取消',
      type: 'error',
      confirmButtonClass: 'el-button--danger'
    }
  ).then(async () => {
    loading.value = true
    try {
      await clearAllOperationLogs()
      ElMessage.success('日志已全部清空')
      fetchData()
    } catch {
      ElMessage.error('清空失败')
    } finally {
      loading.value = false
    }
  }).catch(() => {})
}

onMounted(() => {
  loadColumnConfig()
  fetchData()
})
</script>

<script lang="ts">
export default { name: 'OperationLogs' }
</script>

<style scoped>
/* 1. 统计卡片样式 */
.stat-cards {
  margin-bottom: 24px;
}

.stat-card {
  cursor: pointer;
  border: 1px solid var(--el-border-color-lighter);
  transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
  position: relative;
  overflow: hidden;
}

.stat-card:hover {
  transform: translateY(-2px);
  box-shadow: 0 8px 16px rgba(0,0,0,0.08);
  border-color: var(--el-color-primary-light-5);
}

.stat-card.is-active {
  border-color: var(--el-color-primary);
  background-color: var(--el-color-primary-light-9);
}

.stat-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 12px;
}

.stat-title {
  font-size: 14px;
  color: var(--el-text-color-secondary);
  font-weight: 500;
}

.stat-body {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
}

.stat-value {
  font-size: 28px;
  font-weight: 700;
  color: var(--el-text-color-primary);
  font-family: 'Helvetica Neue', Arial, sans-serif;
}

.stat-value.danger-text { color: var(--el-color-danger); }

.trend-tag {
  font-size: 12px;
  padding: 2px 6px;
  border-radius: 4px;
  display: flex;
  align-items: center;
  gap: 2px;
}

.trend-tag.up { color: var(--el-color-danger); background: #fef0f0; }
.trend-tag.down { color: var(--el-color-success); background: #f0f9eb; }

/* 2. 筛选卡片样式 */
.filter-card {
  margin-bottom: 20px;
  border-radius: 8px;
}

/* 3. 表格工具栏样式 */
.table-toolbar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 16px;
  padding: 12px 16px;
  background: #f8fafc;
  border-radius: 8px;
  border: 1px solid #e2e8f0;
}

.toolbar-left {
  display: flex;
  align-items: center;
  gap: 16px;
}

.selection-count {
  font-size: 13px;
  color: var(--el-text-color-secondary);
  font-weight: 500;
  min-width: 80px;
}

.batch-actions {
  display: flex;
  gap: 8px;
  transition: all 0.3s;
}

/* 4. 表格展开面板样式 */
.log-expand-panel {
  padding: 20px 40px;
  background-color: #fcfdfe;
}

.expand-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 12px;
}

.expand-title {
  font-size: 14px;
  font-weight: 600;
  color: var(--el-text-color-primary);
  position: relative;
  padding-left: 10px;
}

.expand-title::before {
  content: '';
  position: absolute;
  left: 0;
  top: 50%;
  transform: translateY(-50%);
  width: 4px;
  height: 14px;
  background: var(--el-color-primary);
  border-radius: 2px;
}

.expand-body {
  border: 1px solid #e5e7eb;
  border-radius: 6px;
  background: #1e293b;
  max-height: 400px;
  overflow-y: auto;
}

.json-viewer {
  margin: 0;
  padding: 16px;
  color: #94a3b8;
  font-family: 'Fira Code', 'Monaco', monospace;
  font-size: 13px;
  line-height: 1.6;
  white-space: pre-wrap;
}

.json-viewer code { color: #38bdf8; }

.text-viewer {
  padding: 16px;
  color: #e2e8f0;
  font-size: 14px;
  line-height: 1.6;
}

/* 5. 分页器样式 */
.pagination-container {
  margin-top: 24px;
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 0 8px;
}

.pagination-left {
  display: flex;
  align-items: center;
  gap: 20px;
}

.total-text {
  font-size: 13px;
  color: var(--el-text-color-secondary);
}

.clear-all-btn {
  font-size: 13px;
  text-decoration: underline;
}

/* 6. 列设置样式 */
.column-setting-list {
  padding: 8px 0;
}

.column-setting-item {
  padding: 4px 0;
}

/* 7. 其他通用样式 */
.log-table {
  border-radius: 8px;
  box-shadow: 0 1px 3px rgba(0,0,0,0.05);
}

.table-header-cell {
  background-color: #f8fafc !important;
  color: var(--el-text-color-primary);
  font-weight: 600;
}

.time-text { color: var(--el-text-color-secondary); font-variant-numeric: tabular-nums; }
.summary-text { color: var(--el-text-color-regular); font-size: 13px; }

.drawer-content { padding: 0 24px 40px; }
.detail-section { margin-top: 24px; }
.section-header {
  font-size: 15px;
  font-weight: 600;
  margin-bottom: 12px;
  color: var(--el-text-color-primary);
}

.json-container {
  background: #f8fafc;
  border: 1px solid #e2e8f0;
  border-radius: 8px;
  padding: 16px;
  max-height: 500px;
  overflow: auto;
}

.json-container pre { margin: 0; font-family: monospace; font-size: 13px; color: #334155; line-height: 1.5; }
.raw-text { font-size: 14px; color: #475569; white-space: pre-wrap; }

.w-full { width: 100%; }
.mt-4 { margin-top: 16px; }
.flex { display: flex; }
.items-center { align-items: center; }
.justify-end { justify-content: flex-end; }
.gap-2 { gap: 8px; }
</style>
