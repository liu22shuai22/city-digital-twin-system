<template>
  <div class="photo-history-page">
    <van-nav-bar
      title="我的街拍"
      left-arrow
      class="custom-nav"
      @click-left="handleBack"
    />
    
    <div class="history-content">
      <van-loading v-if="loading && photos.length === 0 && displayItems.length === 0" class="loading" />

      <template v-else>
        <section v-if="photos.length === 0" class="primary-empty">
          <div class="primary-icon" aria-hidden="true">
            <van-icon name="photograph" size="36" color="#1989fa" />
          </div>
          <h1 class="primary-title">还没有街拍记录</h1>
          <p class="primary-desc">拍下身边的街道，马上生成舒适度报告</p>
          <button type="button" class="primary-shoot-btn" @click="goToPhoto">
            <van-icon name="photograph" />
            去拍摄第一张
          </button>
        </section>

        <!-- AI 生图始终可见，不因已有实拍记录而消失 -->
        <section class="inspiration-section">
          <div class="section-header">
            <h2 class="section-title">
              <span class="title-main">AI 灵感街景</span>
              <span class="title-sub">文生图，或基于实拍做「改造想象」</span>
            </h2>
          </div>

          <div class="ai-input-section">
            <input
              v-model="aiPrompt"
              type="text"
              class="ai-input"
              placeholder="例如：雨后的林荫街道…"
              maxlength="80"
              @keyup.enter="handleGenerateImage"
            />

            <div v-if="photos.length > 0" class="source-photo-row">
              <button
                type="button"
                class="source-clear"
                :class="{ active: !selectedPhotoId }"
                @click="selectedPhotoId = null"
              >
                纯文生图
              </button>
              <button
                v-for="photo in photos.slice(0, 6)"
                :key="photo.id"
                type="button"
                class="source-thumb"
                :class="{ active: selectedPhotoId === photo.id }"
                @click="selectedPhotoId = photo.id"
              >
                <LazyImage :src="resolveMediaUrl(photo.imageUrl)" alt="参考街拍" />
              </button>
            </div>
            <p v-if="selectedPhotoId" class="source-hint">已选实拍：将按描述做改造想象（图生图）</p>

            <button
              type="button"
              class="generate-btn"
              :class="{ loading: isGenerating }"
              :disabled="isGenerating || !aiPrompt.trim()"
              @click="handleGenerateImage"
            >
              <van-loading v-if="isGenerating" size="18px" color="#fff" />
              <van-icon v-else name="smile-o" />
              <span>{{ generateButtonLabel }}</span>
            </button>

            <div class="suggestions-container">
              <button
                v-for="suggestion in promptSuggestions"
                :key="suggestion"
                type="button"
                class="suggestion-tag"
                @click="selectSuggestion(suggestion)"
              >
                {{ suggestion }}
              </button>
            </div>
          </div>

          <div v-if="isGenerating" class="generating-panel">
            <van-loading size="24px" color="#1989fa" />
            <p>{{ selectedPhotoId ? '正在基于街拍生成改造想象…' : '正在根据描述生成街景…' }}</p>
          </div>

          <div v-else-if="generateError" class="error-state">
            <van-icon name="warning-o" size="28" color="#ff976a" />
            <p class="error-text">{{ generateErrorMsg || '生成失败了，再试一次吧' }}</p>
            <button type="button" class="retry-btn" @click="handleGenerateImage">
              重新生成
            </button>
          </div>

          <div v-if="!isGenerating && displayItems.length > 0" class="inspiration-display">
            <div class="inspiration-grid">
              <div
                v-for="(item, index) in displayItems"
                :key="item.id"
                class="inspiration-card"
                :class="{ 'new-card': item.isNew }"
                :style="{ animationDelay: `${index * 0.15}s` }"
              >
                <div class="card-image-wrapper">
                  <LazyImage :src="resolveMediaUrl(item.imageUrl)" :alt="item.title" class="card-image" />
                  <div class="ai-badge">{{ item.mode === 'img2img' ? '改造想象' : 'AI 生成' }}</div>
                </div>
                <div class="card-content">
                  <div class="card-prompt-wrapper">
                    <span class="card-prompt">{{ item.prompt }}</span>
                  </div>
                  <div class="card-buttons">
                    <button type="button" class="card-btn download" @click="downloadImage(item)">
                      <van-icon name="down" />
                      <span>下载</span>
                    </button>
                    <button type="button" class="card-btn share" @click="shareImage(item)">
                      <van-icon name="share-o" />
                      <span>分享</span>
                    </button>
                  </div>
                </div>
              </div>
            </div>

            <div v-if="photos.length === 0" class="shooting-reminder">
              <p class="reminder-text">想记录真实街景舒适度？</p>
              <button type="button" class="go-shoot-btn" @click="goToPhoto">
                去实拍分析
              </button>
            </div>
          </div>
        </section>

        <van-list
          v-if="photos.length > 0"
          :finished="finished"
          v-model:loading="loading"
          :immediate-check="false"
          class="photo-list"
        >
          <div class="list-section-title">我的实拍</div>
          <van-cell
            v-for="photo in photos"
            :key="photo.id"
            clickable
            @click="showDetail(photo)"
            class="photo-item"
          >
            <div class="photo-thumb">
              <LazyImage :src="resolveMediaUrl(photo.imageUrl)" alt="街拍照片" />
            </div>

            <div class="photo-info">
              <div class="photo-address">{{ photo.address || '未知位置' }}</div>
              <div class="photo-meta">
                <span
                  v-if="photo.status === 'failed' || photo.comfortScore == null"
                  class="comfort-tag failed"
                >
                  分析失败
                </span>
                <span v-else class="comfort-tag" :class="getScoreLevel(photo.comfortScore)">
                  {{ photo.comfortScore }}分
                </span>
                <span class="photo-time">{{ formatTime(photo.createdAt) }}</span>
              </div>
            </div>
          </van-cell>
        </van-list>
      </template>
    </div>

    <div class="fab-container">
      <div class="camera-fab" @click="goToPhoto">
        <div class="fab-inner">
          <svg viewBox="0 0 24 24" width="28" height="28" fill="white">
            <circle cx="12" cy="12" r="3"/>
            <path d="M9 2L7.17 4H4c1.1 0-2 .9-2 2v12c0 1.1.9 2 2 2h16c1.1 0 2-.9 2-2V6c0-1.1-.9 2-2 2h-3.17L15 2H9zm3 15c-2.76 0-5-2.24-5-5s2.24-5 5-5 5 2.24 5 5-2.24 5-5 5z"/>
          </svg>
        </div>
      </div>
    </div>

    <van-popup v-model:show="showDetailPopup" position="bottom" height="70%">
      <div class="detail-popup" v-if="selectedPhoto">
        <div class="detail-header">
          <span>街拍详情</span>
          <van-icon name="cross" @click="closeDetail" />
        </div>
        
        <div class="detail-image">
          <img :src="resolveMediaUrl(selectedPhoto.imageUrl)" alt="街拍照片" />
        </div>

        <div class="detail-content">
          <div class="detail-address">
            <van-icon name="location" size="16" />
            {{ selectedPhoto.address || '未知位置' }}
          </div>

          <div v-if="selectedPhoto.status === 'failed' || selectedPhoto.comfortScore == null" class="detail-failed">
            <van-icon name="warning-o" size="20" color="#ff976a" />
            <span>{{ selectedPhoto.evaluation || '分析失败' }}</span>
          </div>

          <div v-else class="detail-score">
            <span class="score-big">{{ selectedPhoto.comfortScore }}</span>
            <span class="score-text">舒适度评分</span>
            <span class="score-level" :class="getScoreLevel(selectedPhoto.comfortScore!)">
              {{ getScoreLevelText(selectedPhoto.comfortScore!) }}
            </span>
          </div>

          <div v-if="selectedPhoto.status !== 'failed' && selectedPhoto.comfortScore != null" class="detail-metrics">
            <div class="metric-row">
              <span class="metric-name">绿视率</span>
              <span class="metric-value">{{ (selectedPhoto.greenRatio || 0) * 100 }}%</span>
            </div>
            <div class="metric-row">
              <span class="metric-name">开敞度</span>
              <span class="metric-value">{{ (selectedPhoto.openness || 0) * 100 }}%</span>
            </div>
            <div class="metric-row">
              <span class="metric-name">围合度</span>
              <span class="metric-value">{{ (selectedPhoto.enclosure || 0) * 100 }}%</span>
            </div>
          </div>

          <div class="detail-evaluation">
            <van-icon name="message-circle-o" size="16" />
            <span>{{ selectedPhoto.evaluation || '暂无评价' }}</span>
          </div>
        </div>
      </div>
    </van-popup>
  </div>
