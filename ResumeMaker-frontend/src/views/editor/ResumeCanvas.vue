<template>
  <div class="canvas-outer">
    <div class="break-dock" title="拖拽到画布中插入分页">
      <div class="break-handle" draggable="true" @dragstart="onBreakDragStart" @dragend="dropTarget = null">
        <svg width="16" height="16" viewBox="0 0 16 16" fill="none"><path d="M2 8h12M8 2v12" stroke="currentColor" stroke-width="1.5" stroke-linecap="round"/></svg>
        <span>分页</span>
      </div>
    </div>
    <div class="canvas-wrapper">
      <!-- Measure container: OUTSIDE the zoom scroller so getBoundingClientRect is not affected by transform -->
      <div class="measure-container" ref="measureRef" :style="measureStyle">
        <template v-for="(mod, idx) in modules" :key="'m-'+idx">
          <component :is="getComp(mod.moduleType)" :module="mod" :selected="false" />
        </template>
      </div>
      <div class="canvas-scroller" :style="{ transform: `scale(${zoomLevel})`, transformOrigin: 'top center' }">
        <!-- Visible A4 pages -->
        <div v-for="(page, pi) in pages" :key="'p-'+pi" class="a4-page" :style="pageOuterStyle"
          @dragover.prevent="onDragOver($event,pi)" @dragleave="dropTarget=null" @drop.prevent="onDrop($event,pi)">
          <div class="page-clip" :style="{ height: page.clipH + 'px', overflow: 'hidden' }">
            <div :style="{ marginTop: -page.offsetY + 'px' }">
              <template v-for="(mod, idx) in modules" :key="'v-'+idx">
                <component :is="getComp(mod.moduleType)" :module="mod"
                  :selected="selectedModule===idx" @click="selectModule(idx)" />
              </template>
            </div>
          </div>
          <div v-if="page.breakId!=null" class="user-break-marker" :style="{top:(PAD+page.clipH)+'px'}">
            <span class="brk-line"></span>
            <span class="brk-label" @click="removeBreak(page.breakId)">分页断点 ✕</span>
            <span class="brk-line"></span>
          </div>
          <div v-if="dropTarget?.pi===pi" class="drop-indicator" :style="{top:dropTarget.y+'px'}"></div>
          <div class="page-num">{{ pi+1 }} / {{ pages.length }}</div>
        </div>
      </div>
      <div class="zoom-controls">
        <button class="zoom-btn" @click="zoomOut" :disabled="zoomLevel <= 0.5"><el-icon><ZoomOut /></el-icon></button>
        <span class="zoom-label" @click="zoomReset" title="点击重置">{{ Math.round(zoomLevel * 100) }}%</span>
        <button class="zoom-btn" @click="zoomIn" :disabled="zoomLevel >= 1.5"><el-icon><ZoomIn /></el-icon></button>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, watch, nextTick, onMounted, onBeforeUnmount } from 'vue'
import { useStore } from 'vuex'
import { ZoomIn, ZoomOut } from '@element-plus/icons-vue'
import BasicModule from './modules/BasicModule.vue'
import WorkModule from './modules/WorkModule.vue'
import ProjectModule from './modules/ProjectModule.vue'
import EducationModule from './modules/EducationModule.vue'
import SkillModule from './modules/SkillModule.vue'
import StrengthModule from './modules/StrengthModule.vue'

const W = 794, H = 1123, PAD = 40, CH = H - PAD * 2
const store = useStore()
const modules = computed(() => store.state.editor.modules)
const selectedModule = computed(() => store.state.editor.selectedModule)

const DEFAULT_RESUME_STYLE = {
  backgroundColor: '#ffffff',
  backgroundImage: '',
  primaryColor: '#2E3440',
  titleColor: '#2E3440',
  titleFontSize: 15,
  bodyFontSize: 15,
  lineColor: '#d0d3da',
  pagePadding: PAD
}

const parsedStyle = computed(() => {
  const raw = store.state.editor.styleConfig
  if (!raw) return { ...DEFAULT_RESUME_STYLE }
  try {
    const value = typeof raw === 'string' ? JSON.parse(raw) : raw
    return { ...DEFAULT_RESUME_STYLE, ...(value || {}) }
  } catch { return { ...DEFAULT_RESUME_STYLE } }
})

