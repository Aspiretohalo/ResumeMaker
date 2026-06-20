<template>
  <div class="template-center">
    <div class="template-header">
      <h2>模板中心</h2>
      <el-input v-model="keyword" placeholder="搜索模板..." clearable style="max-width: 300px" :prefix-icon="Search" @input="handleSearch" />
    </div>
    <div class="template-grid" v-loading="loading">
      <el-card v-for="tpl in templates" :key="tpl.id" class="template-card" shadow="hover" @click="showPreview(tpl)">
        <div class="template-cover">
          <img v-if="tpl.coverImage" :src="tpl.coverImage" :alt="tpl.name" />
          <div v-else class="cover-placeholder">
            <el-icon :size="48"><Document /></el-icon>
          </div>
        </div>
        <div class="template-info">
          <h3>{{ tpl.name }}</h3>
          <p>{{ tpl.description || '暂无描述' }}</p>
        </div>
      </el-card>
    </div>
    <el-empty v-if="!loading && templates.length === 0" description="暂无模板" />

    <el-dialog v-model="previewVisible" :title="previewTemplate?.name" width="600px">
      <div v-if="previewTemplate">
        <p>{{ previewTemplate.description || '暂无描述' }}</p>
        <div v-if="previewDetail" class="preview-modules">
          <h4>包含模块：</h4>
          <el-tag v-for="mod in (previewDetail.modules || [])" :key="mod.id" style="margin: 4px">{{ mod.moduleName }}</el-tag>
        </div>
      </div>
      <template #footer>
        <el-button @click="previewVisible = false">关闭</el-button>
        <el-button type="primary" @click="useTemplate" :loading="creating">使用此模板</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { Search, Document } from '@element-plus/icons-vue'
import { getTemplateList, getTemplateDetail } from '@/api/template'
import { createResume } from '@/api/resume'
import { ElMessage } from 'element-plus'

const router = useRouter()
const keyword = ref('')
const loading = ref(false)
const templates = ref([])
const previewVisible = ref(false)
const previewTemplate = ref(null)
const previewDetail = ref(null)
const creating = ref(false)

const fetchTemplates = async () => {
  loading.value = true
  try {
    const res = await getTemplateList({ keyword: keyword.value })
    templates.value = Array.isArray(res) ? res : (res?.records || res?.list || [])
  } catch { /* handled */ } finally {
    loading.value = false
  }
}

let searchTimer = null
const handleSearch = () => {
  clearTimeout(searchTimer)
  searchTimer = setTimeout(fetchTemplates, 300)
}

const showPreview = async (tpl) => {
  previewTemplate.value = tpl
  previewVisible.value = true
  try {
    previewDetail.value = await getTemplateDetail(tpl.id)
  } catch { /* handled */ }
}

const useTemplate = async () => {
  creating.value = true
  try {
    const res = await createResume({ templateId: previewTemplate.value.id, name: previewTemplate.value.name + ' - 我的简历' })
    const resumeId = res?.id || res
    previewVisible.value = false
    ElMessage.success('创建成功')
    router.push(`/editor/${resumeId}`)
  } catch { /* handled */ } finally {
    creating.value = false
  }
}

onMounted(fetchTemplates)
</script>

<style scoped>
.template-center { padding: 24px 28px; }
.template-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 24px;
  flex-wrap: wrap;
  gap: 12px;
}
.template-header h2 {
  font-size: 22px;
  font-weight: 600;
  color: var(--text);
}
.template-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(280px, 1fr));
  gap: 20px;
}
.template-card { cursor: pointer; }
.template-card :deep(.el-card:hover) {
  transform: translateY(-3px);
}
.template-cover {
  height: 180px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: var(--bg);
  border-radius: var(--radius-sm);
  overflow: hidden;
}
.template-cover img { width: 100%; height: 100%; object-fit: cover; }
.cover-placeholder { color: var(--text-secondary); }
.template-info h3 {
  margin: 12px 0 4px;
  font-size: 16px;
  font-weight: 600;
  color: var(--text);
}
.template-info p {
  color: var(--text-secondary);
  font-size: 13px;
  margin: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.preview-modules { margin-top: 16px; }
.preview-modules h4 { margin-bottom: 8px; color: var(--text); }
</style>
