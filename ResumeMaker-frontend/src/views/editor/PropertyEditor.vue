<template>
  <div class="property-editor">
    <div v-if="selectedModule == null" class="style-settings">
      <h4><el-icon><Brush /></el-icon> 样式设置</h4>
      <el-form label-position="top" size="default">
        <el-form-item label="背景色">
          <el-color-picker v-model="sc.backgroundColor" @change="onStyleChange" />
        </el-form-item>
        <el-form-item label="背景图">
          <el-upload :show-file-list="false" :http-request="handleBgUpload" accept="image/*">
            <el-button size="small">上传背景图</el-button>
          </el-upload>
          <div v-if="sc.backgroundImage" class="bg-preview">
            <img :src="sc.backgroundImage" />
            <el-button size="small" text type="danger" @click="sc.backgroundImage=''; onStyleChange()">移除</el-button>
          </div>
        </el-form-item>
        <el-form-item label="主色调">
          <el-color-picker v-model="sc.primaryColor" @change="onStyleChange" />
        </el-form-item>
        <el-form-item label="标题颜色">
          <el-color-picker v-model="sc.titleColor" @change="onStyleChange" />
        </el-form-item>
        <el-form-item label="标题字号">
          <el-input-number v-model="sc.titleFontSize" :min="12" :max="24" @change="onStyleChange" />
        </el-form-item>
        <el-form-item label="正文字号">
          <el-input-number v-model="sc.bodyFontSize" :min="11" :max="18" @change="onStyleChange" />
        </el-form-item>
        <el-form-item label="分割线颜色">
          <el-color-picker v-model="sc.lineColor" @change="onStyleChange" />
        </el-form-item>
      </el-form>
    </div>
    <div v-else-if="currentModule" class="editor-form">
      <h4>{{ currentModule.moduleName || currentModule.moduleType }}</h4>

      <!-- BASIC -->
      <template v-if="currentModule.moduleType === 'BASIC'">
        <el-form label-position="top" size="default">
          <el-form-item label="姓名"><el-input v-model="parsedData.name" @input="onFieldChange" /></el-form-item>
          <el-form-item label="性别"><el-input v-model="parsedData.gender" @input="onFieldChange" placeholder="如：男" /></el-form-item>
          <el-form-item label="目标岗位"><el-input v-model="parsedData.targetPosition" @input="onFieldChange" placeholder="如：Java开发工程师" /></el-form-item>
          <el-form-item label="手机"><el-input v-model="parsedData.phone" @input="onFieldChange" /></el-form-item>
          <el-form-item label="邮箱"><el-input v-model="parsedData.email" @input="onFieldChange" /></el-form-item>
          <el-form-item label="所在地"><el-input v-model="parsedData.location" @input="onFieldChange" /></el-form-item>
          <el-form-item label="GitHub"><el-input v-model="parsedData.github" @input="onFieldChange" placeholder="如：github.com/yourname" /></el-form-item>
          <el-form-item label="个人项目"><el-input v-model="parsedData.portfolio" @input="onFieldChange" placeholder="如：项目主页或作品集链接" /></el-form-item>
          <el-form-item label="个人简介"><RichEditor v-model="parsedData.summary" @update:model-value="onFieldChange" /></el-form-item>
          <el-form-item label="一寸照（可选）">
            <div v-if="parsedData.photo" class="photo-preview" @click="removePhoto">
              <img :src="parsedData.photo" alt="一寸照" />
              <div class="photo-overlay"><el-icon :size="20"><Delete /></el-icon><span>删除</span></div>
            </div>
            <el-upload v-else :show-file-list="false" :http-request="handlePhotoUpload" accept="image/*">
              <div class="photo-placeholder">
                <el-icon :size="24"><Plus /></el-icon>
                <span>上传一寸照</span>
              </div>
            </el-upload>
          </el-form-item>
        </el-form>
      </template>

      <!-- WORK -->
      <template v-else-if="currentModule.moduleType === 'WORK'">
        <div v-for="(entry, idx) in parsedDataList" :key="idx" class="entry-block">
          <div class="entry-header">
            <span>经历 {{ idx + 1 }}</span>
            <el-button type="danger" text size="small" @click="removeEntry(idx)"><el-icon><Delete /></el-icon></el-button>
          </div>
          <el-form label-position="top" size="default">
            <el-form-item label="公司"><el-input v-model="entry.company" @input="onListChange" /></el-form-item>
            <el-form-item label="职位"><el-input v-model="entry.position" @input="onListChange" /></el-form-item>
            <el-form-item label="开始时间"><el-input v-model="entry.startTime" @input="onListChange" placeholder="如 2020-01" /></el-form-item>
            <el-form-item label="结束时间"><el-input v-model="entry.endTime" @input="onListChange" placeholder="如 2023-06 或 至今" /></el-form-item>
            <el-form-item label="工作内容"><RichEditor v-model="entry.content" @update:model-value="onListChange" /></el-form-item>
          </el-form>
        </div>
        <el-button @click="addEntry({ company: '', position: '', startTime: '', endTime: '', content: '' })" style="width:100%">+ 添加工作经历</el-button>
      </template>

      <!-- PROJECT -->
      <template v-else-if="currentModule.moduleType === 'PROJECT'">
        <div v-for="(entry, idx) in parsedDataList" :key="idx" class="entry-block">
          <div class="entry-header">
            <span>项目 {{ idx + 1 }}</span>
            <el-button type="danger" text size="small" @click="removeEntry(idx)"><el-icon><Delete /></el-icon></el-button>
          </div>
          <el-form label-position="top" size="default">
            <el-form-item label="项目名称"><el-input v-model="entry.projectName" @input="onListChange" /></el-form-item>
            <el-form-item label="角色"><el-input v-model="entry.role" @input="onListChange" /></el-form-item>
            <el-form-item label="开始时间"><el-input v-model="entry.startTime" @input="onListChange" /></el-form-item>
            <el-form-item label="结束时间"><el-input v-model="entry.endTime" @input="onListChange" /></el-form-item>
            <el-form-item label="项目描述"><RichEditor v-model="entry.description" @update:model-value="onListChange" /></el-form-item>
          </el-form>
        </div>
        <el-button @click="addEntry({ projectName: '', role: '', startTime: '', endTime: '', description: '' })" style="width:100%">+ 添加项目经历</el-button>
      </template>

      <!-- EDUCATION -->
      <template v-else-if="currentModule.moduleType === 'EDUCATION'">
        <div v-for="(entry, idx) in parsedDataList" :key="idx" class="entry-block">
          <div class="entry-header">
            <span>教育 {{ idx + 1 }}</span>
            <el-button type="danger" text size="small" @click="removeEntry(idx)"><el-icon><Delete /></el-icon></el-button>
          </div>
          <el-form label-position="top" size="default">
            <el-form-item label="学校"><el-input v-model="entry.school" @input="onListChange" /></el-form-item>
            <el-form-item label="学位"><el-input v-model="entry.degree" @input="onListChange" /></el-form-item>
            <el-form-item label="专业"><el-input v-model="entry.major" @input="onListChange" /></el-form-item>
            <el-form-item label="开始时间"><el-input v-model="entry.startTime" @input="onListChange" /></el-form-item>
            <el-form-item label="结束时间"><el-input v-model="entry.endTime" @input="onListChange" /></el-form-item>
            <el-form-item label="补充描述"><RichEditor v-model="entry.description" @update:model-value="onListChange" /></el-form-item>
          </el-form>
        </div>
        <el-button @click="addEntry({ school: '', degree: '', major: '', startTime: '', endTime: '', description: '' })" style="width:100%">+ 添加教育经历</el-button>
      </template>

      <!-- SKILL -->
      <template v-else-if="currentModule.moduleType === 'SKILL'">
        <el-form label-position="top" size="default">
          <el-form-item label="专业技能">
            <RichEditor v-model="skillHtml" @update:model-value="onSkillChange" />
          </el-form-item>
        </el-form>
      </template>

      <!-- STRENGTH -->
      <template v-else-if="currentModule.moduleType === 'STRENGTH'">
        <el-form label-position="top" size="default">
          <el-form-item label="个人优势">
            <RichEditor v-model="strengthHtml" @update:model-value="onStrengthChange" />
          </el-form-item>
        </el-form>
      </template>

      <!-- CUSTOM -->
      <template v-else-if="currentModule.moduleType === 'CUSTOM'">
        <div v-for="(entry, idx) in parsedDataList" :key="idx" class="entry-block">
          <div class="entry-header">
            <span>自定义 {{ idx + 1 }}</span>
            <el-button type="danger" text size="small" @click="removeEntry(idx)"><el-icon><Delete /></el-icon></el-button>
          </div>
          <el-form label-position="top" size="default">
            <el-form-item label="标题"><el-input v-model="entry.title" @input="onListChange" /></el-form-item>
            <el-form-item label="内容"><RichEditor v-model="entry.content" @update:model-value="onListChange" /></el-form-item>
          </el-form>
        </div>
        <el-button @click="addEntry({ title: '', content: '' })" style="width:100%">+ 添加自定义项</el-button>
      </template>

      <!-- fallback -->
      <template v-else>
        <el-form label-position="top" size="default">
          <el-form-item label="内容 (JSON)">
            <el-input v-model="rawJson" type="textarea" :rows="10" @input="onRawChange" />
          </el-form-item>
        </el-form>
      </template>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, watch } from 'vue'