const pageOuterStyle = computed(() => {
  const sc = parsedStyle.value
  const base = { width: W + 'px', height: H + 'px', padding: (sc?.pagePadding || PAD) + 'px' }
  return {
    ...base,
    '--resume-primary': sc.primaryColor,
    '--resume-title-color': sc.titleColor,
    '--resume-title-size': sc.titleFontSize + 'px',
    '--resume-body-size': sc.bodyFontSize + 'px',
    '--resume-line-color': sc.lineColor,
    backgroundColor: sc.backgroundColor || '#fff',
    backgroundImage: sc.backgroundImage ? `url(${sc.backgroundImage})` : 'none',
    backgroundSize: 'cover',
  }
})

const userBreaks = ref([])
let brkId = 0

const zoomLevel = ref(1)
const zoomIn = () => { zoomLevel.value = Math.min(1.5, +(zoomLevel.value + 0.1).toFixed(1)) }
const zoomOut = () => { zoomLevel.value = Math.max(0.5, +(zoomLevel.value - 0.1).toFixed(1)) }
const zoomReset = () => { zoomLevel.value = 1 }

const canvasWrapperRef = ref(null)
const onWheel = (e) => {
  if (!e.ctrlKey) return
  e.preventDefault()
  if (e.deltaY < 0) zoomIn()
  else zoomOut()
}
onMounted(() => {
  canvasWrapperRef.value = document.querySelector('.canvas-wrapper')
  canvasWrapperRef.value?.addEventListener('wheel', onWheel, { passive: false })
})
onBeforeUnmount(() => {
  canvasWrapperRef.value?.removeEventListener('wheel', onWheel)
})

// ─── Pagination engine ───────────────────────────────────────────────
const measureRef = ref(null)
const totalH = ref(0)
const breakPts = ref([]) // sorted safe break Y positions

const measureStyle = computed(() => ({
  width: (W - PAD * 2) + 'px', position: 'absolute',
  left: '-9999px', top: '0', visibility: 'hidden', padding: '0'
}))

/**
 * Check if an element is a "leaf block": a block-level element with
 * no block-level children (i.e. it only contains inline content).
 * These are the atomic units we must never split across pages.
 */
const BLOCK_DISPLAYS = new Set(['block', 'flex', 'grid', 'list-item', 'table', 'table-row'])
function isLeafBlock(el) {
  const d = getComputedStyle(el).display
  if (!BLOCK_DISPLAYS.has(d)) return false
  for (const c of el.children) {
    if (BLOCK_DISPLAYS.has(getComputedStyle(c).display)) return false
  }
  return true
}

/**
 * Collect safe page-break positions by walking the measure container.
 *
 * Strategy:
 * 1. Find every "leaf block" element (block with no block children)
 * 2. For single-line leaves → record bottom as a break point
 * 3. For multi-line leaves → use Range.getClientRects() to find
 *    each line's bottom as a break point
 * 4. All coordinates use getBoundingClientRect (one coordinate system)
 */
function collect() {
  const el = measureRef.value
  if (!el) return
  totalH.value = el.scrollHeight
  const cTop = el.getBoundingClientRect().top
  const pts = new Set([0])

  const walk = (node) => {
    for (const child of node.children) {
      if (child.offsetHeight === 0) continue

      if (isLeafBlock(child)) {
        const lineBottoms = getLineBottoms(child, cTop)
        lineBottoms.forEach(b => pts.add(b))
      } else {
        pts.add(child.getBoundingClientRect().bottom - cTop)
        walk(child)
      }
    }
  }
  walk(el)

  pts.add(totalH.value)
  breakPts.value = [...pts].sort((a, b) => a - b)
}

/**
 * For a leaf block element, return the bottom Y of each visual line
 * by iterating its text nodes and using Range.getClientRects().
 */
function getLineBottoms(el, cTop) {
  const bottoms = new Set()
  const walker = document.createTreeWalker(el, NodeFilter.SHOW_TEXT, null)
  let tn
  while ((tn = walker.nextNode())) {
    if (!tn.textContent.trim()) continue
    const range = document.createRange()
    range.selectNodeContents(tn)
    for (const r of range.getClientRects()) {
      if (r.height < 2) continue
      bottoms.add(r.bottom - cTop)
    }
  }
  // Always include element's own bottom (padding/margin beyond last text line)
  bottoms.add(el.getBoundingClientRect().bottom - cTop)
  return [...bottoms]
}