</template>

<script setup lang="ts">
import { computed, ref, onMounted, onBeforeUnmount } from 'vue'
import { useRouter } from 'vue-router'
import { showToast } from 'vant'
import type { AxiosError } from 'axios'
import { getMyPhotos, getMyAiImages, generateImage } from '@/api/index'
import type { StreetPhotoItem } from '@/api/types'
import LazyImage from '@/components/LazyImage.vue'
import { resolveMediaUrl } from '@/utils/mediaUrl'
import { canUseNativeShare, copyText, nativeShare } from '@/utils/share'
import { getAuthToken } from '@/utils/token'
import { getScoreLevel, getScoreLevelText } from '@/utils/scoreLevel'
import { formatRelativeTime } from '@/utils/relativeTime'

interface AiGalleryItem {
  id: number
  imageUrl: string
  title: string
  prompt: string
  mode: string
  isAiGenerated: true
  isNew: boolean
}

const router = useRouter()

const loading = ref(false)
const finished = ref(false)
const photos = ref<StreetPhotoItem[]>([])
const showDetailPopup = ref(false)
const selectedPhoto = ref<StreetPhotoItem | null>(null)

const aiPrompt = ref('')
const selectedPhotoId = ref<number | null>(null)
const isGenerating = ref(false)
const generateError = ref(false)
const generateErrorMsg = ref('')
const displayItems = ref<AiGalleryItem[]>([])

