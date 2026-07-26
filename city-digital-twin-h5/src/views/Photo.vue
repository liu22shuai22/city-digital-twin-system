<template>
  <div class="photo-page">
    <header class="page-top">
      <div class="title-wrap">
        <h1 class="page-title">随手拍</h1>
        <p class="page-sub">SegFormer 语义分割 · 街景舒适度</p>
      </div>
      <button type="button" class="history-btn" @click="goToHistory">
        <van-icon name="records" size="16" />
        <span>历史</span>
        <span v-if="photoCount > 0" class="history-badge">{{ photoCount }}</span>
      </button>
    </header>

    <div class="photo-body">
      <!-- 定位条：全局可见 -->
      <button
        type="button"
        class="loc-bar"
        :class="{ loading: isLocating }"
        @click="getLocation()"
      >
        <van-icon name="location" size="15" color="#1989fa" />
        <span class="loc-bar-text">{{ locationFull }}</span>
        <van-loading v-if="isLocating" type="spinner" color="#1989fa" size="14px" />
        <van-icon v-else name="replay" size="14" color="#969799" />
      </button>

      <!-- ── 空闲态 ── -->
      <template v-if="!selectedImage && !analysisResult">
        <div v-if="photoStats" class="stats-strip">
          <span>已拍 <strong>{{ photoCount }}</strong> 张</span>
          <span class="stats-dot" />
          <span>平均 <strong>{{ photoStats.avg }}</strong> 分</span>
          <span class="stats-dot" />
          <span>最高 <strong>{{ photoStats.max }}</strong> 分</span>
        </div>

        <div class="main-card">
          <div class="card-head">
            <p class="card-head-title">拍一张，读懂街道</p>
            <p class="card-head-sub">绿视率 · 开敞度 · 围合度</p>
          </div>

          <div class="flow-track">
            <div
              v-for="(step, i) in flowSteps"
              :key="step.label"
              class="flow-node"
              :class="{ active: activeFlowStep >= i, done: activeFlowStep > i }"
            >
              <span class="flow-dot">
                <van-icon v-if="activeFlowStep > i" name="success" size="10" color="#fff" />
                <van-icon v-else :name="step.icon" size="11" />
              </span>
              <span class="flow-label">{{ step.label }}</span>
              <span v-if="i < flowSteps.length - 1" class="flow-line" />
            </div>
          </div>

          <button type="button" class="capture-zone" @click="openCamera">
            <div class="capture-ring">
              <span class="capture-pulse" />
              <van-icon name="photograph" size="32" color="#fff" />
            </div>
            <p class="capture-title">点击拍照</p>
            <p class="capture-hint">对准街道，保持画面稳定</p>
          </button>

          <button type="button" class="album-link" @click="openAlbum">
            <van-icon name="photo-o" size="15" />
            从相册选择图片
            <van-icon name="arrow" size="12" color="#c8c9cc" />
          </button>
        </div>

        <section class="recent-section">
          <div class="section-head">
            <span class="section-title">我的街拍</span>
            <button v-if="recentPhotos.length" type="button" class="section-link" @click="goToHistory">
              全部 {{ photoCount }}
            </button>
          </div>

          <div class="recent-scroll">
            <button type="button" class="recent-add" @click="openCamera">
              <van-icon name="plus" size="22" color="#1989fa" />
              <span>拍一张</span>
            </button>

            <button
              v-for="item in recentPhotos"
              :key="item.id"
              type="button"
              class="recent-thumb"
              @click="goToHistory"
            >
              <img :src="resolveMediaUrl(item.imageUrl)" alt="" loading="lazy" />
              <span
                v-if="item.status === 'pending'"
                class="thumb-score pending"
              >
                分析中
              </span>
              <span
                v-else-if="item.status === 'failed' || item.comfortScore == null"
                class="thumb-score failed"
              >
                失败
              </span>
              <span v-else class="thumb-score" :class="getScoreLevel(item.comfortScore)">
                {{ item.comfortScore }}
              </span>
            </button>
          </div>
        </section>

        <div class="tips-inline">
          <span v-for="tip in shootTips" :key="tip.text" class="tip-chip">
            <van-icon :name="tip.icon" size="13" color="#1989fa" />
            {{ tip.text }}
          </span>
        </div>
      </template>

      <!-- ── 分析中 / 预览 ── -->
      <template v-else-if="selectedImage && !analysisResult">
        <div class="work-card">
          <div class="work-frame">
            <img :src="selectedImage" alt="街拍预览" class="work-img" />
            <button
              v-if="!analyzing"
              type="button"
              class="work-close"
              aria-label="取消"
              @click="clearImage"
            >
              <van-icon name="cross" size="16" color="#fff" />
            </button>

            <div v-if="analyzing" class="work-overlay">
              <div class="scan-line" />
              <van-loading type="spinner" color="#fff" size="32px" />
              <p class="work-overlay-title">AI 语义分割分析中</p>
              <p class="work-overlay-sub">{{ analyzeStageText }}</p>
            </div>
          </div>

          <div v-if="!analyzing" class="work-actions">
            <van-button round plain hairline block @click="clearImage">重新选择</van-button>
            <van-button round type="primary" block @click="handleAnalyze">开始分析</van-button>
          </div>
        </div>
      </template>

      <!-- ── 结果态 ── -->
      <template v-if="analysisResult">
        <div class="result-card">
          <div class="result-photo-wrap">
            <img v-if="selectedImage" :src="selectedImage" alt="" class="result-photo" />
            <div
              v-if="isAnalysisSuccess"
              class="result-photo-mask"
              :class="getScoreLevel(analysisResult.comfortScore!)"
            />
          </div>

          <div v-if="isAnalysisSuccess" class="result-body">
            <div class="score-dial-wrap">
              <div
                class="score-dial"
                :class="getScoreLevel(analysisResult.comfortScore!)"
                :style="{ '--score': analysisResult.comfortScore }"
              >
                <span class="dial-num">{{ analysisResult.comfortScore }}</span>
                <span class="dial-label">舒适度</span>
              </div>
              <div class="score-meta">
                <span class="score-level-tag" :class="getScoreLevel(analysisResult.comfortScore!)">
                  {{ getScoreLevelText(analysisResult.comfortScore!) }}
                </span>
                <p class="score-quote">{{ analysisResult.evaluation || '暂无评价' }}</p>
              </div>
            </div>

            <div class="metric-grid">
              <div v-for="m in metricItems" :key="m.key" class="metric-cell">
                <van-icon :name="m.icon" size="16" :color="m.color" />
                <span class="metric-cell-val">{{ m.value }}%</span>
                <span class="metric-cell-label">{{ m.label }}</span>
                <div class="metric-cell-bar">
                  <div class="metric-cell-fill" :class="m.barClass" :style="{ width: `${m.value}%` }" />
                </div>
              </div>
            </div>

            <div class="result-btns">
              <van-button round plain hairline block @click="resetShoot">再拍一张</van-button>
              <van-button round type="primary" block @click="goToHistory">查看全部街拍</van-button>
            </div>
          </div>

          <div v-else class="result-failed">
            <van-icon name="warning-o" size="40" color="#ff976a" />
            <p class="failed-title">分析未成功</p>
            <p class="failed-desc">{{ analysisResult.evaluation || '图片无法分析，请重新拍摄室外街景' }}</p>
            <div class="result-btns">
              <van-button round type="primary" block @click="resetShoot">重新拍摄</van-button>
            </div>
          </div>
        </div>
      </template>
    </div>

    <!-- 隐藏：相册选图（无 capture，不走摄像头） -->
    <input
      ref="albumInputRef"
      type="file"
      accept="image/*"
      class="hidden-file-input"
      @change="onAlbumFileChange"
    />
    <!-- 隐藏：移动端原生相机兜底 -->
    <input
      ref="cameraInputRef"
      type="file"
      accept="image/*"
      capture="environment"
      class="hidden-file-input"
      @change="onCameraFileChange"
    />

    <!-- 实时摄像头 -->
    <Teleport to="body">
      <div v-if="cameraOpen" class="camera-shell">
        <video
          ref="videoRef"
          class="camera-video"
          autoplay
          playsinline
          muted
        />
        <div class="camera-top">
          <button type="button" class="camera-close" aria-label="关闭" @click="closeCamera">
            <van-icon name="cross" size="22" color="#fff" />
          </button>
          <span class="camera-tip">对准街景后点击下方按钮拍摄</span>
        </div>
        <div class="camera-bottom">
          <button type="button" class="snap-btn" aria-label="拍摄" @click="captureFromCamera">
            <span class="snap-ring" />
          </button>
        </div>
      </div>
    </Teleport>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted, onActivated, onBeforeUnmount, nextTick } from 'vue'