function remeasure() { nextTick(() => nextTick(collect)) }
watch(modules, remeasure, { deep: true })
onMounted(remeasure)

let ro = null
onMounted(() => nextTick(() => {
  if (measureRef.value) {
    ro = new ResizeObserver(() => nextTick(collect))
    ro.observe(measureRef.value)
  }
}))
onBeforeUnmount(() => ro?.disconnect())

/** Snap Y to the nearest safe break point at or above (≤ y). */
function snap(y) {
  const e = breakPts.value
  if (!e.length) return y
  let lo = 0, hi = e.length - 1, best = 0
  while (lo <= hi) {
    const mid = (lo + hi) >> 1
    if (e[mid] <= y) { best = e[mid]; lo = mid + 1 }
    else { hi = mid - 1 }
  }
  return best || 0
}

/** Find the largest safe break point that fits within one page from start. */
function autoSnap(start) {
  const limit = start + CH
  const e = breakPts.value
  if (!e.length) return limit
  let lo = 0, hi = e.length - 1, best = start
  while (lo <= hi) {
    const mid = (lo + hi) >> 1
    if (e[mid] <= limit) { best = e[mid]; lo = mid + 1 }
    else { hi = mid - 1 }
  }
  return best > start ? best : limit
}

const pages = computed(() => {
  const total = totalH.value
  if (total <= 0) return [{ offsetY: 0, clipH: CH, breakId: null }]
  // Re-snap user breaks to current break points
  const ub = [...userBreaks.value]
    .map(b => ({ ...b, y: snap(b.y) }))
    .filter(b => b.y > 0 && b.y < total)
    .sort((a, b) => a.y - b.y)
  const result = []
  let y = 0
  while (y < total) {
    const autoEnd = autoSnap(y)
    const ubInRange = ub.find(b => b.y > y && b.y < autoEnd)
    if (ubInRange) {
      result.push({ offsetY: y, clipH: ubInRange.y - y, breakId: ubInRange.id })
      y = ubInRange.y
    } else {
      const end = Math.min(autoEnd, total)
      const isLast = end >= total
      // Last page: use full page height so nothing is clipped at the bottom
      result.push({ offsetY: y, clipH: isLast ? CH : (end - y), breakId: null })
      y = end
    }
  }
  if (!result.length) result.push({ offsetY: 0, clipH: CH, breakId: null })
  return result
})

// ─── User break drag & drop ─────────────────────────────────────────
function removeBreak(id) { userBreaks.value = userBreaks.value.filter(b => b.id !== id) }

const dropTarget = ref(null)
function onBreakDragStart(e) { e.dataTransfer.setData('text/plain', 'pb'); e.dataTransfer.effectAllowed = 'copy' }
function onDragOver(e, pi) {
  const r = e.currentTarget.getBoundingClientRect()
  const rawY = (e.clientY - r.top) / zoomLevel.value // convert screen px → pre-scale px
  dropTarget.value = { pi, y: Math.max(0, rawY - PAD) }
}
function onDrop(e, pi) {
  const r = e.currentTarget.getBoundingClientRect()
  const localY = (e.clientY - r.top) / zoomLevel.value // convert screen px → pre-scale px
  const page = pages.value[pi]
  const absY = page.offsetY + Math.max(0, localY - PAD)
  // Store raw position; pages computed will snap to nearest valid break point
  if (absY > 0 && absY < totalH.value) {
    userBreaks.value.push({ id: ++brkId, y: absY })
  }
  dropTarget.value = null
}

// ─── Helpers ─────────────────────────────────────────────────────────
function getComp(t) {
  return { BASIC: BasicModule, WORK: WorkModule, PROJECT: ProjectModule,
    EDUCATION: EducationModule, SKILL: SkillModule, STRENGTH: StrengthModule }[t] || BasicModule
}
function selectModule(i) { store.commit('editor/SET_SELECTED', i) }

