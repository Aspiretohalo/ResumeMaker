<template>
  <div class="parse-view">
    <h2>上传简历解析</h2>
    <el-upload
      class="upload-area"
      drag
      :auto-upload="false"
      :on-change="handleFileChange"
      accept=".pdf,.docx"
      :limit="1"
      :on-exceed="() => ElMessage.warning('请先移除已选文件')"
      ref="uploadRef"
    >
      <el-icon class="el-icon--upload" :size="48"><UploadFilled /></el-icon>
      <div class="el-upload__text">拖拽文件到此处，或<em>点击上传</em></div>
      <template #tip>
        <div class="el-upload__tip">支持 .pdf, .docx 格式</div>
      </template>
    </el-upload>

    <el-button type="primary" @click="handleUpload" :loading="uploading" :disabled="!selectedFile" style="margin-top: 16px">
      开始解析
    </el-button>

    <div v-if="parsing" style="margin-top: 24px; text-align: center">
      <el-icon class="is-loading" :size="32"><Loading /></el-icon>
      <p>正在解析中，请稍候...</p>
    </div>

    <div v-if="parseResult" class="parse-result">
      <h3>解析结果</h3>
      <el-card v-for="(mod, idx) in parsedModules" :key="idx" style="margin-bottom: 12px">
        <template #header>{{ mod.moduleName }}</template>
        <pre class="module-data">{{ formatData(mod.dataJson) }}</pre>
      </el-card>

      <div class="import-section">
        <el-select v-model="importTemplateId" placeholder="选择模板导入" style="margin-right: 12px">
          <el-option v-for="tpl in templates" :key="tpl.id" :label="tpl.name" :value="tpl.id" />
        </el-select>
        <el-button type="primary" @click="handleImport" :loading="importing">导入为简历</el-button>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { UploadFilled, Loading } from '@element-plus/icons-vue'
import { uploadResume, getParseResult, importParseResult } from '@/api/parse'
import { getTemplateList } from '@/api/template'
import { ElMessage } from 'element-plus'

const router = useRouter()
const selectedFile = ref(null)
const uploading = ref(false)
const parsing = ref(false)
const parseResult = ref(null)
const taskId = ref(null)
const templates = ref([])
const importTemplateId = ref(null)
const importing = ref(false)
const uploadRef = ref(null)

// Transform the flat resultJson into modules array for display
const parsedModules = computed(() => {
  if (!parseResult.value) return []
  let raw = parseResult.value.resultJson
  if (!raw) return []
  try {
    const data = typeof raw === 'string' ? JSON.parse(raw) : raw
    const modules = []
    if (data.basicInfo && Object.keys(data.basicInfo).length > 0) {
      modules.push({ moduleName: '基本信息', moduleType: 'BASIC', dataJson: data.basicInfo })
    }
    if (data.education && data.education.length > 0) {
      modules.push({ moduleName: '教育经历', moduleType: 'EDUCATION', dataJson: data.education })
    }
    if (data.workExperience && data.workExperience.length > 0) {
      modules.push({ moduleName: '工作经历', moduleType: 'WORK', dataJson: data.workExperience })
    }
    if (data.projectExperience && data.projectExperience.length > 0) {
      modules.push({ moduleName: '项目经历', moduleType: 'PROJECT', dataJson: data.projectExperience })
    }
    if (data.skills && data.skills.length > 0) {
      modules.push({ moduleName: '专业技能', moduleType: 'SKILL', dataJson: data.skills.map(s => typeof s === 'string' ? { name: s } : s) })
    }
    if (data.selfEvaluation) {
      modules.push({ moduleName: '自我评价', moduleType: 'CUSTOM', dataJson: { content: data.selfEvaluation } })
    }
    return modules
  } catch { return [] }
})

const handleFileChange = (file) => {
  selectedFile.value = file.raw
}

const handleUpload = async () => {
  if (!selectedFile.value) return
  uploading.value = true
  parsing.value = true
  try {
    const res = await uploadResume(selectedFile.value)
    taskId.value = res?.taskId || res?.id || res
    await pollResult()
  } catch {
    parsing.value = false
  } finally {
    uploading.value = false
  }
}

const pollResult = async () => {
  const maxRetries = 30
  for (let i = 0; i < maxRetries; i++) {
    try {
      const res = await getParseResult(taskId.value)
      const status = res?.status?.toLowerCase()
      if (status === 'completed' || status === 'success' || res?.resultJson) {
        parseResult.value = res
        parsing.value = false
        return
      } else if (status === 'failed') {
        ElMessage.error('解析失败')
        parsing.value = false
        return
      }
    } catch { /* continue polling */ }
    await new Promise(r => setTimeout(r, 2000))
  }
  ElMessage.error('解析超时')
  parsing.value = false
}

const formatData = (dataJson) => {
  try {
    const data = typeof dataJson === 'string' ? JSON.parse(dataJson) : dataJson
    return JSON.stringify(data, null, 2)
  } catch { return String(dataJson) }
}

const handleImport = async () => {
  if (!importTemplateId.value) {
    ElMessage.warning('请选择模板')
    return
  }
  importing.value = true
  try {
    const res = await importParseResult(taskId.value, importTemplateId.value)
    const resumeId = res?.id || res
    ElMessage.success('导入成功')
    router.push(`/editor/${resumeId}`)
  } catch { /* handled */ } finally {
    importing.value = false
  }
}

onMounted(async () => {
  try {
    const res = await getTemplateList()
    templates.value = Array.isArray(res) ? res : (res?.records || res?.list || [])
  } catch { /* handled */ }
})
</script>

<style scoped>
.parse-view { padding: 24px 28px; max-width: 800px; margin: 0 auto; }
.parse-view h2 {
  font-size: 22px;
  font-weight: 600;
  color: var(--text);
  margin-bottom: 20px;
}
.upload-area { width: 100%; }
.upload-area :deep(.el-upload-dragger) {
  background: rgba(255, 255, 255, 0.5);
  backdrop-filter: blur(12px);
  -webkit-backdrop-filter: blur(12px);
  border: 2px dashed rgba(107, 141, 227, 0.25);
  border-radius: var(--radius-lg);
  transition: all var(--transition);
}
.upload-area :deep(.el-upload-dragger:hover) {
  border-color: var(--primary);
  background: rgba(107, 141, 227, 0.04);
}
.parse-result { margin-top: 24px; }
.module-data {
  white-space: pre-wrap;
  word-break: break-all;
  font-size: 12px;
  margin: 0;
  max-height: 200px;
  overflow: auto;
  color: var(--text);
}
.import-section { margin-top: 16px; display: flex; align-items: center; }
</style>