import { useRouter } from 'vue-router'
import { showToast } from 'vant'
import { uploadPhoto, getMyLocation, getMyPhotos, pollPhotoAnalysis } from '@/api/index'
import type { StreetPhotoItem, StreetPhotoUploadResult } from '@/api/types'
import { useLocation } from '@/composables/useLocationStore'
import { resolveMediaUrl } from '@/utils/mediaUrl'

const emit = defineEmits<{
  openCamera: []
}>()

const router = useRouter()
const { currentLocation: sharedLocation } = useLocation()

const flowSteps = [
  { icon: 'photograph', label: '拍摄' },
  { icon: 'fire-o', label: '分析' },
  { icon: 'award-o', label: '报告' },
]

const shootTips = [
  { icon: 'eye-o', text: '平视' },
  { icon: 'sunny-o', text: '光线足' },
  { icon: 'aim', text: '街道居中' },
]

const selectedImage = ref('')
const analyzing = ref(false)
const cameraOpen = ref(false)
const albumInputRef = ref<HTMLInputElement | null>(null)
const cameraInputRef = ref<HTMLInputElement | null>(null)
const videoRef = ref<HTMLVideoElement | null>(null)
let mediaStream: MediaStream | null = null
const analysisResult = ref<StreetPhotoUploadResult | null>(null)
const currentLocation = ref<{ lng: number; lat: number; address?: string } | null>(null)
const isLocating = ref(false)
const recentPhotos = ref<StreetPhotoItem[]>([])
const photoCount = ref(0)
const analyzeStage = ref(0)

