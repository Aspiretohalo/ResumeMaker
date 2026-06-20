<template>
  <div class="module-list">
    <div class="module-list-header">
      <span>模块列表</span>
      <el-dropdown @command="handleAdd" trigger="click">
        <el-button type="primary" size="small"><el-icon><Plus /></el-icon> 添加模块</el-button>
        <template #dropdown>
          <el-dropdown-menu>
            <el-dropdown-item command="BASIC">基本信息</el-dropdown-item>
            <el-dropdown-item command="WORK">工作经历</el-dropdown-item>
            <el-dropdown-item command="PROJECT">项目经历</el-dropdown-item>
            <el-dropdown-item command="EDUCATION">教育经历</el-dropdown-item>
            <el-dropdown-item command="SKILL">专业技能</el-dropdown-item>
            <el-dropdown-item command="STRENGTH">个人优势</el-dropdown-item>
            <el-dropdown-item command="CUSTOM">自定义模块</el-dropdown-item>
          </el-dropdown-menu>
        </template>
      </el-dropdown>
    </div>
    <div class="module-items">
      <div
        v-for="(mod, idx) in modules"
        :key="idx"
        class="module-item"
        :class="{ selected: selectedModule === idx }"
        @click="store.commit('editor/SET_SELECTED', idx)"
      >
        <div class="module-item-info">
          <el-icon><component :is="typeIcon(mod.moduleType)" /></el-icon>
          <span>{{ mod.moduleName || mod.moduleType }}</span>
        </div>
        <div class="module-item-actions">
          <el-button v-if="idx > 0" text size="small" @click.stop="move(idx, idx - 1)"><el-icon><Top /></el-icon></el-button>
          <el-button v-if="idx < modules.length - 1" text size="small" @click.stop="move(idx, idx + 1)"><el-icon><Bottom /></el-icon></el-button>
          <el-button text size="small" type="danger" @click.stop="remove(idx)"><el-icon><Delete /></el-icon></el-button>
        </div>
      </div>
      <el-empty v-if="modules.length === 0" description="暂无模块" :image-size="60" />
    </div>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { useStore } from 'vuex'
import { Plus, Top, Bottom, Delete, User, Briefcase, FolderOpened, School, Trophy, Star, Document } from '@element-plus/icons-vue'
import { addResumeModule, deleteResumeModule } from '@/api/resume'
import { ElMessage, ElMessageBox } from 'element-plus'

const store = useStore()
const modules = computed(() => store.state.editor.modules)
const selectedModule = computed(() => store.state.editor.selectedModule)

const typeIcon = (type) => {
  const map = { BASIC: User, WORK: Briefcase, PROJECT: FolderOpened, EDUCATION: School, SKILL: Trophy, STRENGTH: Star }
  return map[type] || Document
}

const defaultData = {
  BASIC: { name: '', phone: '', email: '', location: '', summary: '', targetPosition: '', gender: '', github: '', portfolio: '' },
  WORK: [{ company: '', position: '', startTime: '', endTime: '', content: '' }],
  PROJECT: [{ projectName: '', role: '', startTime: '', endTime: '', description: '' }],
  EDUCATION: [{ school: '', degree: '', major: '', startTime: '', endTime: '', description: '' }],
  SKILL: '',
  STRENGTH: [{ title: '', content: '' }],
  CUSTOM: [{ title: '', content: '' }]
}

const nameMap = { BASIC: '基本信息', WORK: '工作经历', PROJECT: '项目经历', EDUCATION: '教育经历', SKILL: '专业技能', STRENGTH: '个人优势', CUSTOM: '自定义模块' }

const handleAdd = async (type) => {
  const resume = store.state.editor.resume
  if (!resume) return
  try {
    const mod = { moduleType: type, moduleName: nameMap[type] || type, dataJson: JSON.stringify(defaultData[type] || {}), orderIndex: modules.value.length }
    const res = await addResumeModule(resume.id, mod)
    store.commit('editor/ADD_MODULE', res || mod)
    ElMessage.success('添加成功')
  } catch { /* handled */ }
}

const remove = async (idx) => {
  try {
    await ElMessageBox.confirm('确定删除该模块吗？', '提示', { type: 'warning' })
    const mod = modules.value[idx]
    if (mod.id) await deleteResumeModule(mod.id)
    store.commit('editor/REMOVE_MODULE', idx)
    if (selectedModule.value === idx) store.commit('editor/SET_SELECTED', null)
    ElMessage.success('删除成功')
  } catch { /* handled */ }
}

const move = (from, to) => {
  store.commit('editor/MOVE_MODULE', { from, to })
}
</script>

<style scoped>
.module-list { padding: 14px; }
.module-list-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 14px;
  font-weight: 600;
  font-size: 14px;
  color: var(--text);
}
.module-item {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 10px 14px;
  background: rgba(255, 255, 255, 0.5);
  border: 1px solid rgba(255, 255, 255, 0.4);
  border-radius: var(--radius-sm);
  margin-bottom: 8px;
  cursor: pointer;
  transition: all var(--transition);
}
.module-item:hover {
  background: rgba(255, 255, 255, 0.75);
  transform: translateY(-1px);
  box-shadow: var(--shadow-sm);
}
.module-item.selected {
  border-color: var(--primary);
  background: rgba(107, 141, 227, 0.08);
  box-shadow: 0 0 0 1px var(--primary);
}
.module-item-info { display: flex; align-items: center; gap: 8px; font-size: 14px; }
.module-item-actions { display: flex; gap: 2px; }
</style>
