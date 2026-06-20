<template>
  <div class="module-section" :class="{ selected }" @click="$emit('click')">
    <h2 class="section-title">{{ module.moduleName || '项目经历' }}</h2>
    <div v-for="(entry, idx) in parsedData" :key="idx" class="entry" :class="{ 'entry-gap': idx > 0 }">
      <div class="row-main">
        <span class="row-time">{{ formatTime(entry) }}</span>
        <span class="row-center">{{ entry.projectName || '项目名称' }}</span>
        <span class="row-right">{{ entry.role || '' }}</span>
      </div>
      <div v-if="entry.description" class="entry-content rich-content" v-html="entry.description"></div>
    </div>
    <div v-if="parsedData.length === 0" class="placeholder">点击编辑项目经历</div>
  </div>
</template>

<script setup>
import { computed } from 'vue'
const props = defineProps({ module: Object, selected: Boolean })
defineEmits(['click'])
const parsedData = computed(() => {
  try {
    const data = typeof props.module.dataJson === 'string' ? JSON.parse(props.module.dataJson) : (props.module.dataJson || [])
    return Array.isArray(data) ? data : []
  } catch { return [] }
})
const formatTime = (entry) => {
  if (entry.startTime && entry.endTime) return entry.startTime + ' - ' + entry.endTime
  if (entry.startTime) return entry.startTime
  return ''
}
</script>

<style scoped>
.module-section {
  padding: 18px 0 0;
  cursor: pointer;
  border: 2px solid transparent;
  border-radius: 2px;
  transition: border-color 0.2s;
}
.module-section.selected { border-color: #6B8DE3; }
.section-title {
  font-size: var(--resume-title-size, 15px);
  font-weight: 700;
  color: var(--resume-title-color, #2E3440);
  margin: 0 0 6px;
  padding-bottom: 6px;
  border-bottom: 1px solid var(--resume-line-color, #d0d3da);
  letter-spacing: 1px;
}
.entry { margin-bottom: 2px; }
.entry-gap { margin-top: 12px; }
.row-main {
  display: flex;
  align-items: baseline;
  font-size: 14px;
  font-weight: 600;
  color: var(--resume-title-color, #2E3440);
}
.row-time {
  font-size: 13px;
  color: #8B92A0;
  white-space: nowrap;
  flex-shrink: 0;
  min-width: 120px;
}
.row-center {
  flex: 1;
  text-align: center;
}
.row-right {
  white-space: nowrap;
  flex-shrink: 0;
  text-align: right;
  color: #5a5f6b;
}
.entry-content {
  font-size: var(--resume-body-size, 15px);
  color: var(--resume-primary, #4a4f5a);
  margin: 4px 0 0;
  line-height: 1.5;
  padding-left: 2px;
}
.rich-content :deep(p) { margin: 0; }
.rich-content :deep(ul), .rich-content :deep(ol) { padding-left: 1.5em; margin: 2px 0; }
.rich-content :deep(strong) { font-weight: 600; }
.placeholder { color: #c0c4cc; font-size: 13px; padding: 8px 0; }
</style>