const analyzeStages = ['上传街景照片…', '语义分割识别中…', '计算舒适度指标…']

const analyzeStageText = computed(() => analyzeStages[analyzeStage.value] ?? analyzeStages[0])

const activeFlowStep = computed(() => {
  if (analysisResult.value?.status === 'completed') return 2
  if (selectedImage.value || analysisResult.value) return 1
  return 0
})

const locationFull = computed(() => {
  if (isLocating.value) return '正在定位…'
  const addr = currentLocation.value?.address?.trim()
  if (addr) return addr
  const loc = currentLocation.value
  if (loc?.lat != null && loc?.lng != null) {
    return `${loc.lat.toFixed(4)}°N, ${loc.lng.toFixed(4)}°E`
  }
  return '点击获取当前拍摄位置'
})

const hasValidLocation = computed(() => {
  const loc = currentLocation.value
  if (!loc?.lng || !loc?.lat) return false
  if (Math.abs(loc.lng) < 0.0001 && Math.abs(loc.lat) < 0.0001) return false
  if (loc.lng < -180 || loc.lng > 180 || loc.lat < -90 || loc.lat > 90) return false
  return true
})

const isAnalysisSuccess = computed(
  () =>
    analysisResult.value?.status === 'completed' &&
    analysisResult.value.comfortScore != null
)

const photoStats = computed(() => {
  const completed = recentPhotos.value.filter(
    (p) => p.status !== 'failed' && p.comfortScore != null
  )
  if (!completed.length) return null
  const scores = completed.map((p) => p.comfortScore!)
  const avg = Math.round(scores.reduce((a, b) => a + b, 0) / scores.length)
  const max = Math.max(...scores)
  return { avg, max }
})

const metricItems = computed(() => {
  if (!analysisResult.value || !isAnalysisSuccess.value) return []
  const r = analysisResult.value
  return [
    {
      key: 'green',
      label: '绿视率',
      icon: 'flower-o',
      color: '#07c160',
      barClass: 'green',
      value: Math.round((r.greenRatio || 0) * 100),
    },
    {
      key: 'open',
      label: '开敞度',
      icon: 'enlarge',
      color: '#1989fa',
      barClass: 'blue',
      value: Math.round((r.openness || 0) * 100),
    },
    {
      key: 'enclose',
      label: '围合度',
      icon: 'cluster-o',
      color: '#ff976a',
      barClass: 'orange',
      value: Math.round((r.enclosure || 0) * 100),
    },
  ]
})

