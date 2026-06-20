<template>
  <div class="home-container">
    <div class="home-header">
      <h2>我的简历</h2>
      <el-button type="primary" :icon="Plus" @click="showCreateDialog">创建简历</el-button>
    </div>

    <div class="resume-grid" v-loading="loading">
      <el-card v-for="resume in resumes" :key="resume.id" class="resume-card" shadow="hover">
        <div class="resume-card-body">
          <h3>{{ resume.name }}</h3>
          <div class="resume-meta">
            <el-tag v-if="resume.templateName" size="small" type="info">{{ resume.templateName }}</el-tag>
            <el-tag v-if="resume.status" size="small" :type="resume.status === 'DRAFT' ? 'warning' : 'success'">{{ resume.status === 'DRAFT' ? '草稿' : '已完成' }}</el-tag>
          </div>
          <p class="resume-time">更新于 {{ resume.updatedAt || resume.updateTime || '-' }}</p>
        </div>
        <div class="resume-actions">
          <el-button type="primary" text size="small" @click="router.push(`/editor/${resume.id}`)">编辑</el-button>
          <el-dropdown trigger="click" @command="(cmd) => handleCommand(cmd, resume)">
            <el-button text size="small">更多<el-icon class="el-icon--right"><ArrowDown /></el-icon></el-button>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="copy">复制</el-dropdown-item>
                <el-dropdown-item command="toTemplate">设为模板</el-dropdown-item>
                <el-dropdown-item command="rename">重命名</el-dropdown-item>
                <el-dropdown-item command="delete" divided>删除</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </el-card>
    </div>

    <el-empty v-if="!loading && resumes.length === 0" description="暂无简历，快去创建吧" :image-size="200">
      <el-button type="primary" :icon="Plus" @click="showCreateDialog">创建简历</el-button>
    </el-empty>

    <div class="pagination-wrapper" v-if="total > pageSize">
      <el-pagination layout="prev, pager, next" :total="total" :page-size="pageSize" v-model:current-page="currentPage" @current-change="fetchResumes" />
    </div>

    <el-dialog v-model="createDialogVisible" title="选择模板创建简历" width="500px">
      <el-form :model="createForm" label-width="80px">
        <el-form-item label="简历名称">
          <el-input v-model="createForm.name" placeholder="请输入简历名称" />
        </el-form-item>
        <el-form-item label="选择模板">
          <el-select v-model="createForm.templateId" placeholder="请选择模板" style="width: 100%" v-loading="templatesLoading">
            <el-option v-for="tpl in templateList" :key="tpl.id" :label="tpl.name" :value="tpl.id" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="createDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleCreate" :loading="creating">创建</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { Plus, ArrowDown } from '@element-plus/icons-vue'
import { getResumeList, createResume, copyResume, deleteResume, resumeToTemplate, updateResume } from '@/api/resume'
import { getTemplateList } from '@/api/template'
import { ElMessage, ElMessageBox } from 'element-plus'

const router = useRouter()
const loading = ref(false)
const resumes = ref([])
const total = ref(0)
const pageSize = ref(12)
const currentPage = ref(1)
const createDialogVisible = ref(false)
const createForm = ref({ name: '', templateId: null })
const templateList = ref([])
const templatesLoading = ref(false)
const creating = ref(false)

const fetchResumes = async () => {
  loading.value = true
  try {
    const res = await getResumeList({ page: currentPage.value, size: pageSize.value })
    if (Array.isArray(res)) {
      resumes.value = res
      total.value = res.length
    } else {
      resumes.value = res?.records || res?.list || []
      total.value = res?.total || resumes.value.length
    }
  } catch { /* handled */ } finally {
    loading.value = false
  }
}

const showCreateDialog = async () => {
  createForm.value = { name: '', templateId: null }
  createDialogVisible.value = true
  templatesLoading.value = true
  try {
    const res = await getTemplateList()
    templateList.value = Array.isArray(res) ? res : (res?.records || res?.list || [])
  } catch { /* handled */ } finally {
    templatesLoading.value = false
  }
}

const handleCreate = async () => {
  if (!createForm.value.name) {
    ElMessage.warning('请输入简历名称')
    return
  }
  creating.value = true
  try {
    const res = await createResume(createForm.value)
    const resumeId = res?.id || res
    createDialogVisible.value = false
    ElMessage.success('创建成功')
    router.push(`/editor/${resumeId}`)
  } catch { /* handled */ } finally {
    creating.value = false
  }
}

const handleCommand = async (cmd, resume) => {
  if (cmd === 'copy') {
    try {
      await copyResume(resume.id)
      ElMessage.success('复制成功')
      fetchResumes()
    } catch { /* handled */ }
  } else if (cmd === 'rename') {
    try {
      const { value } = await ElMessageBox.prompt('请输入新的简历名称', '重命名', {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        inputValue: resume.name,
        inputValidator: (v) => v && v.trim() ? true : '名称不能为空'
      })
      if (value && value !== resume.name) {
        await updateResume(resume.id, { name: value.trim() })
        ElMessage.success('重命名成功')
        fetchResumes()
      }
    } catch { /* cancelled */ }
  } else if (cmd === 'delete') {
    try {
      await ElMessageBox.confirm('确定删除该简历吗？', '提示', { type: 'warning' })
      await deleteResume(resume.id)
      ElMessage.success('删除成功')
      fetchResumes()
    } catch { /* handled */ }
  } else if (cmd === 'toTemplate') {
    try {
      await resumeToTemplate(resume.id)
      ElMessage.success('已设为模板')
    } catch { /* handled */ }
  }
}

onMounted(fetchResumes)
</script>

<style scoped>
.home-container { padding: 24px 28px; }
.home-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 24px;
}
.home-header h2 {
  font-size: 22px;
  font-weight: 600;
  color: var(--text);
}
.resume-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(280px, 1fr));
  gap: 20px;
}
.resume-grid :deep(.el-card) {
  cursor: pointer;
  transition: all var(--transition);
}
.resume-grid :deep(.el-card:hover) {
  transform: translateY(-3px);
  box-shadow: 0 8px 28px rgba(107, 141, 227, 0.15) !important;
}
.resume-card-body h3 {
  margin: 0 0 8px;
  font-size: 16px;
  font-weight: 600;
  color: var(--text);
}
.resume-meta { display: flex; gap: 6px; margin-bottom: 8px; }
.resume-time { color: var(--text-secondary); font-size: 12px; margin: 0; }
.resume-actions {
  display: flex;
  justify-content: flex-end;
  gap: 4px;
  margin-top: 12px;
  border-top: 1px solid rgba(0, 0, 0, 0.05);
  padding-top: 10px;
}
.pagination-wrapper { display: flex; justify-content: center; margin-top: 24px; }
</style>