import { useStore } from 'vuex'
import { Delete, Plus, Brush } from '@element-plus/icons-vue'
import { uploadFile } from '@/api/resume'
import RichEditor from '@/components/RichEditor.vue'

const store = useStore()
const selectedModule = computed(() => store.state.editor.selectedModule)
const modules = computed(() => store.state.editor.modules)
const currentModule = computed(() => selectedModule.value != null ? modules.value[selectedModule.value] : null)

const parsedData = ref({})
const parsedDataList = ref([])
const skillHtml = ref('')
const strengthHtml = ref('')
const rawJson = ref('')

const defaultStyle = () => ({
  backgroundColor: '#ffffff',
  backgroundImage: '',
  primaryColor: '#2E3440',
  titleColor: '#2E3440',
  titleFontSize: 15,
  bodyFontSize: 15,
  lineColor: '#d0d3da',
  pagePadding: 40
})

const sc = ref(defaultStyle())

// Sync style config from store
const storeStyleConfig = computed(() => store.state.editor.styleConfig)
watch(storeStyleConfig, (val) => {
  try {
    sc.value = val ? { ...defaultStyle(), ...(typeof val === 'string' ? JSON.parse(val) : val) } : defaultStyle()
  } catch { sc.value = defaultStyle() }
}, { immediate: true })