let stageTimer: ReturnType<typeof setInterval> | null = null

const startStageTimer = () => {
  analyzeStage.value = 0
  stageTimer = setInterval(() => {
    analyzeStage.value = Math.min(analyzeStage.value + 1, analyzeStages.length - 1)
  }, 1200)
}

const stopStageTimer = () => {
  if (stageTimer) {
    clearInterval(stageTimer)
    stageTimer = null
  }
}

const ensureLocation = (): boolean => {
  if (hasValidLocation.value) return true
  showToast('请先获取拍摄位置')
  getLocation(true)
  return false
}

const stopMediaStream = () => {
  if (mediaStream) {
    mediaStream.getTracks().forEach((track) => track.stop())
    mediaStream = null
  }
  if (videoRef.value) {
    videoRef.value.srcObject = null
  }
}

const closeCamera = () => {
  cameraOpen.value = false
  stopMediaStream()
}

const readImageFile = (file: File): Promise<string> => {
  return new Promise((resolve, reject) => {
    if (!file.type.startsWith('image/')) {
      reject(new Error('not image'))
      return
    }
    const reader = new FileReader()
    reader.onload = () => resolve(reader.result as string)
    reader.onerror = () => reject(reader.error)
    reader.readAsDataURL(file)
  })
}

const applySelectedImage = async (dataUrl: string) => {
  if (!ensureLocation()) return
  selectedImage.value = dataUrl
  analysisResult.value = null
  await nextTick()
  handleAnalyze()
}

const processImageFile = async (file: File | undefined) => {
  if (!file) return
  try {
    const dataUrl = await readImageFile(file)
    await applySelectedImage(dataUrl)
  } catch {
    showToast('请选择图片文件')
  }
}

const onAlbumFileChange = (e: Event) => {
  const input = e.target as HTMLInputElement
  const file = input.files?.[0]
  input.value = ''
  processImageFile(file)
}

const onCameraFileChange = (e: Event) => {
  const input = e.target as HTMLInputElement
  const file = input.files?.[0]
  input.value = ''
  processImageFile(file)
}

const openAlbum = () => {
  if (!ensureLocation()) return
  albumInputRef.value?.click()
}

const openCamera = async () => {
  emit('openCamera')

  if (analyzing.value) return
  if (!ensureLocation()) return

  if (navigator.mediaDevices?.getUserMedia) {
    try {
      stopMediaStream()
      mediaStream = await navigator.mediaDevices.getUserMedia({
        video: {
          facingMode: { ideal: 'environment' },
          width: { ideal: 1920 },
          height: { ideal: 1080 },
        },
        audio: false,
      })
      cameraOpen.value = true
      await nextTick()
      if (videoRef.value) {
        videoRef.value.srcObject = mediaStream
        await videoRef.value.play()
      }
      return
    } catch (err) {
      console.warn('getUserMedia failed, fallback to native camera', err)
    }
  }

  // 兜底：移动端系统相机
  if (cameraInputRef.value) {
    cameraInputRef.value.click()
    return
  }

  showToast('无法打开摄像头，请从相册选择')
  openAlbum()
}

const captureFromCamera = () => {
  const video = videoRef.value
  if (!video || !video.videoWidth) {
    showToast('摄像头未就绪')
    return
  }

  const canvas = document.createElement('canvas')
  canvas.width = video.videoWidth
  canvas.height = video.videoHeight
  const ctx = canvas.getContext('2d')
  if (!ctx) return

  ctx.drawImage(video, 0, 0, canvas.width, canvas.height)
  const dataUrl = canvas.toDataURL('image/jpeg', 0.88)
  closeCamera()
  applySelectedImage(dataUrl)
}

const clearImage = () => {
  if (analyzing.value) return
  selectedImage.value = ''
  analysisResult.value = null
  stopStageTimer()
}

const resetShoot = () => {
  clearImage()
}

