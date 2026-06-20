<template>
  <div class="manage-page">
    <h3>模板管理</h3>
    <el-table :data="templates" v-loading="loading" border stripe>
      <el-table-column prop="id" label="ID" width="80" />
      <el-table-column prop="name" label="名称" />
      <el-table-column label="系统模板" width="100">
        <template #default="{ row }">
          <el-tag v-if="row.isSystem" type="success" size="small">是</el-tag>
          <el-tag v-else size="small" type="info">否</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="createdBy" label="创建人ID" width="120" />
      <el-table-column prop="createdAt" label="创建时间" width="180" />
      <el-table-column label="操作" width="200">
        <template #default="{ row }">
          <el-button v-if="!row.isSystem" type="primary" text size="small" @click="handlePublish(row)">发布</el-button>
          <el-button v-else type="warning" text size="small" @click="handleUnpublish(row)">下架</el-button>
          <el-button type="danger" text size="small" @click="handleDelete(row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>
    <el-pagination v-if="total > pageSize" layout="prev, pager, next" :total="total" :page-size="pageSize" v-model:current-page="currentPage" @current-change="fetchData" style="margin-top: 16px; justify-content: center; display: flex;" />
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { getAdminTemplates, publishTemplate, unpublishTemplate } from '@/api/admin'
import { deleteTemplate } from '@/api/template'
import { ElMessage, ElMessageBox } from 'element-plus'

const loading = ref(false)
const templates = ref([])
const total = ref(0)
const pageSize = ref(20)
const currentPage = ref(1)

const fetchData = async () => {
  loading.value = true
  try {
    const res = await getAdminTemplates({ page: currentPage.value, size: pageSize.value })
    if (Array.isArray(res)) { templates.value = res; total.value = res.length }
    else { templates.value = res?.records || res?.list || []; total.value = res?.total || 0 }
  } catch { /* handled */ } finally { loading.value = false }
}

const handlePublish = async (row) => {
  await publishTemplate(row.id); ElMessage.success('已发布'); fetchData()
}
const handleUnpublish = async (row) => {
  await unpublishTemplate(row.id); ElMessage.success('已下架'); fetchData()
}
const handleDelete = async (row) => {
  await ElMessageBox.confirm('确定删除该模板吗？', '提示', { type: 'warning' })
  await deleteTemplate(row.id); ElMessage.success('已删除'); fetchData()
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
