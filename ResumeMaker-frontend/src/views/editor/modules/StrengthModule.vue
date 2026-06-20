<template>
  <div class="module-section" :class="{ selected }" @click="$emit('click')">
    <h2 class="section-title">{{ module.moduleName || '个人优势' }}</h2>
    <div v-if="htmlContent" class="strength-content rich-content" v-html="htmlContent"></div>
    <div v-else class="placeholder">点击编辑个人优势</div>
  </div>
</template>

<script setup>
import { computed } from 'vue'
const props = defineProps({ module: Object, selected: Boolean })
defineEmits(['click'])
const htmlContent = computed(() => {
  try {
    const data = typeof props.module.dataJson === 'string' ? JSON.parse(props.module.dataJson) : (props.module.dataJson || '')
    return typeof data === 'string' ? data : ''
  } catch { return '' }
})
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
.strength-content {
  font-size: var(--resume-body-size, 15px);
  color: var(--resume-primary, #4a4f5a);
  line-height: 1.6;
  margin: 2px 0 0;
}
.rich-content :deep(p) { margin: 0; }
.rich-content :deep(ul), .rich-content :deep(ol) { padding-left: 1.5em; margin: 2px 0; }
.rich-content :deep(strong) { font-weight: 600; }
.placeholder { color: #c0c4cc; font-size: 13px; padding: 8px 0; }
</style>
