<template>
  <div class="module-basic" :class="{ selected }" @click="$emit('click')">
    <div class="basic-layout" :class="{ 'has-photo': parsedData.photo }">
      <div class="basic-info">
        <h1 class="name">{{ parsedData.name || '姓名' }}</h1>
        <p v-if="parsedData.targetPosition" class="target-position">{{ parsedData.targetPosition }}</p>
        <div v-if="infoItems.length" class="info-row">
          <template v-for="(item, i) in infoItems" :key="item.key">
            <span v-if="i > 0" class="sep">|</span>
            <span>
              <template v-if="item.key === 'github'">
                <svg class="icon-github" viewBox="0 0 16 16" width="14" height="14" fill="currentColor"><path fill-rule="evenodd" d="M8 0C3.58 0 0 3.58 0 8c0 3.54 2.29 6.53 5.47 7.59.4.07.55-.17.55-.38 0-.19-.01-.82-.01-1.49-2.01.37-2.53-.49-2.69-.94-.09-.23-.48-.94-.82-1.13-.28-.15-.68-.52-.01-.53.63-.01 1.08.58 1.23.82.72 1.21 1.87.87 2.33.66.07-.52.28-.87.51-1.07-1.78-.2-3.64-.89-3.64-3.95 0-.87.31-1.59.82-2.15-.08-.2-.36-1.02.08-2.12 0 0 .67-.21 2.2.82.64-.18 1.32-.27 2-.27.68 0 1.36.09 2 .27 1.53-1.04 2.2-.82 2.2-.82.44 1.1.16 1.92.08 2.12.51.56.82 1.27.82 2.15 0 3.07-1.87 3.75-3.65 3.95.29.25.54.73.54 1.48 0 1.07-.01 1.93-.01 2.2 0 .21.15.46.55.38A8.013 8.013 0 0016 8c0-4.42-3.58-8-8-8z"/></svg>
              </template>
              <el-icon v-else><component :is="item.icon" /></el-icon>
              <span v-if="item.key !== 'github'">{{ item.text }}</span>
              <a v-else :href="fixUrl(item.text)" target="_blank" rel="noopener" class="link">{{ item.text }}</a>
            </span>
          </template>
        </div>
        <p v-if="parsedData.summary" class="summary rich-content" v-html="parsedData.summary"></p>
      </div>
      <div v-if="parsedData.photo" class="photo-wrapper">
        <img :src="parsedData.photo" alt="一寸照" class="photo-img" />
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { Phone, Message, Location, User, FolderOpened } from '@element-plus/icons-vue'

const props = defineProps({ module: Object, selected: Boolean })
defineEmits(['click'])

const parsedData = computed(() => {
  try {
    return typeof props.module.dataJson === 'string' ? JSON.parse(props.module.dataJson) : (props.module.dataJson || {})
  } catch { return {} }
})

const infoItems = computed(() => {
  const d = parsedData.value
  const items = []
  if (d.gender) items.push({ key: 'gender', text: d.gender, icon: User })
  if (d.phone) items.push({ key: 'phone', text: d.phone, icon: Phone })
  if (d.email) items.push({ key: 'email', text: d.email, icon: Message })
  if (d.location) items.push({ key: 'location', text: d.location, icon: Location })
  if (d.github) items.push({ key: 'github', text: d.github, icon: null })
  if (d.portfolio) items.push({ key: 'portfolio', text: d.portfolio, icon: FolderOpened })
  return items
})

const fixUrl = (url) => {
  if (!url) return ''
  return /^https?:\/\//i.test(url) ? url : 'https://' + url
}
</script>

<style scoped>
.module-basic {
  padding: 0;
  cursor: pointer;
  border: 2px solid transparent;
  border-radius: 2px;
  transition: border-color 0.2s;
}
.module-basic.selected { border-color: #6B8DE3; }
.basic-layout {
  display: flex;
  align-items: flex-start;
}
.basic-layout .basic-info { flex: 1; }
.basic-layout.has-photo .basic-info { padding-right: 36px; }
.basic-layout.has-photo .name,
.basic-layout.has-photo .target-position,
.basic-layout.has-photo .info-row,
.basic-layout.has-photo .summary { text-align: left; justify-content: flex-start; }
.photo-wrapper {
  flex-shrink: 0;
  margin-left: 36px;
}
.photo-img {
  width: 95px;
  height: 130px;
  object-fit: cover;
  border-radius: 2px;
}
.name {
  text-align: center;
  font-size: 26px;
  font-weight: 700;
  letter-spacing: 2px;
  color: var(--resume-title-color, #2E3440);
  margin: 0 0 8px;
}
.target-position {
  text-align: center;
  font-size: 16px;
  color: var(--resume-primary, #5a5f6b);
  margin: 0 0 12px;
}
.info-row {
  display: flex;
  justify-content: center;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
  font-size: 15px;
  color: #5a5f6b;
  row-gap: 6px;
}
.info-row span {
  display: flex;
  align-items: center;
  gap: 4px;
}
.sep {
  color: #c0c4cc;
  font-size: 12px;
}
.icon-github { flex-shrink: 0; }
.link {
  color: #5a5f6b;
  text-decoration: none;
}
.link:hover { color: #6B8DE3; text-decoration: underline; }
.summary {
  font-size: var(--resume-body-size, 15px);
  color: var(--resume-primary, #5a5f6b);
  line-height: 1.6;
  margin: 14px 0 0;
  text-align: center;
}
.rich-content :deep(p) { margin: 0; }
.rich-content :deep(ul), .rich-content :deep(ol) { padding-left: 1.5em; margin: 2px 0; }
.rich-content :deep(strong) { font-weight: 600; }
</style>