const handleAnalyze = async () => {
  if (!selectedImage.value || analyzing.value) return
  if (!ensureLocation()) return

  const loc = currentLocation.value!
  analyzing.value = true
  startStageTimer()
  try {
    const uploadRes = await uploadPhoto({
      imageBase64: selectedImage.value,
      lng: loc.lng,
      lat: loc.lat,
    })

    if (uploadRes.status === 'pending' && uploadRes.photoId) {
      const result = await pollPhotoAnalysis(uploadRes.photoId)
      analysisResult.value = result
      if (result.status === 'completed' && result.comfortScore != null) {
        showToast({ message: '分析完成', icon: 'success' })
        loadRecentPhotos()
      } else {
        showToast(result.evaluation || '分析失败，请重新拍摄')
      }
      return
    }

    analysisResult.value = uploadRes
    if (uploadRes.status === 'completed' && uploadRes.comfortScore != null) {
      showToast({ message: '分析完成', icon: 'success' })
      loadRecentPhotos()
    } else {
      showToast(uploadRes.evaluation || '分析失败，请重新拍摄')
    }
  } catch (e) {
    console.error('分析失败', e)
    const message =
      e instanceof Error && (e.message.includes('拍摄位置') || e.message.includes('超时'))
        ? e.message.includes('超时')
          ? '分析超时，请稍后到历史记录查看'
          : '请先获取拍摄位置'
        : '分析失败，请重试'
    showToast(message)
    if (!(e instanceof Error && e.message.includes('超时'))) {
      selectedImage.value = ''
      analysisResult.value = null
    }
  } finally {
    analyzing.value = false
    stopStageTimer()
  }
}

const goToHistory = () => {
  router.push('/photo-history')
}

const getLocation = async (silent = false) => {
  if (isLocating.value) return
  isLocating.value = true
  if (!silent) showToast('正在定位中')

  try {
    const loc = await getMyLocation()
    currentLocation.value = loc
  } catch {
    if (!silent) {
      showToast('获取位置失败，请检查定位权限后重试')
    }
  } finally {
    isLocating.value = false
  }
}

const loadRecentPhotos = async () => {
  try {
    const list = await getMyPhotos()
    photoCount.value = list?.length ?? 0
    recentPhotos.value = (list ?? []).slice(0, 8)
  } catch {
    /* 静默 */
  }
}

const getScoreLevel = (score: number) => {
  if (score >= 70) return 'high'
  if (score >= 50) return 'medium'
  if (score >= 30) return 'low'
  return 'critical'
}

const getScoreLevelText = (score: number) => {
  if (score >= 70) return '很舒适'
  if (score >= 50) return '较舒适'
  if (score >= 30) return '一般'
  return '需改善'
}

onMounted(() => {
  const shared = sharedLocation.value
  if (shared?.lng && shared?.lat) {
    currentLocation.value = {
      lng: shared.lng,
      lat: shared.lat,
      address: shared.address,
    }
  }
  getLocation(true)
  loadRecentPhotos()
})

onActivated(() => {
  loadRecentPhotos()
  if (!currentLocation.value && !isLocating.value) {
    getLocation(true)
  }
})

onBeforeUnmount(() => {
  closeCamera()
  stopStageTimer()
})
</script>

<style scoped>
.photo-page {
  --blue: #1989fa;
  --green: #07c160;
  --orange: #ff976a;
  --red: #ee0a24;
  min-height: 100vh;
  min-height: 100dvh;
  background: #f4f6f9;
}

.page-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: calc(env(safe-area-inset-top, 0px) + 8px) 16px 6px;
}

.page-title {
  font-size: 22px;
  font-weight: 700;
  color: #323233;
  line-height: 1.2;
}

.page-sub {
  margin-top: 2px;
  font-size: 12px;
  color: #969799;
}

.history-btn {
  display: flex;
  align-items: center;
  gap: 4px;
  padding: 7px 12px;
  border: none;
  border-radius: 20px;
  background: #fff;
  color: #646566;
  font-size: 13px;
  box-shadow: 0 2px 8px rgba(15, 35, 80, 0.08);
}

.history-btn:active {
  transform: scale(0.97);
}

.history-badge {
  min-width: 18px;
  height: 18px;
  padding: 0 5px;
  border-radius: 9px;
  background: var(--blue);
  color: #fff;
  font-size: 11px;
  line-height: 18px;
  text-align: center;
}

.photo-body {
  padding: 0 14px;
  padding-bottom: calc(var(--app-tabbar-reserve, 66px) + 16px);
}

/* 定位 */
.loc-bar {
  display: flex;
  align-items: center;
  gap: 6px;
  width: 100%;
  padding: 10px 12px;
  margin-bottom: 12px;
  border: none;
  border-radius: 12px;
  background: #fff;
  box-shadow: 0 1px 6px rgba(15, 35, 80, 0.06);
  text-align: left;
}