const onStyleChange = () => {
  store.commit('editor/SET_STYLE_CONFIG', JSON.stringify(sc.value))
  store.commit('editor/SET_DIRTY', true)
}

const handleBgUpload = async ({ file }) => {
  try {
    const url = await uploadFile(file)
    sc.value.backgroundImage = url
    onStyleChange()
  } catch { /* upload failed */ }
}

const parseDataJson = (mod) => {
  try {
    return typeof mod.dataJson === 'string' ? JSON.parse(mod.dataJson) : (mod.dataJson || {})
  } catch { return {} }
}

watch(currentModule, (mod) => {
  if (!mod) return
  const data = parseDataJson(mod)
  if (mod.moduleType === 'BASIC') {
    parsedData.value = { ...data }
  } else if (mod.moduleType === 'SKILL') {
    skillHtml.value = typeof data === 'string' ? data : (data ? String(data) : '')
  } else if (mod.moduleType === 'STRENGTH') {
    strengthHtml.value = typeof data === 'string' ? data : (data ? String(data) : '')
  } else if (Array.isArray(data)) {
    parsedDataList.value = data.map(d => ({ ...d }))
  } else {
    rawJson.value = JSON.stringify(data, null, 2)
  }
}, { immediate: true })

const commitUpdate = (dataJson) => {
  const idx = selectedModule.value
  if (idx == null) return
  store.commit('editor/UPDATE_MODULE', { index: idx, data: { dataJson: JSON.stringify(dataJson) } })
}

const onFieldChange = () => commitUpdate(parsedData.value)
const onListChange = () => commitUpdate(parsedDataList.value)

const onSkillChange = () => commitUpdate(skillHtml.value)
const onStrengthChange = () => commitUpdate(strengthHtml.value)

const onRawChange = () => {
  try {
    const data = JSON.parse(rawJson.value)
    commitUpdate(data)
  } catch { /* invalid json, ignore */ }
}

const addEntry = (template) => {
  parsedDataList.value.push({ ...template })
  onListChange()
}

const removeEntry = (idx) => {
  parsedDataList.value.splice(idx, 1)
  onListChange()
}

const handlePhotoUpload = async ({ file }) => {
  try {
    const url = await uploadFile(file)
    parsedData.value.photo = url
    onFieldChange()
  } catch { /* upload failed */ }
}

const removePhoto = () => {
  parsedData.value.photo = ''
  onFieldChange()
}
</script>

<style scoped>
.property-editor { padding: 16px; }
.empty-hint { display: flex; align-items: center; justify-content: center; height: 100%; }
.editor-form h4 {
  margin: 0 0 16px;
  font-size: 15px;
  font-weight: 600;
  color: var(--text);
}
.entry-block {
  background: rgba(255, 255, 255, 0.45);
  border: 1px solid rgba(255, 255, 255, 0.4);
  border-radius: var(--radius-sm);
  padding: 14px;
  margin-bottom: 12px;
  transition: all var(--transition);
}
.entry-block:hover {
  background: rgba(255, 255, 255, 0.65);
  box-shadow: var(--shadow-sm);
}
.entry-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 10px;
  font-weight: 500;
  font-size: 13px;
  color: var(--text);
}
.photo-preview {
  position: relative;
  width: 95px;
  height: 130px;
  cursor: pointer;
  border-radius: 4px;
  overflow: hidden;
}
.photo-preview img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}
.photo-overlay {
  position: absolute;
  inset: 0;
  background: rgba(0,0,0,0.5);
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 4px;
  color: #fff;
  font-size: 12px;
  opacity: 0;
  transition: opacity 0.2s;
}
.photo-preview:hover .photo-overlay { opacity: 1; }
.photo-placeholder {
  width: 95px;
  height: 130px;
  border: 1px dashed #c0c4cc;
  border-radius: 4px;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 6px;
  color: #909399;
  font-size: 12px;
  cursor: pointer;
  transition: border-color 0.2s;
}
.photo-placeholder:hover { border-color: #6B8DE3; color: #6B8DE3; }
.style-settings { padding: 0; }
.style-settings h4 {
  display: flex; align-items: center; gap: 6px;
  margin: 0 0 16px; font-size: 15px; font-weight: 600; color: var(--text);
}
.bg-preview { margin-top: 8px; }
.bg-preview img { width: 100%; max-height: 60px; object-fit: cover; border-radius: 4px; }
</style>
