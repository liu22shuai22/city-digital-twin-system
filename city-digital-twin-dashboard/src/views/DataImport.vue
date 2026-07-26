<template>
  <div class="admin-page">
    <div class="page-header">
      <span>数据导入管理</span>
      <el-button type="primary" :loading="triggering" @click="handleTriggerImport">
        手动触发导入
      </el-button>
    </div>

    <el-table :data="tableData" style="width: 100%" v-loading="loading" empty-text="暂无导入记录">
      <el-table-column prop="tableName" label="表名" width="160" />
      <el-table-column prop="sourceDesc" label="数据来源" min-width="200" show-overflow-tooltip />
      <el-table-column prop="recordCount" label="记录数" width="100" />
      <el-table-column prop="importTime" label="导入时间" width="180" />
      <el-table-column prop="status" label="状态" width="100">
        <template #default="{ row }">
          <el-tag :type="row.status === 'SUCCESS' ? 'success' : 'danger'">
            {{ row.status === 'SUCCESS' ? '成功' : row.status || '失败' }}
          </el-tag>
        </template>
      </el-table-column>
    </el-table>

    <div class="pagination-wrapper">
      <el-pagination
        v-model:current-page="currentPage"
        v-model:page-size="pageSize"
        :total="total"
        layout="total, sizes, prev, pager, next"
        @size-change="fetchData"
        @current-change="fetchData"
      />
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { getImportLogs, triggerImport } from '@/api/admin'
import type { DataImportLogRow } from '@/api/types'
import { ElMessage } from 'element-plus'

const loading = ref(false)
const triggering = ref(false)
const tableData = ref<DataImportLogRow[]>([])
const currentPage = ref(1)
const pageSize = ref(10)
const total = ref(0)

const fetchData = async () => {
  loading.value = true
  try {
    const res = await getImportLogs({
      page: currentPage.value,
      size: pageSize.value,
    })
    tableData.value = res.records || []
    total.value = res.total || 0
  } catch {
    tableData.value = []
    total.value = 0
  } finally {
    loading.value = false
  }
}

const handleTriggerImport = async () => {
  triggering.value = true
  try {
    await triggerImport()
    ElMessage.success('已记录导入请求，请查看导入日志')
    fetchData()
  } catch {
    /* request 已提示 */
  } finally {
    triggering.value = false
  }
}

onMounted(() => {
  fetchData()
})
</script>

<style scoped>
.page-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}
</style>