const promptSuggestions = [
  '增加行道树与绿化带',
  '雨后的林荫街道',
  '夜间暖黄路灯氛围',
  '更宽敞的步行道',
  '复古电车街景',
]

let newBadgeTimer: ReturnType<typeof setTimeout> | null = null

const generateButtonLabel = computed(() => {
  if (isGenerating.value) return '正在生成…'
  return selectedPhotoId.value ? '基于街拍生成改造' : 'AI 生成街景'
})

const clearGenerateTimers = () => {
  if (newBadgeTimer) {
    clearTimeout(newBadgeTimer)
    newBadgeTimer = null
  }
}

const extractErrorMessage = (e: unknown): string => {
  const ax = e as AxiosError<{ message?: string }>
  const status = ax.response?.status
  const msg = ax.response?.data?.message
  if (status === 401) return '请先登录后再使用 AI 生图'
  if (status === 429) return msg || '生图请求过于频繁，请稍后再试'
  if (status === 503) return msg || 'AI 生图暂未配置，请联系管理员'
  if (status === 502 || status === 400) return msg || '生成失败，请稍后重试'
  return msg || '生成失败，请稍后重试'
}

const handleBack = () => {
  router.back()
}

const goToPhoto = () => {
  router.push('/photo')
}

const mapAiResult = (item: {
  id?: number
  imageUrl: string
  originalPrompt?: string
  prompt: string
  mode?: string
}, isNew = false): AiGalleryItem => ({
  id: item.id ?? Date.now(),
  imageUrl: item.imageUrl,
  title: item.mode === 'img2img' ? '改造想象' : 'AI 生成作品',
  prompt: item.originalPrompt || item.prompt,
  mode: item.mode || 'txt2img',
  isAiGenerated: true,
  isNew,
})

const loadPhotos = async () => {
  loading.value = true
  try {
    const result = await getMyPhotos()
    photos.value = result
    finished.value = true
  } catch (e) {
    console.error('获取照片列表失败', e)
    finished.value = true
  } finally {
    loading.value = false
  }
}

