<template>
  <div class="manage-page">
    <h3>用户管理</h3>
    <el-table :data="users" v-loading="loading" border stripe>
      <el-table-column prop="id" label="ID" width="80" />
      <el-table-column prop="username" label="用户名" />
      <el-table-column prop="nickname" label="昵称" />
      <el-table-column label="角色" width="100">
        <template #default="{ row }">
          <el-tag :type="row.role === 'ADMIN' ? 'danger' : ''">{{ row.role }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="createdAt" label="注册时间" width="180" />
      <el-table-column label="操作" width="120">
        <template #default="{ row }">
          <el-button type="danger" text size="small" @click="handleDisable(row)">禁用</el-button>
        </template>
      </el-table-column>
    </el-table>
    <el-pagination v-if="total > pageSize" layout="prev, pager, next" :total="total" :page-size="pageSize" v-model:current-page="currentPage" @current-change="fetchData" style="margin-top: 16px; justify-content: center; display: flex;" />
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { getAdminUsers, disableUser } from '@/api/admin'
import { ElMessage, ElMessageBox } from 'element-plus'

const loading = ref(false)
const users = ref([])
const total = ref(0)
const pageSize = ref(20)
const currentPage = ref(1)

const fetchData = async () => {
  loading.value = true
  try {
    const res = await getAdminUsers({ page: currentPage.value, size: pageSize.value })
    if (Array.isArray(res)) { users.value = res; total.value = res.length }
    else { users.value = res?.records || res?.list || []; total.value = res?.total || 0 }
  } catch { /* handled */ } finally { loading.value = false }
}

const handleDisable = async (row) => {
  await ElMessageBox.confirm(`确定禁用用户 ${row.username} 吗？`, '提示', { type: 'warning' })
  await disableUser(row.id); ElMessage.success('已禁用'); fetchData()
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
</style>
