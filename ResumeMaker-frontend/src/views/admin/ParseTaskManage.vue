<template>
  <div class="manage-page">
    <h3>解析任务</h3>
    <el-table :data="tasks" v-loading="loading" border stripe>
      <el-table-column prop="id" label="ID" width="80" />
      <el-table-column prop="userId" label="用户ID" width="100" />
      <el-table-column prop="fileUrl" label="文件" show-overflow-tooltip />
      <el-table-column label="状态" width="120">
        <template #default="{ row }">
          <el-tag :type="statusType(row.status)" size="small">{{ row.status }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="createdAt" label="创建时间" width="180" />
      <el-table-column label="操作" width="100">
        <template #default="{ row }">
          <el-button text size="small" @click="viewResult(row)">查看结果</el-button>
        </template>
      </el-table-column>
    </el-table>
    <el-pagination v-if="total > pageSize" layout="prev, pager, next" :total="total" :page-size="pageSize" v-model:current-page="currentPage" @current-change="fetchData" style="margin-top: 16px; justify-content: center; display: flex;" />

    <el-dialog v-model="dialogVisible" title="解析结果" width="600px">
      <pre class="result-json">{{ resultJson }}</pre>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { getAdminParseTasks } from '@/api/admin'
import { getParseResult } from '@/api/parse'

const loading = ref(false)
const tasks = ref([])
const total = ref(0)
const pageSize = ref(20)
const currentPage = ref(1)
const dialogVisible = ref(false)
const resultJson = ref('')

const statusType = (s) => {
  if (s === 'COMPLETED' || s === 'SUCCESS') return 'success'
  if (s === 'FAILED') return 'danger'
  if (s === 'PROCESSING') return 'warning'
  return 'info'
}

const fetchData = async () => {
  loading.value = true
  try {
    const res = await getAdminParseTasks({ page: currentPage.value, size: pageSize.value })
    if (Array.isArray(res)) { tasks.value = res; total.value = res.length }
    else { tasks.value = res?.records || res?.list || []; total.value = res?.total || 0 }
  } catch { /* handled */ } finally { loading.value = false }
}

const viewResult = async (row) => {
  try {
    const res = await getParseResult(row.id)
    resultJson.value = JSON.stringify(res, null, 2)
    dialogVisible.value = true
  } catch { resultJson.value = '加载失败' ; dialogVisible.value = true }
}

onMounted(fetchData)
</script>

<style scoped>
.manage-page { padding: 24px; }
.manage-page h3 { margin: 0 0 16px; font-size: 18px; font-weight: 600; color: var(--text); }
.manage-page :deep(.el-table) {
  background: transparent;
  border-radius: var(--radius-md);
  overflow: hidden;
}
.result-json { white-space: pre-wrap; word-break: break-all; font-size: 12px; max-height: 400px; overflow: auto; margin: 0; color: var(--text); }
</style>