const loadAiGallery = async () => {
  if (!getAuthToken()) return
  try {
    const list = await getMyAiImages(20)
    displayItems.value = (list || []).map((item) => mapAiResult(item, false))
  } catch (e) {
    console.error('获取 AI 生图历史失败', e)
  }
}

const selectSuggestion = (suggestion: string) => {
  aiPrompt.value = suggestion
}

const handleGenerateImage = async () => {
  if (!aiPrompt.value.trim() || isGenerating.value) return

  if (!getAuthToken()) {
    showToast('请先登录后再使用 AI 生图')
    router.push('/login')
    return
  }

  clearGenerateTimers()
  isGenerating.value = true
  generateError.value = false
  generateErrorMsg.value = ''

  const userPrompt = aiPrompt.value.trim()
  try {
    const result = await generateImage({
      prompt: userPrompt,
      photoId: selectedPhotoId.value ?? undefined,
    })

    if (result?.imageUrl) {
      displayItems.value.unshift(mapAiResult(result, true))
      showToast(selectedPhotoId.value ? '改造想象已生成' : '图片生成成功')
      aiPrompt.value = ''
      newBadgeTimer = setTimeout(() => {
        const item = displayItems.value[0]
        if (item) item.isNew = false
        newBadgeTimer = null
      }, 2500)
    } else {
      generateError.value = true
      generateErrorMsg.value = '未返回图片，请重试'
    }
  } catch (e) {
    console.error('生成图片失败', e)
    generateError.value = true
    generateErrorMsg.value = extractErrorMessage(e)
    showToast(generateErrorMsg.value)
  } finally {
    isGenerating.value = false
  }
}

const downloadImage = (item: AiGalleryItem) => {
  const link = document.createElement('a')
  link.href = resolveMediaUrl(item.imageUrl) || item.imageUrl
  link.download = `city-street-${item.id}.jpg`
  link.click()
  showToast('图片已保存')
}

const shareImage = async (item: AiGalleryItem) => {
  const url = resolveMediaUrl(item.imageUrl) || item.imageUrl || window.location.href
  const payload = {
    title: '城市街拍灵感',
    text: item.prompt ? `AI 街景灵感：${item.prompt}` : '看看这张城市街景灵感',
    url,
  }
  try {
    if (canUseNativeShare(payload)) {
      const shared = await nativeShare(payload)
      if (shared) return
    }
    await copyText(`${payload.text}\n${payload.url}`)
    showToast('链接已复制，可发给朋友')
  } catch {
    showToast('分享失败，请稍后重试')
  }
}

const showDetail = (photo: StreetPhotoItem) => {
  selectedPhoto.value = photo
  showDetailPopup.value = true
}

const closeDetail = () => {
  showDetailPopup.value = false
  selectedPhoto.value = null
}

const formatTime = formatRelativeTime

onMounted(() => {
  loadPhotos()
  loadAiGallery()
})

onBeforeUnmount(() => {
  clearGenerateTimers()
})
</script>

<style scoped>
.photo-history-page {
  width: 100%;
  min-height: 100vh;
  background: #F5F7FA;
  overflow-y: auto;
  -webkit-overflow-scrolling: touch;
}

.custom-nav {
  background: rgba(255, 255, 255, 0.95);
  backdrop-filter: blur(10px);
  border-bottom: 1px solid rgba(0, 0, 0, 0.05);
  position: sticky;
  top: 0;
  z-index: 100;
}

.history-content {
  padding: 16px;
  padding-bottom: 120px;
}

.loading {
  display: flex;
  justify-content: center;
  padding: 60px 0;
}

.empty-state-wrapper {
  text-align: left;
  padding-top: 8px;
}

.primary-empty {
  background: #fff;
  border-radius: 16px;
  padding: 28px 20px 22px;
  text-align: center;
  box-shadow: 0 4px 16px rgba(15, 40, 90, 0.06);
  margin-bottom: 16px;
}

.list-section-title {
  font-size: 15px;
  font-weight: 600;
  color: #323233;
  margin: 8px 4px 12px;
}