.loc-bar-text {
  flex: 1;
  font-size: 13px;
  color: #646566;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.stats-strip {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 10px;
  padding: 8px 12px;
  margin-bottom: 10px;
  border-radius: 10px;
  background: rgba(25, 137, 250, 0.08);
  font-size: 12px;
  color: #646566;
}

.stats-strip strong {
  color: var(--blue);
  font-weight: 700;
}

.stats-dot {
  width: 3px;
  height: 3px;
  border-radius: 50%;
  background: #c8c9cc;
}

/* 主卡片 */
.main-card {
  background: #fff;
  border-radius: 16px;
  padding: 0 0 14px;
  margin-bottom: 14px;
  box-shadow: 0 2px 16px rgba(15, 35, 80, 0.07);
  overflow: hidden;
}

.card-head {
  padding: 16px 16px 12px;
  background: linear-gradient(135deg, #1677e6, #4dabf7);
  color: #fff;
}

.card-head-title {
  font-size: 17px;
  font-weight: 700;
  margin-bottom: 2px;
}

.card-head-sub {
  font-size: 12px;
  opacity: 0.88;
}

.flow-track {
  display: flex;
  padding: 14px 16px 4px;
  gap: 0;
}

.flow-node {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 5px;
  position: relative;
}

.flow-dot {
  width: 28px;
  height: 28px;
  border-radius: 50%;
  background: #f2f3f5;
  color: #969799;
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 1;
  transition: all 0.25s ease;
}

.flow-node.active .flow-dot {
  background: rgba(25, 137, 250, 0.12);
  color: var(--blue);
  border: 1.5px solid rgba(25, 137, 250, 0.35);
}

.flow-node.done .flow-dot {
  background: var(--blue);
  color: #fff;
  border: none;
}

.flow-label {
  font-size: 10px;
  color: #969799;
}

.flow-node.active .flow-label {
  color: var(--blue);
  font-weight: 600;
}

.flow-line {
  position: absolute;
  top: 14px;
  left: calc(50% + 18px);
  width: calc(100% - 36px);
  height: 2px;
  background: #ebedf0;
}

.flow-node.done .flow-line {
  background: var(--blue);
}

.capture-zone {
  display: flex;
  flex-direction: column;
  align-items: center;
  width: 100%;
  margin: 8px 16px 0;
  padding: 24px 16px 20px;
  border: 2px dashed #d8e6f5;
  border-radius: 14px;
  background: linear-gradient(180deg, #f8fbff, #fff);
  cursor: pointer;
  -webkit-tap-highlight-color: transparent;
  box-sizing: border-box;
  max-width: calc(100% - 32px);
}

.capture-zone:active {
  border-color: var(--blue);
}

.capture-ring {
  position: relative;
  width: 64px;
  height: 64px;
  border-radius: 50%;
  background: linear-gradient(145deg, #4dabf7, var(--blue));
  display: flex;
  align-items: center;
  justify-content: center;
  margin-bottom: 12px;
  box-shadow: 0 6px 18px rgba(25, 137, 250, 0.35);
}

.capture-pulse {
  position: absolute;
  inset: -5px;
  border-radius: 50%;
  border: 2px solid rgba(25, 137, 250, 0.3);
  animation: pulse 2.2s ease-out infinite;
}

@keyframes pulse {
  0% { transform: scale(0.95); opacity: 0.7; }
  70% { transform: scale(1.1); opacity: 0; }
  100% { opacity: 0; }
}

.capture-title {
  font-size: 16px;
  font-weight: 600;
  color: #323233;
  margin-bottom: 2px;
}

.capture-hint {
  font-size: 12px;
  color: #969799;
}

.album-link {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 6px;
  width: calc(100% - 32px);
  margin: 12px 16px 4px;
  padding: 10px 0;
  border: none;
  background: none;
  font-size: 13px;
  color: #646566;
  cursor: pointer;
}

/* 最近 */
.recent-section {
  margin-bottom: 12px;
}

.section-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 10px;
  padding: 0 2px;
}

.section-title {
  font-size: 14px;
  font-weight: 600;
  color: #323233;
}

.section-link {
  border: none;
  background: none;
  font-size: 13px;
  color: var(--blue);
  padding: 4px;
}

.recent-scroll {
  display: flex;
  gap: 10px;
  overflow-x: auto;
  -webkit-overflow-scrolling: touch;
}

.recent-scroll::-webkit-scrollbar {
  display: none;
}

.hidden-file-input {
  position: fixed;
  left: -9999px;
  width: 0;
  height: 0;
  opacity: 0;
  pointer-events: none;
}

/* 实时摄像头 */
.camera-shell {
  position: fixed;
  inset: 0;
  z-index: 3000;
  background: #000;
  display: flex;
  flex-direction: column;
}

.camera-video {
  position: absolute;
  inset: 0;
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.camera-top {
  position: relative;
  z-index: 2;
  display: flex;
  align-items: center;
  gap: 12px;
  padding: calc(env(safe-area-inset-top, 0px) + 12px) 16px 12px;
  background: linear-gradient(180deg, rgba(0, 0, 0, 0.45), transparent);
}

.camera-close {
  width: 36px;
  height: 36px;
  border: none;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.15);
  display: flex;
  align-items: center;
  justify-content: center;
}

.camera-tip {
  font-size: 13px;
  color: rgba(255, 255, 255, 0.9);
}

.camera-bottom {
  position: absolute;
  bottom: 0;
  left: 0;
  right: 0;
  z-index: 2;
  display: flex;
  justify-content: center;
  padding: 24px 16px calc(env(safe-area-inset-bottom, 0px) + 28px);
  background: linear-gradient(0deg, rgba(0, 0, 0, 0.5), transparent);
}

.snap-btn {
  width: 72px;
  height: 72px;
  border: none;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.25);
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 0;
}

.snap-ring {
  width: 58px;
  height: 58px;
  border-radius: 50%;
  background: #fff;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.25);
}

.snap-btn:active .snap-ring {
  transform: scale(0.94);
}

.recent-add {
  flex-shrink: 0;
  width: 76px;
  height: 76px;
  border: 1.5px dashed #c8d8ee;
  border-radius: 12px;
  background: #fff;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 4px;
  font-size: 11px;
  color: var(--blue);
}

.recent-thumb {
  position: relative;
  flex-shrink: 0;
  width: 76px;
  height: 76px;
  border: none;
  border-radius: 12px;
  overflow: hidden;
  padding: 0;
  box-shadow: 0 2px 8px rgba(15, 35, 80, 0.1);
}

.recent-thumb img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.thumb-score {
  position: absolute;
  bottom: 4px;
  left: 4px;
  padding: 1px 6px;
  border-radius: 8px;
  font-size: 10px;
  font-weight: 700;
  color: #fff;
}

.thumb-score.high { background: var(--green); }
.thumb-score.medium { background: var(--orange); }
.thumb-score.low { background: var(--orange); }
.thumb-score.critical { background: var(--red); }
.thumb-score.failed {
  background: #969799;
  font-size: 10px;
  padding: 0 4px;
}

.thumb-score.pending {
  background: #1989fa;
  font-size: 10px;
  padding: 0 4px;
}

.result-failed {
  padding: 28px 20px 24px;
  text-align: center;
}

.failed-title {
  margin: 12px 0 8px;
  font-size: 18px;
  font-weight: 700;
  color: #323233;
}

.failed-desc {
  margin: 0 0 20px;
  font-size: 14px;
  line-height: 1.6;
  color: #646566;
}

.tips-inline {
  display: flex;
  justify-content: center;
  gap: 8px;
  flex-wrap: wrap;
}

.tip-chip {
  display: flex;
  align-items: center;
  gap: 4px;
  padding: 6px 12px;
  border-radius: 16px;
  background: #fff;
  font-size: 11px;
  color: #646566;
  box-shadow: 0 1px 4px rgba(15, 35, 80, 0.06);
}

/* 分析中 */
.work-card {
  background: #fff;
  border-radius: 16px;
  overflow: hidden;
  box-shadow: 0 4px 20px rgba(15, 35, 80, 0.1);
}

.work-frame {
  position: relative;
  aspect-ratio: 4 / 3;
  background: #1a1a1a;
}

.work-img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  display: block;
}

