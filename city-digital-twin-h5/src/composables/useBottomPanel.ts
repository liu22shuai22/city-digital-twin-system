import { ref, computed, onMounted, onBeforeUnmount } from 'vue'

export type PanelSnap = 'collapsed' | 'half' | 'full'

export interface BottomPanelOptions {
  tabBarPx?: number
  headerPx?: number
  collapsedPx?: number
  halfRatio?: number
  fullRatio?: number
  initialSnap?: PanelSnap
  /** 记住上次面板档位 */
  storageKey?: string
}

const SNAP_ORDER: PanelSnap[] = ['collapsed', 'half', 'full']

function readStoredSnap(key: string): PanelSnap | null {
  try {
    const v = localStorage.getItem(key) as PanelSnap
    return SNAP_ORDER.includes(v) ? v : null
  } catch {
    return null
  }
}

/**
 * 底部面板拖拽：collapsed / half / full 三档吸附
 * - 拖拽把手调节高度
 * - 单击：收起 ↔ 半屏
 * - 双击：半屏 ↔ 全屏
 * - 点击指示点：直达对应档位
 */
export function useBottomPanel(opts: BottomPanelOptions = {}) {
  const tabBarPx = opts.tabBarPx ?? 50
  const headerPx = opts.headerPx ?? 56
  const collapsedPx = opts.collapsedPx ?? 68
  const halfRatio = opts.halfRatio ?? 0.42
  const fullRatio = opts.fullRatio ?? 0.72
  const storageKey = opts.storageKey

  const saved = storageKey ? readStoredSnap(storageKey) : null
  const initialSnap = saved ?? opts.initialSnap ?? 'half'

  const panelSnap = ref<PanelSnap>(initialSnap)
  const panelHeightPx = ref(0)
  const isDraggingPanel = ref(false)

  let dragStartY = 0
  let dragStartHeight = 0
  let dragMoved = false
  let suppressNextTap = false
  let lastTapAt = 0

  const getContentHeight = () =>
    Math.max(200, window.innerHeight - tabBarPx - headerPx)

  const getSnapHeights = () => {
    const contentH = getContentHeight()
    return {
      collapsed: collapsedPx,
      half: Math.round(contentH * halfRatio),
      full: Math.round(contentH * fullRatio),
    }
  }

  const heightForSnap = (snap: PanelSnap) => getSnapHeights()[snap]

  const persistSnap = (snap: PanelSnap) => {
    if (!storageKey) return
    try {
      localStorage.setItem(storageKey, snap)
    } catch {
      /* ignore */
    }
  }

  const applySnap = (snap: PanelSnap) => {
    panelSnap.value = snap
    panelHeightPx.value = heightForSnap(snap)
    persistSnap(snap)
  }

  const snapFromHeight = (h: number): PanelSnap => {
    const { collapsed, half, full } = getSnapHeights()
    if (h < (collapsed + half) / 2) return 'collapsed'
    if (h < (half + full) / 2) return 'half'
    return 'full'
  }

  const syncHeight = () => {
    panelHeightPx.value = heightForSnap(panelSnap.value)
  }

  const onResize = () => syncHeight()

  onMounted(() => {
    applySnap(initialSnap)
    window.addEventListener('resize', onResize)
  })

  onBeforeUnmount(() => {
    window.removeEventListener('resize', onResize)
  })

  const panelExpanded = computed(() => panelSnap.value !== 'collapsed')

  const startDrag = (clientY: number) => {
    isDraggingPanel.value = true
    dragStartY = clientY
    dragStartHeight = panelHeightPx.value
    dragMoved = false
  }

  const moveDrag = (clientY: number) => {
    const delta = dragStartY - clientY
    if (Math.abs(delta) > 4) dragMoved = true
    const { collapsed, full } = getSnapHeights()
    const next = Math.min(full, Math.max(collapsed, dragStartHeight + delta))
    panelHeightPx.value = next
  }

  const endDrag = () => {
    if (!isDraggingPanel.value) return
    isDraggingPanel.value = false
    suppressNextTap = dragMoved
    dragMoved = false
    applySnap(snapFromHeight(panelHeightPx.value))
  }

  const onTouchStart = (e: TouchEvent) => {
    if (e.touches.length !== 1) return
    startDrag(e.touches[0].clientY)
  }

  const onTouchMove = (e: TouchEvent) => {
    if (!isDraggingPanel.value || e.touches.length !== 1) return
    e.preventDefault()
    moveDrag(e.touches[0].clientY)
  }

  const onTouchEnd = () => endDrag()

  const onMouseDown = (e: MouseEvent) => {
    startDrag(e.clientY)
    const onMouseMove = (ev: MouseEvent) => moveDrag(ev.clientY)
    const onMouseUp = () => {
      endDrag()
      document.removeEventListener('mousemove', onMouseMove)
      document.removeEventListener('mouseup', onMouseUp)
    }
    document.addEventListener('mousemove', onMouseMove)
    document.addEventListener('mouseup', onMouseUp)
  }

  const onSnapDotClick = (snap: PanelSnap, e?: Event) => {
    e?.stopPropagation()
    suppressNextTap = true
    applySnap(snap)
  }

  /** 单击：收起↔半屏；双击：半屏↔全屏 */
  const onHandleTap = () => {
    if (suppressNextTap) {
      suppressNextTap = false
      return
    }
    const now = Date.now()
    const isDouble = now - lastTapAt < 320
    lastTapAt = now

    if (isDouble) {
      if (panelSnap.value === 'full') applySnap('half')
      else if (panelSnap.value === 'collapsed') applySnap('full')
      else applySnap('full')
      return
    }

    if (panelSnap.value === 'collapsed') applySnap('half')
    else if (panelSnap.value === 'full') applySnap('half')
    else applySnap('collapsed')
  }

  const expandPanel = () => {
    if (panelSnap.value === 'collapsed') applySnap('half')
  }

  const collapsePanel = () => applySnap('collapsed')

  return {
    panelSnap,
    panelHeightPx,
    panelExpanded,
    isDraggingPanel,
    applySnap,
    expandPanel,
    collapsePanel,
    onTouchStart,
    onTouchMove,
    onTouchEnd,
    onMouseDown,
    onHandleTap,
    onSnapDotClick,
  }
}