.primary-icon {
  width: 64px;
  height: 64px;
  margin: 0 auto 12px;
  border-radius: 50%;
  background: #ecf5ff;
  display: flex;
  align-items: center;
  justify-content: center;
}

.primary-title {
  margin: 0 0 6px;
  font-size: 18px;
  font-weight: 700;
  color: #323233;
}

.primary-desc {
  margin: 0 0 16px;
  font-size: 13px;
  color: #969799;
  line-height: 1.5;
}

.primary-shoot-btn {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 6px;
  min-width: 180px;
  height: 44px;
  padding: 0 20px;
  border: none;
  border-radius: 999px;
  background: linear-gradient(135deg, #4dabf7, #1989fa);
  color: #fff;
  font-size: 15px;
  font-weight: 600;
  box-shadow: 0 6px 16px rgba(25, 137, 250, 0.3);
}

.primary-shoot-btn:active {
  transform: scale(0.98);
}

.inspiration-section {
  margin-top: 14px;
  background: #fff;
  border-radius: 16px;
  padding: 16px;
  box-shadow: 0 4px 16px rgba(15, 40, 90, 0.05);
}

.section-header {
  margin-bottom: 14px;
}

.section-title {
  display: flex;
  flex-direction: column;
  gap: 4px;
  margin: 0;
}

.title-main {
  font-size: 15px;
  font-weight: 700;
  color: #323233;
}

.title-sub {
  font-size: 12px;
  color: #969799;
  font-weight: 400;
}

.ai-input-section {
  margin-bottom: 8px;
}

.ai-input {
  width: 100%;
  padding: 13px 14px;
  border: 1.5px solid #e6edf5;
  border-radius: 12px;
  font-size: 15px;
  background: #f7f9fc;
  transition: border-color 0.2s ease, box-shadow 0.2s ease, background 0.2s ease;
  box-sizing: border-box;
  margin-bottom: 10px;
}

.ai-input:focus {
  outline: none;
  background: #fff;
  border-color: #1989fa;
  box-shadow: 0 0 0 3px rgba(25, 137, 250, 0.12);
}

.source-photo-row {
  display: flex;
  align-items: center;
  gap: 8px;
  overflow-x: auto;
  padding-bottom: 4px;
  margin-bottom: 6px;
  -webkit-overflow-scrolling: touch;
}

.source-clear {
  flex-shrink: 0;
  height: 52px;
  padding: 0 12px;
  border: 1.5px dashed #c8d6e5;
  border-radius: 10px;
  background: #f7f9fc;
  color: #646566;
  font-size: 12px;
  font-weight: 600;
}

.source-clear.active {
  border-style: solid;
  border-color: #1989fa;
  color: #1989fa;
  background: #ecf5ff;
}

.source-thumb {
  flex-shrink: 0;
  width: 52px;
  height: 52px;
  padding: 0;
  border: 2px solid transparent;
  border-radius: 10px;
  overflow: hidden;
  background: #f2f3f5;
}

.source-thumb.active {
  border-color: #1989fa;
}

.source-thumb :deep(img),
.source-thumb img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  display: block;
}

.source-hint {
  margin: 0 0 10px;
  font-size: 12px;
  color: #1989fa;
}