.work-close {
  position: absolute;
  top: 12px;
  right: 12px;
  width: 32px;
  height: 32px;
  border: none;
  border-radius: 50%;
  background: rgba(0, 0, 0, 0.5);
  display: flex;
  align-items: center;
  justify-content: center;
}

.work-overlay {
  position: absolute;
  inset: 0;
  background: rgba(0, 0, 0, 0.55);
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 6px;
  color: #fff;
}

.scan-line {
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  height: 2px;
  background: linear-gradient(90deg, transparent, var(--blue), transparent);
  animation: scan 2s ease-in-out infinite;
}

@keyframes scan {
  0% { top: 10%; opacity: 0; }
  15% { opacity: 1; }
  85% { opacity: 1; }
  100% { top: 90%; opacity: 0; }
}

.work-overlay-title {
  font-size: 16px;
  font-weight: 600;
  margin-top: 10px;
}

.work-overlay-sub {
  font-size: 12px;
  opacity: 0.85;
}

.work-actions {
  display: flex;
  gap: 10px;
  padding: 14px;
}

.work-actions .van-button {
  flex: 1;
}

/* 结果 */
.result-card {
  border-radius: 16px;
  overflow: hidden;
  background: #fff;
  box-shadow: 0 4px 24px rgba(15, 35, 80, 0.12);
}