// ─── Export ──────────────────────────────────────────────────────────
function buildExportPages() {
  const el = measureRef.value
  if (!el) return { container: null, clones: [] }
  const sc = parsedStyle.value
  const pad = sc?.pagePadding || PAD

  const container = document.createElement('div')
  container.style.cssText = 'position:fixed;left:-9999px;top:0;z-index:-1;'
  document.body.appendChild(container)

  const fullClone = el.cloneNode(true)
  fullClone.style.cssText = `width:${W - pad * 2}px;position:relative;left:auto;top:auto;visibility:visible;padding:0;`
  fullClone.querySelectorAll('.selected').forEach(n => n.classList.remove('selected'))
  // Rewrite cross-origin images to use backend proxy for html2canvas compatibility
  fullClone.querySelectorAll('img').forEach(img => {
    if (img.src && !img.src.startsWith('data:') && !img.src.startsWith(location.origin)) {
      img.src = '/api/image-proxy?url=' + encodeURIComponent(img.src)
    }
  })
  container.appendChild(fullClone)

  const clones = []
  for (const page of pages.value) {
    const wrapper = document.createElement('div')
    let cssVars = ''
    if (sc) {
      cssVars = `--resume-primary:${sc.primaryColor||'#2E3440'};--resume-title-color:${sc.titleColor||'#2E3440'};--resume-title-size:${(sc.titleFontSize||15)+'px'};--resume-body-size:${(sc.bodyFontSize||15)+'px'};--resume-line-color:${sc.lineColor||'#d0d3da'};`
    }
    wrapper.style.cssText = `width:${W}px;height:${H}px;padding:${pad}px;background-color:${sc?.backgroundColor||'#fff'};background-image:${sc?.backgroundImage?`url(${sc.backgroundImage})`:'none'};background-size:cover;position:relative;overflow:hidden;box-sizing:border-box;${cssVars}`
    const clip = document.createElement('div')
    clip.style.cssText = `height:${page.clipH}px;overflow:hidden;`
    const content = fullClone.cloneNode(true)
    content.style.marginTop = -page.offsetY + 'px'
    clip.appendChild(content)
    wrapper.appendChild(clip)
    container.appendChild(wrapper)
    clones.push(wrapper)
  }
  fullClone.remove()
  return { container, clones }
}