.generate-btn {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  width: 100%;
  height: 46px;
  padding: 0 20px;
  background: linear-gradient(135deg, #4dabf7, #1989fa);
  color: #fff;
  border: none;
  border-radius: 12px;
  font-size: 15px;
  font-weight: 600;
  cursor: pointer;
  box-shadow: 0 6px 16px rgba(25, 137, 250, 0.28);
}

.generate-btn:disabled {
  opacity: 0.55;
  cursor: not-allowed;
  box-shadow: none;
}

.generate-btn.loading {
  background: linear-gradient(135deg, #3aa1ff, #1677e6);
}

.suggestions-container {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 12px;
}

.suggestion-tag {
  border: none;
  background: #ecf5ff;
  color: #1989fa;
  font-size: 12px;
  padding: 6px 10px;
  border-radius: 999px;
  cursor: pointer;
}

.suggestion-tag:active {
  opacity: 0.8;
}

.generating-panel {
  margin-top: 14px;
  padding: 24px 12px;
  border-radius: 12px;
  background: #f5faff;
  text-align: center;
  color: #646566;
  font-size: 13px;
}

.generating-panel p {
  margin: 10px 0 0;
}

.error-state {
  margin-top: 14px;
  padding: 20px 12px;
  border-radius: 12px;
  background: #fff8f0;
  text-align: center;
}

.error-text {
  margin: 8px 0 12px;
  font-size: 13px;
  color: #646566;
}

.retry-btn {
  border: none;
  border-radius: 999px;
  padding: 8px 16px;
  background: #1989fa;
  color: #fff;
  font-size: 13px;
  font-weight: 600;
}

.inspiration-display {
  margin-top: 8px;
}

.inspiration-grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 16px;
  margin-bottom: 16px;
}

.inspiration-card {
  background: white;
  border-radius: 20px;
  overflow: hidden;
  box-shadow: 0 4px 16px rgba(0, 0, 0, 0.08);
  transition: all 0.3s ease;
  animation: fadeInUp 0.6s ease-out;
}

.inspiration-card:hover {
  box-shadow: 0 8px 24px rgba(0, 0, 0, 0.12);
  transform: translateY(-2px);
}

@keyframes fadeInUp {
  from {
    opacity: 0;
    transform: translateY(20px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

.inspiration-card.new-card {
  animation: fadeInUp 0.6s ease-out, glow 2.5s ease-out;
}

@keyframes glow {
  0%, 40% { box-shadow: 0 0 24px rgba(25, 137, 250, 0.35); }
  100% { box-shadow: 0 4px 16px rgba(0, 0, 0, 0.08); }
}

.card-image-wrapper {
  position: relative;
  aspect-ratio: 1;
  overflow: hidden;
}

.card-image {
  width: 100%;
  height: 100%;
  object-fit: cover;
  transition: transform 0.5s ease;
}

.inspiration-card:hover .card-image {
  transform: scale(1.08);
}

.ai-badge {
  position: absolute;
  bottom: 10px;
  left: 10px;
  padding: 6px 10px;
  background: rgba(0, 0, 0, 0.55);
  backdrop-filter: blur(8px);
  border-radius: 10px;
  font-size: 11px;
  font-weight: 600;
  color: white;
  z-index: 1;
}

.card-content {
  padding: 14px 14px 12px;
}

.card-prompt-wrapper {
  margin-bottom: 10px;
}

.card-prompt {
  font-size: 13px;
  color: #323233;
  margin: 0;
  line-height: 1.4;
  overflow: hidden;
  text-overflow: ellipsis;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
}

.card-buttons {
  display: flex;
  gap: 10px;
}

.card-btn {
  flex: 1;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 6px;
  padding: 10px 12px;
  border: none;
  border-radius: 12px;
  font-size: 13px;
  font-weight: 600;
  cursor: pointer;
  transition: all 0.2s ease;
}

.card-btn.download {
  background: #ecf5ff;
  color: #1989fa;
}

.card-btn.download:hover {
  background: #dceeff;
  transform: translateY(-1px);
}

.card-btn.share {
  background: #f2f3f5;
  color: #646566;
}

.card-btn.share:hover {
  background: #ebedf0;
  transform: translateY(-1px);
}

.shooting-reminder {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-top: 8px;
  padding: 14px 16px;
  background: linear-gradient(135deg, #f0f9ff 0%, #ecf5ff 100%);
  border-radius: 14px;
}

.reminder-text {
  font-size: 13px;
  font-weight: 500;
  color: #323233;
  margin: 0;
  flex: 1;
}

.go-shoot-btn {
  padding: 9px 16px;
  background: linear-gradient(135deg, #4dabf7, #1989fa);
  color: white;
  border: none;
  border-radius: 999px;
  font-size: 13px;
  font-weight: 600;
  cursor: pointer;
  flex-shrink: 0;
}

.go-shoot-btn:hover {
  transform: translateY(-1px);
  box-shadow: 0 4px 12px rgba(25, 137, 250, 0.3);
}

.photo-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.photo-item {
  background: #fff;
  border-radius: 12px;
  padding: 12px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.04);
}

.photo-item :deep(.van-cell__value) {
  display: flex;
  gap: 12px;
  flex: 1;
  align-items: center;
}

.photo-thumb {
  width: 80px;
  height: 80px;
  border-radius: 8px;
  overflow: hidden;
  flex-shrink: 0;
}

.photo-thumb img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.photo-info {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.photo-address {
  font-size: 15px;
  font-weight: 500;
  color: #323233;
}

.photo-meta {
  display: flex;
  align-items: center;
  gap: 12px;
}

.comfort-tag {
  padding: 4px 12px;
  border-radius: 12px;
  font-size: 12px;
  font-weight: 500;
}

.comfort-tag.high {
  background: #F6FFED;
  color: #52C41A;
}

.comfort-tag.medium {
  background: #FFF7E6;
  color: #FA8C16;
}

.comfort-tag.low {
  background: #FFF7E6;
  color: #FA8C16;
}

.comfort-tag.critical {
  background: #FFF1F0;
  color: #F5222D;
}

.comfort-tag.failed {
  background: #f7f8fa;
  color: #969799;
}

.detail-failed {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 16px;
  margin-bottom: 12px;
  border-radius: 12px;
  background: #fff7e8;
  color: #646566;
  font-size: 14px;
  line-height: 1.5;
}

.photo-time {
  font-size: 12px;
  color: #969799;
}

.fab-container {
  position: fixed;
  right: 16px;
  bottom: calc(var(--app-tabbar-reserve, 60px) + 80px);
  z-index: 1000;
}

.camera-fab {
  width: 56px;
  height: 56px;
  background: linear-gradient(135deg, #1989fa, #3aa1ff);
  border-radius: 50%;
  box-shadow: 0 4px 16px rgba(25, 137, 250, 0.35);
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  transition: transform 0.2s;
}

.camera-fab:active {
  transform: scale(0.95);
}

.fab-inner {
  display: flex;
  align-items: center;
  justify-content: center;
}

.detail-popup {
  height: 100%;
  display: flex;
  flex-direction: column;
  background: #fff;
}

.detail-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 16px 20px;
  border-bottom: 1px solid #E8ECF2;
  font-size: 16px;
  font-weight: 600;
  color: #323233;
}

.detail-header .van-icon {
  cursor: pointer;
  color: #969799;
}

.detail-image {
  width: 100%;
  height: 200px;
  overflow: hidden;
}

.detail-image img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.detail-content {
  padding: 20px;
  flex: 1;
  overflow-y: auto;
}

.detail-address {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 15px;
  color: #323233;
  margin-bottom: 20px;
}

.detail-score {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 8px;
  margin-bottom: 24px;
}

.score-big {
  font-size: 48px;
  font-weight: 700;
  color: #1989fa;
}

.score-text {
  font-size: 14px;
  color: #969799;
}

.score-level {
  padding: 4px 16px;
  border-radius: 12px;
  font-size: 12px;
  font-weight: 500;
}

.score-level.high {
  background: #F6FFED;
  color: #52C41A;
}

.score-level.medium {
  background: #FFF7E6;
  color: #FA8C16;
}

.score-level.low {
  background: #FFF7E6;
  color: #FA8C16;
}

.score-level.critical {
  background: #FFF1F0;
  color: #F5222D;
}

.detail-metrics {
  display: flex;
  flex-direction: column;
  gap: 12px;
  margin-bottom: 20px;
  padding: 16px;
  background: #F5F7FA;
  border-radius: 12px;
}

.metric-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.metric-name {
  font-size: 14px;
  color: #646566;
}

.metric-value {
  font-size: 14px;
  font-weight: 600;
  color: #323233;
}

.detail-evaluation {
  display: flex;
  align-items: flex-start;
  gap: 8px;
  padding: 16px;
  background: #F8FAFC;
  border-radius: 12px;
  font-size: 14px;
  color: #646566;
}
</style>
