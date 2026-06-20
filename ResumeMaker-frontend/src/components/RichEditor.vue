<template>
  <div class="rich-editor">
    <div class="rich-toolbar" v-if="editor">
      <!-- Text style -->
      <button type="button" :class="{ active: editor.isActive('bold') }" @click="editor.chain().focus().toggleBold().run()" title="加粗"><b>B</b></button>
      <button type="button" :class="{ active: editor.isActive('italic') }" @click="editor.chain().focus().toggleItalic().run()" title="斜体"><i>I</i></button>
      <button type="button" :class="{ active: editor.isActive('underline') }" @click="editor.chain().focus().toggleUnderline().run()" title="下划线"><u>U</u></button>
      <button type="button" :class="{ active: editor.isActive('strike') }" @click="editor.chain().focus().toggleStrike().run()" title="删除线"><s>S</s></button>
      <span class="sep"></span>
      <!-- Font size -->
      <select class="rich-select" @change="setFontSize($event.target.value)" title="字号">
        <option value="">字号</option>
        <option v-for="s in fontSizes" :key="s" :value="s+'px'" v-text="s+'px'"></option>
      </select>
      <span class="sep"></span>
      <!-- Text color -->
      <div class="rich-color-wrapper" title="文字颜色">
        <input type="color" class="rich-color-input" :value="currentColor" @input="editor.chain().focus().setColor($event.target.value).run()" />
        <button type="button" class="rich-color-reset" @click="editor.chain().focus().unsetColor().run()" v-if="currentColor">✕</button>
      </div>
      <!-- Highlight -->
      <div class="rich-color-wrapper" title="背景高亮">
        <input type="color" class="rich-color-input" :value="currentHighlight" @input="editor.chain().focus().setHighlight({ color: $event.target.value }).run()" />
        <button type="button" class="rich-color-reset" @click="editor.chain().focus().unsetHighlight().run()" v-if="currentHighlight">✕</button>
      </div>
      <span class="sep"></span>
      <!-- Heading -->
      <button type="button" :class="{ active: editor.isActive('heading', { level: 1 }) }" @click="editor.chain().focus().toggleHeading({ level: 1 }).run()">H1</button>
      <button type="button" :class="{ active: editor.isActive('heading', { level: 2 }) }" @click="editor.chain().focus().toggleHeading({ level: 2 }).run()">H2</button>
      <button type="button" :class="{ active: editor.isActive('heading', { level: 3 }) }" @click="editor.chain().focus().toggleHeading({ level: 3 }).run()">H3</button>
      <span class="sep"></span>
      <!-- Alignment -->
      <button type="button" :class="{ active: editor.isActive({ textAlign: 'left' }) }" @click="editor.chain().focus().setTextAlign('left').run()" title="左对齐">
        <svg width="14" height="14" viewBox="0 0 16 16"><path d="M0 1h10M0 5h16M0 9h12M0 13h8" stroke="currentColor" stroke-width="1.5" fill="none"/></svg>
      </button>
      <button type="button" :class="{ active: editor.isActive({ textAlign: 'center' }) }" @click="editor.chain().focus().setTextAlign('center').run()" title="居中">
        <svg width="14" height="14" viewBox="0 0 16 16"><path d="M3 1h10M0 5h16M2 9h12M4 13h8" stroke="currentColor" stroke-width="1.5" fill="none"/></svg>
      </button>
      <button type="button" :class="{ active: editor.isActive({ textAlign: 'right' }) }" @click="editor.chain().focus().setTextAlign('right').run()" title="右对齐">
        <svg width="14" height="14" viewBox="0 0 16 16"><path d="M6 1h10M0 5h16M4 9h12M8 13h8" stroke="currentColor" stroke-width="1.5" fill="none"/></svg>
      </button>
      <button type="button" :class="{ active: editor.isActive({ textAlign: 'justify' }) }" @click="editor.chain().focus().setTextAlign('justify').run()" title="两端对齐">
        <svg width="14" height="14" viewBox="0 0 16 16"><path d="M0 1h16M0 5h16M0 9h16M0 13h16" stroke="currentColor" stroke-width="1.5" fill="none"/></svg>
      </button>
      <span class="sep"></span>
      <!-- Lists -->
      <button type="button" :class="{ active: editor.isActive('bulletList') }" @click="editor.chain().focus().toggleBulletList().run()" title="无序列表">•</button>
      <button type="button" :class="{ active: editor.isActive('orderedList') }" @click="editor.chain().focus().toggleOrderedList().run()" title="有序列表">1.</button>
      <span class="sep"></span>
      <!-- Link -->
      <button type="button" :class="{ active: editor.isActive('link') }" @click="toggleLinkInput" title="插入链接">
        <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M10 13a5 5 0 0 0 7.54.54l3-3a5 5 0 0 0-7.07-7.07l-1.72 1.71"/><path d="M14 11a5 5 0 0 0-7.54-.54l-3 3a5 5 0 0 0 7.07 7.07l1.71-1.71"/></svg>
      </button>
      <template v-if="showLinkInput">
        <input ref="linkInputRef" v-model="linkUrl" class="rich-link-input" placeholder="https://..." @keydown.enter="setLink" @keydown.escape="showLinkInput=false" />
        <button type="button" class="rich-link-ok" @click="setLink" title="确定">✓</button>
        <button type="button" v-if="editor.isActive('link')" class="rich-link-remove" @click="removeLink" title="移除链接">✕</button>
      </template>
    </div>
    <EditorContent :editor="editor" class="rich-body" />
  </div>
</template>