/** Build a self-contained document for the server-side Chromium renderer. */
async function buildPdfDocument(title = '简历') {
  const { container, clones } = buildExportPages()
  if (!container || !clones.length) return ''
  try {
    const css = [...document.styleSheets].map(sheet => {
      try { return [...sheet.cssRules].map(rule => rule.cssText).join('\n') } catch { return '' }
    }).join('\n')

    await Promise.all(clones.map(async page => {
      page.classList.add('native-pdf-page')
      await Promise.all([...page.querySelectorAll('img')].map(async img => {
        img.setAttribute('src', await imageToDataUrl(img.getAttribute('src')))
      }))
      if (page.style.backgroundImage && page.style.backgroundImage !== 'none') {
        const match = page.style.backgroundImage.match(/^url\(["']?(.*?)["']?\)$/)
        if (match?.[1]) page.style.backgroundImage = `url("${await imageToDataUrl(match[1])}")`
      }
      page.querySelectorAll('a[href]').forEach(link => {
        link.setAttribute('href', new URL(link.getAttribute('href'), location.origin).href)
      })
    }))
    const pagesHtml = clones.map(page => page.outerHTML).join('')

    return `<!doctype html><html><head><meta charset="UTF-8"><title>${escapeHtml(title)}</title><style>${css}
      @page { size: A4; margin: 0; }
      html, body { margin: 0 !important; padding: 0 !important; background: #fff; }
      .native-pdf-page { width: 210mm !important; height: 297mm !important; margin: 0 !important; overflow: hidden !important; box-shadow: none !important; border-radius: 0 !important; break-after: page; page-break-after: always; }
      .native-pdf-page:last-child { break-after: auto; page-break-after: auto; }
    </style></head><body>${pagesHtml}</body></html>`
  } finally { container.remove() }
}

async function imageToDataUrl(source) {
  if (!source || source.startsWith('data:')) return source || ''
  const absolute = new URL(source, location.origin)
  const requestUrl = absolute.origin === location.origin
    ? absolute.href
    : `/api/image-proxy?url=${encodeURIComponent(absolute.href)}`
  const token = store.state.user.token
  const response = await fetch(requestUrl, {
    credentials: 'include',
    headers: token ? { Authorization: `Bearer ${token}` } : {}
  })
  if (!response.ok) throw new Error('导出图片加载失败')
  const blob = await response.blob()
  return await new Promise((resolve, reject) => {
    const reader = new FileReader()
    reader.onload = () => resolve(reader.result)
    reader.onerror = reject
    reader.readAsDataURL(blob)
  })
}

function escapeHtml(value) {
  return String(value).replace(/[&<>"']/g, char => ({
    '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;'
  })[char])
}

defineExpose({ buildExportPages, buildPdfDocument })
</script>

<style scoped>
.canvas-outer { display: flex; flex: 1; overflow: hidden; }
.break-dock {
  width: 56px; display: flex; flex-direction: column; align-items: center;
  padding-top: 24px; background: var(--bg-subtle, #E3E6ED);
  border-right: 1px solid rgba(0,0,0,0.06); flex-shrink: 0;
}
.break-handle {
  display: flex; flex-direction: column; align-items: center; gap: 4px;
  padding: 10px 6px; border-radius: 8px; background: rgba(255,255,255,0.7);
  border: 1px dashed #b0b6c3; cursor: grab; color: #6B8DE3;
  font-size: 11px; user-select: none; transition: all 0.2s;
}
.break-handle:hover { background: rgba(107,141,227,0.1); border-color: #6B8DE3; }
.break-handle:active { cursor: grabbing; }
.canvas-wrapper {
  flex: 1; background: var(--bg-subtle, #E3E6ED); overflow: auto;
  display: flex; flex-direction: column; align-items: center; padding: 24px;
  position: relative;
}
.zoom-controls {
  position: sticky; bottom: 16px;
  display: flex; align-items: center; gap: 8px;
  padding: 6px 12px; border-radius: 20px;
  background: rgba(255,255,255,0.7); backdrop-filter: blur(10px);
  box-shadow: 0 2px 12px rgba(0,0,0,0.1);
  z-index: 20; user-select: none; margin-top: 12px;
}
.zoom-btn {
  display: flex; align-items: center; justify-content: center;
  width: 28px; height: 28px; border: none; border-radius: 50%;
  background: transparent; cursor: pointer; color: #5a5f6b;
  transition: all 0.2s;
}
.zoom-btn:hover:not(:disabled) { background: rgba(107,141,227,0.12); color: #6B8DE3; }
.zoom-btn:disabled { opacity: 0.35; cursor: not-allowed; }
.zoom-label {
  font-size: 12px; color: #5a5f6b; min-width: 40px;
  text-align: center; cursor: pointer; font-variant-numeric: tabular-nums;
}
.zoom-label:hover { color: #6B8DE3; }
.canvas-scroller {
  display: flex; flex-direction: column; gap: 28px;
  align-items: center; position: relative;
}
.a4-page {
  background: #fff; box-shadow: 0 4px 24px rgba(0,0,0,0.1), 0 1px 4px rgba(0,0,0,0.06);
  border-radius: 2px; position: relative; overflow: hidden; flex-shrink: 0;
}
.page-clip { position: relative; }
.measure-container { pointer-events: none; }
.page-num { position: absolute; bottom: 10px; right: 20px; color: #aaa; font-size: 12px; }
.user-break-marker {
  position: absolute; left: 20px; right: 20px;
  display: flex; align-items: center; gap: 6px; z-index: 5;
}
.brk-line { flex: 1; height: 2px; background: #E85D5D; }
.brk-label {
  font-size: 11px; color: #E85D5D; white-space: nowrap;
  padding: 2px 8px; border-radius: 8px; background: rgba(232,93,93,0.08);
  cursor: pointer; user-select: none; transition: background 0.2s;
}
.brk-label:hover { background: rgba(232,93,93,0.18); }
.drop-indicator {
  position: absolute; left: 20px; right: 20px; height: 2px;
  background: #6B8DE3; pointer-events: none; z-index: 10;
  box-shadow: 0 0 6px rgba(107,141,227,0.5);
}
@media (max-width: 900px) {
  .break-dock { display: none; }
  .a4-page { transform: scale(0.6); transform-origin: top center; }
}
@media (max-width: 600px) {
  .a4-page { transform: scale(0.4); transform-origin: top center; }
}
</style>
