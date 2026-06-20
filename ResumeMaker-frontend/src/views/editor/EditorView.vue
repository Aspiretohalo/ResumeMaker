<template>
  <div class="editor-view">
    <div class="editor-toolbar">
      <el-button @click="router.push('/')"><el-icon><ArrowLeft /></el-icon> 返回</el-button>
      <span class="resume-title">{{ resume?.name || '加载中...' }}</span>
      <div class="toolbar-right">
        <el-tag v-if="isDirty" type="warning" size="small">未保存</el-tag>
        <el-tag v-else type="success" size="small">已保存</el-tag>
        <el-button type="primary" @click="handleSave" :loading="saving" :disabled="!isDirty">保存</el-button>
        <el-dropdown @command="handleExport">
          <el-button>导出<el-icon class="el-icon--right"><ArrowDown /></el-icon></el-button>
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item command="pdf">导出 PDF</el-dropdown-item>
              <el-dropdown-item command="docx">导出 Word</el-dropdown-item>
              <el-dropdown-item command="image">导出图片</el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>
      </div>
    </div>
    <div class="editor-body">
      <div class="panel-left" :class="{ active: mobileTab === 'modules' }">
        <ModuleList />
      </div>
      <div class="panel-center" :class="{ active: mobileTab === 'canvas' }">
        <ResumeCanvas ref="canvasRef" />
      </div>
      <div class="panel-right" :class="{ active: mobileTab === 'props' }">
        <PropertyEditor />
      </div>
    </div>
    <div class="mobile-tabs">
      <el-button :type="mobileTab === 'modules' ? 'primary' : ''" text @click="mobileTab = 'modules'">模块</el-button>
      <el-button :type="mobileTab === 'canvas' ? 'primary' : ''" text @click="mobileTab = 'canvas'">预览</el-button>
      <el-button :type="mobileTab === 'props' ? 'primary' : ''" text @click="mobileTab = 'props'">编辑</el-button>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, watch, onMounted, onBeforeUnmount } from 'vue'
import { useStore } from 'vuex'
import { useRouter, useRoute } from 'vue-router'
import { ArrowLeft, ArrowDown } from '@element-plus/icons-vue'
import { exportPdf, exportDocx } from '@/api/resume'
import { downloadBlob } from '@/utils/download'
import { ElMessage } from 'element-plus'
import ModuleList from './ModuleList.vue'
import ResumeCanvas from './ResumeCanvas.vue'
import PropertyEditor from './PropertyEditor.vue'

const store = useStore()
const router = useRouter()
const route = useRoute()
const canvasRef = ref(null)
const mobileTab = ref('canvas')

const resume = computed(() => store.state.editor.resume)
const isDirty = computed(() => store.state.editor.isDirty)
const saving = computed(() => store.state.editor.saving)

onMounted(async () => {
  try {
    await store.dispatch('editor/loadResume', route.params.id)
  } catch {
    ElMessage.error('加载简历失败')
    router.push('/')
  }
})

// Auto-save debounce
let autoSaveTimer = null
watch(isDirty, (val) => {
  if (val) {
    clearTimeout(autoSaveTimer)
    autoSaveTimer = setTimeout(() => {
      store.dispatch('editor/saveModules')
    }, 3000)
  }
})

onBeforeUnmount(() => {
  clearTimeout(autoSaveTimer)
})

const handleSave = () => {
  clearTimeout(autoSaveTimer)
  store.dispatch('editor/saveModules')
}

const handleExport = async (cmd) => {
  const id = route.params.id
  const name = resume.value?.name || '简历'
  try {
    // Ensure latest data is saved before export
    if (isDirty.value) {
      await store.dispatch('editor/saveModules')
    }
    if (cmd === 'pdf') {
      const html = await canvasRef.value.buildPdfDocument(name)
      const blob = await exportPdf({ html, fileName: name })
      downloadBlob(blob, `${name}.pdf`)
    } else if (cmd === 'image') {
      const { default: html2canvas } = await import('html2canvas')
      const { container, clones } = canvasRef.value.buildExportPages()
      if (!container || !clones.length) return
      try {
        const images = [...container.querySelectorAll('img')]
        await Promise.all(images.map(img => {
          return new Promise(resolve => {
            if (img.complete) return resolve()
            img.onload = resolve
            img.onerror = resolve
            setTimeout(resolve, 5000)
          })
        }))
        await new Promise(r => setTimeout(r, 100))
        const canvases = []
        for (const clone of clones) {
          canvases.push(await html2canvas(clone, { scale: 2, useCORS: true, allowTaint: false }))
        }
        for (let i = 0; i < canvases.length; i++) {
          const suffix = canvases.length > 1 ? `_${i + 1}` : ''
          canvases[i].toBlob(blob => downloadBlob(blob, `${name}${suffix}.png`))
        }
      } finally {
        container.remove()
      }
    } else if (cmd === 'docx') {
      const blob = await exportDocx(id)
      downloadBlob(blob, `${name}.docx`)
    }
  } catch {
    ElMessage.error('导出失败')
  }
}
</script>

<style scoped>
.editor-view { display: flex; flex-direction: column; height: calc(100vh - 60px); }
.editor-toolbar {
  display: flex;
  align-items: center;
  padding: 10px 20px;
  background: rgba(255, 255, 255, 0.6);
  backdrop-filter: blur(20px);
  -webkit-backdrop-filter: blur(20px);
  border-bottom: 1px solid rgba(255, 255, 255, 0.3);
  box-shadow: 0 1px 8px rgba(0, 0, 0, 0.05);
  gap: 12px;
}
.resume-title {
  font-weight: 600;
  font-size: 15px;
  flex: 1;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  color: var(--text);
}
.toolbar-right { display: flex; align-items: center; gap: 8px; }
.editor-body { display: flex; flex: 1; overflow: hidden; }
.panel-left {
  width: 250px;
  min-width: 250px;
  background: rgba(255, 255, 255, 0.5);
  backdrop-filter: blur(16px);
  -webkit-backdrop-filter: blur(16px);
  border-right: 1px solid rgba(255, 255, 255, 0.3);
  overflow-y: auto;
}
.panel-center {
  flex: 1;
  overflow: hidden;
  background: var(--bg-subtle);
  display: flex;
}
.panel-right {
  width: 300px;
  min-width: 300px;
  background: rgba(255, 255, 255, 0.5);
  backdrop-filter: blur(16px);
  -webkit-backdrop-filter: blur(16px);
  border-left: 1px solid rgba(255, 255, 255, 0.3);
  overflow-y: auto;
}
.mobile-tabs { display: none; }

@media (max-width: 900px) {
  .panel-left, .panel-center, .panel-right { display: none; position: absolute; inset: 0; z-index: 1; }
  .panel-left.active, .panel-center.active, .panel-right.active { display: block; position: relative; flex: 1; width: 100%; min-width: 0; }
  .mobile-tabs {
    display: flex;
    justify-content: center;
    gap: 8px;
    padding: 8px;
    background: rgba(255, 255, 255, 0.6);
    backdrop-filter: blur(12px);
    -webkit-backdrop-filter: blur(12px);
    border-top: 1px solid rgba(255, 255, 255, 0.3);
  }
}
</style>