<script setup>
import { ref, computed, watch, nextTick, onBeforeUnmount } from 'vue'
import { useEditor, EditorContent } from '@tiptap/vue-3'
import StarterKit from '@tiptap/starter-kit'
import Underline from '@tiptap/extension-underline'
import { TextStyleKit } from '@tiptap/extension-text-style'
import TextAlign from '@tiptap/extension-text-align'
import { Highlight } from '@tiptap/extension-highlight'

const props = defineProps({ modelValue: { type: String, default: '' }, placeholder: String })
const emit = defineEmits(['update:modelValue'])

const fontSizes = [10, 11, 12, 13, 14, 16, 18, 20, 24]

// Link editing state
const showLinkInput = ref(false)
const linkUrl = ref('')
const linkInputRef = ref(null)

const editor = useEditor({
  content: props.modelValue || '',
  extensions: [
    StarterKit,
    Underline,
    TextStyleKit,
    TextAlign.configure({ types: ['heading', 'paragraph'] }),
    Highlight.configure({ multicolor: true })
  ],
  onUpdate({ editor: e }) {
    emit('update:modelValue', e.getHTML())
  }
})

const currentColor = computed(() => editor.value?.getAttributes('textStyle').color || '')
const currentHighlight = computed(() => {
  const attrs = editor.value?.getAttributes('highlight')
  return attrs?.color || (editor.value?.isActive('highlight') ? '#ffff00' : '')
})

const setFontSize = (val) => {
  if (!val) {
    editor.value?.chain().focus().unsetFontSize().run()
  } else {
    editor.value?.chain().focus().setFontSize(val).run()
  }
}

// --- Link handling ---
const toggleLinkInput = () => {
  if (showLinkInput.value) {
    showLinkInput.value = false
    return
  }
  const prev = editor.value?.getAttributes('link')
  linkUrl.value = prev?.href || ''
  showLinkInput.value = true
  nextTick(() => linkInputRef.value?.focus())
}

const setLink = () => {
  const url = linkUrl.value.trim()
  if (!url) {
    removeLink()
    return
  }
  // Auto-prepend https:// if missing
  const href = /^https?:\/\//i.test(url) ? url : 'https://' + url
  editor.value?.chain().focus().extendMarkRange('link').setLink({ href }).run()
  showLinkInput.value = false
}

const removeLink = () => {
  editor.value?.chain().focus().extendMarkRange('link').unsetLink().run()
  showLinkInput.value = false
}

watch(() => props.modelValue, (val) => {
  if (editor.value && val !== editor.value.getHTML()) {
    editor.value.commands.setContent(val || '', false)
  }
})

onBeforeUnmount(() => { editor.value?.destroy() })
</script>

<style scoped>
.rich-editor {
  border: 1px solid #dcdfe6;
  border-radius: 4px;
  overflow: hidden;
  transition: border-color 0.2s;
}
.rich-editor:focus-within { border-color: #6B8DE3; }
.rich-toolbar {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 2px;
  padding: 4px 6px;
  background: #f5f7fa;
  border-bottom: 1px solid #e4e7ed;
}
.rich-toolbar button {
  border: none;
  background: transparent;
  cursor: pointer;
  padding: 2px 7px;
  border-radius: 3px;
  font-size: 12px;
  font-weight: 600;
  color: #606266;
  line-height: 22px;
  min-width: 24px;
}
.rich-toolbar button:hover { background: #e6e8eb; }
.rich-toolbar button.active { background: #6B8DE3; color: #fff; }
.rich-toolbar .sep { width: 1px; height: 16px; background: #dcdfe6; margin: 0 4px; }
.rich-select {
  border: 1px solid #dcdfe6;
  border-radius: 3px;
  padding: 1px 4px;
  font-size: 11px;
  color: #606266;
  background: #fff;
  cursor: pointer;
  line-height: 20px;
}
.rich-select:focus { outline: none; border-color: #6B8DE3; }
.rich-color-wrapper {
  display: flex;
  align-items: center;
  position: relative;
}
.rich-color-input {
  width: 24px;
  height: 22px;
  border: 1px solid #dcdfe6;
  border-radius: 3px;
  cursor: pointer;
  padding: 1px;
  background: #fff;
}
.rich-color-reset {
  position: absolute;
  top: -4px;
  right: -6px;
  width: 14px;
  height: 14px;
  padding: 0;
  font-size: 9px;
  line-height: 14px;
  text-align: center;
  border-radius: 50%;
  background: #909399;
  color: #fff;
  border: none;
  cursor: pointer;
}
.rich-body { min-height: 80px; padding: 8px 12px; font-size: 15px; line-height: 1.6; }
.rich-body :deep(.tiptap) { outline: none; min-height: 60px; }
.rich-body :deep(.tiptap p) { margin: 0; }
.rich-body :deep(.tiptap ul),
.rich-body :deep(.tiptap ol) { padding-left: 1.5em; margin: 4px 0; }
.rich-body :deep(.tiptap h1) { font-size: 18px; margin: 4px 0; }
.rich-body :deep(.tiptap h2) { font-size: 16px; margin: 4px 0; }
.rich-body :deep(.tiptap h3) { font-size: 14px; margin: 4px 0; }
.rich-body :deep(.tiptap a) { color: #6B8DE3; text-decoration: underline; cursor: pointer; }
.rich-link-input {
  border: 1px solid #6B8DE3;
  border-radius: 3px;
  padding: 1px 6px;
  font-size: 11px;
  width: 150px;
  outline: none;
  line-height: 20px;
}
.rich-link-ok, .rich-link-remove {
  border: none;
  background: transparent;
  cursor: pointer;
  padding: 1px 5px;
  border-radius: 3px;
  font-size: 11px;
  line-height: 20px;
  color: #606266;
}
.rich-link-ok:hover { background: #e6f4ea; color: #2da44e; }
.rich-link-remove:hover { background: #fce8e8; color: #cf222e; }
</style>