.result-photo-wrap {
  position: relative;
  aspect-ratio: 16 / 10;
  background: #323233;
}

.result-photo {
  width: 100%;
  height: 100%;
  object-fit: cover;
  display: block;
}

.result-photo-mask {
  position: absolute;
  inset: 0;
  background: linear-gradient(180deg, transparent 40%, rgba(0, 0, 0, 0.35) 100%);
}

.result-photo-mask.high {
  background: linear-gradient(180deg, transparent 40%, rgba(7, 193, 96, 0.4) 100%);
}

.result-body {
  padding: 16px;
}

.score-dial-wrap {
  display: flex;
  align-items: center;
  gap: 16px;
  margin-bottom: 16px;
}

.score-dial {
  --score: 0;
  width: 84px;
  height: 84px;
  border-radius: 50%;
  flex-shrink: 0;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  background:
    radial-gradient(circle at center, #fff 58%, transparent 59%),
    conic-gradient(var(--dial-color) calc(var(--score) * 3.6deg), #eef1f5 0);
}

.score-dial.high { --dial-color: var(--green); }
.score-dial.medium { --dial-color: var(--orange); }
.score-dial.low { --dial-color: var(--orange); }
.score-dial.critical { --dial-color: var(--red); }

.dial-num {
  font-size: 28px;
  font-weight: 800;
  color: #323233;
  line-height: 1;
}

.dial-label {
  font-size: 10px;
  color: #969799;
  margin-top: 2px;
}

.score-level-tag {
  display: inline-block;
  padding: 4px 12px;
  border-radius: 12px;
  font-size: 14px;
  font-weight: 700;
  margin-bottom: 6px;
}

.score-level-tag.high { background: #e8f8ef; color: #07c160; }
.score-level-tag.medium { background: #fff3e8; color: #e67e22; }
.score-level-tag.low { background: #fff8e6; color: #f5a623; }
.score-level-tag.critical { background: #ffeaea; color: var(--red); }

.score-quote {
  font-size: 13px;
  color: #646566;
  line-height: 1.55;
}

.metric-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 8px;
  margin-bottom: 16px;
}

.metric-cell {
  padding: 10px 8px;
  border-radius: 12px;
  background: #f7f8fa;
  text-align: center;
}

.metric-cell-val {
  display: block;
  font-size: 18px;
  font-weight: 700;
  color: #323233;
  margin: 4px 0 2px;
}

.metric-cell-label {
  font-size: 10px;
  color: #969799;
}

.metric-cell-bar {
  height: 3px;
  border-radius: 2px;
  background: #ebedf0;
  margin-top: 8px;
  overflow: hidden;
}

.metric-cell-fill {
  height: 100%;
  border-radius: 2px;
  transition: width 0.6s cubic-bezier(0.22, 1, 0.36, 1);
}

.metric-cell-fill.green { background: var(--green); }
.metric-cell-fill.blue { background: var(--blue); }
.metric-cell-fill.orange { background: var(--orange); }

.result-btns {
  display: flex;
  flex-direction: column;
  gap: 10px;
}
</style>
