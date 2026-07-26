<template>
  <div class="photo-history-page">
    <van-nav-bar 
      title="我的街拍" 
      left-arrow 
      @click-left="handleBack"
      class="custom-nav"
    >
      <template #right>
        <button class="nav-map-btn" @click="goToMap">
          <svg viewBox="0 0 24 24" width="22" height="22" fill="currentColor">
            <path d="M12 2C8.13 2 5 5.13 5 9c0 5.25 7 13 7 13s7-7.75 7-13c0-3.87-3.13-7-7-7zm0 9.5c-1.38 0-2.5-1.12-2.5-2.5s1.12-2.5 2.5-2.5 2.5 1.12 2.5 2.5-1.12 2.5-2.5 2.5z"/>
          </svg>
        </button>
      </template>
    </van-nav-bar>
    
    <div class="history-content">
      <van-loading v-if="loading" class="loading" />
      
      <div v-else-if="photos.length === 0" class="empty-state-wrapper">
        <header class="page-header">
          <h1 class="main-title">记录城市瞬间</h1>
          <p class="sub-title">让 AI 为你的灵感赋形</p>
        </header>

        <div class="empty-state">
          <div class="camera-icon">
            <svg viewBox="0 0 64 64" width="64" height="64">
              <rect x="8" y="8" width="48" height="48" fill="none" stroke="#333333" stroke-width="2.5" rx="5"/>
              <rect x="16" y="16" width="32" height="32" fill="none" stroke="#666666" stroke-width="1.5" rx="2"/>
              <circle cx="32" cy="32" r="11" fill="none" stroke="#333333" stroke-width="2.5"/>
              <circle cx="32" cy="32" r="4" fill="#333333"/>
            </svg>
          </div>
          <p class="empty-title">暂无街拍记录</p>
        </div>

        <div class="inspiration-section">
          <div class="section-header">
            <h3 class="section-title">
              <span class="title-icon">✨</span>
              <div class="title-text">
                <span class="title-main">灵感创作空间</span>
                <span class="title-sub">试试输入一段街景描述</span>
              </div>
            </h3>
          </div>

          <div class="ai-input-section">
            <div class="input-wrapper">
              <input 
                v-model="aiPrompt" 
                type="text" 
                class="ai-input"
                placeholder="描述你想看到的城市街景..."
                @keyup.enter="handleGenerateImage"
              />
            </div>
            
            <button 
              class="generate-btn" 
              :class="{ loading: isGenerating }"
              @click="handleGenerateImage"
              :disabled="isGenerating || !aiPrompt.trim()"
            >
              <span v-if="!isGenerating" class="btn-icon">✨</span>
              <div v-else class="loading-spinner"></div>
              <span>{{ isGenerating ? '生成中...' : 'AI 生成' }}</span>
            </button>

            <div class="suggestions-container">
              <div class="suggestions-scroll">
                <span 
                  v-for="(suggestion, index) in promptSuggestions" 
                  :key="index"
                  class="suggestion-tag"
                  @click="selectSuggestion(suggestion)"
                >
                  {{ suggestion }}
                </span>
              </div>
            </div>
          </div>

          <div v-if="isGenerating" class="generating-overlay">
            <div class="generating-content">
              <div class="skeleton-grid">
                <div class="skeleton-card">
                  <div class="skeleton-image"></div>
                  <div class="skeleton-text-1"></div>
                  <div class="skeleton-text-2"></div>
                </div>
                <div class="skeleton-card">
                  <div class="skeleton-image"></div>
                  <div class="skeleton-text-1"></div>
                  <div class="skeleton-text-2"></div>
                </div>
              </div>
            </div>
          </div>

          <div v-else-if="generateError" class="error-state">
            <div class="error-icon">⚠️</div>
            <p class="error-text">生成失败，点击重试</p>
            <button class="retry-btn" @click="handleGenerateImage">
              重新生成
            </button>
          </div>

          <div v-else class="inspiration-display">
            <div v-if="displayItems.length === 0" class="placeholder-state">
              <div class="placeholder-box">
                <svg class="placeholder-icon" viewBox="0 0 64 64" width="64" height="64">
                  <rect x="10" y="10" width="44" height="44" fill="none" stroke="#C8C9CC" stroke-width="2" rx="8"/>
                  <path d="M18 30 L28 20 L36 28 L46 18 L54 26" fill="none" stroke="#C8C9CC" stroke-width="2" stroke-linecap="round"/>
                  <circle cx="22" cy="24" r="3" fill="#C8C9CC"/>
                  <path d="M18 44 H46" fill="none" stroke="#C8C9CC" stroke-width="2" stroke-linecap="round"/>
                </svg>
              </div>
              <p class="placeholder-text">输入城市灵感，AI帮你生成街拍</p>
            </div>

            <div v-else class="inspiration-grid">
              <div 
                v-for="(item, index) in displayItems" 
                :key="item.id" 
                class="inspiration-card"
                :class="{ 'new-card': item.isNew }"
                :style="{ animationDelay: `${index * 0.15}s` }"
              >
                <div class="card-image-wrapper">
                  <LazyImage :src="resolveMediaUrl(item.imageUrl)" :alt="item.title" class="card-image" />
                  <div class="ai-badge">
                    AI 生成
                  </div>
                </div>
                <div class="card-content">
                  <div class="card-prompt-wrapper">
                    <span class="card-prompt">{{ item.prompt }}</span>
                  </div>
                  <div class="card-buttons">
                    <button class="card-btn download" @click="downloadImage(item)">
                      <svg viewBox="0 0 24 24" width="16" height="16" fill="currentColor">
                        <path d="M19 9H15V3H9V9H5L12 16L19 9Z"/>
                        <path d="M5 18H19V20H5V18Z"/>
                      </svg>
                      <span>下载</span>
                    </button>
                    <button class="card-btn share" @click="shareImage(item)">
                      <svg viewBox="0 0 24 24" width="16" height="16" fill="currentColor">
                        <path d="M18 16.08C17.24 16.08 16.56 16.38 16.04 16.85L8.91 12.7C8.96 12.47 9 12.24 9 12C9 11.76 8.96 11.53 8.91 11.3L15.96 7.19C16.5 7.69 17.21 8 18 8C19.66 8 21 6.66 21 5C21 3.34 19.66 2 18 2C16.34 2 15 3.34 15 5C15 5.24 15.04 5.47 15.09 5.7L8.04 9.81C7.5 9.31 6.79 9 6 9C4.34 9 3 10.34 3 12C3 13.66 4.34 15 6 15C6.79 15 7.5 14.69 8.04 14.19L15.16 18.35C15.11 18.56 15.08 18.78 15.08 19C15.08 20.61 16.39 21.91 18 21.91C19.61 21.91 20.92 20.61 20.92 19C20.92 17.39 19.61 16.08 18 16.08Z"/>
                      </svg>
                      <span>分享</span>
                    </button>
                  </div>
                </div>
              </div>
            </div>

            <div v-if="displayItems.length > 0" class="shooting-reminder">
              <p class="reminder-text">想分享真实街景？</p>
              <button class="go-shoot-btn" @click="triggerFAB">
                去拍摄
              </button>
            </div>
          </div>
        </div>
      </div>

      <van-list
        v-else
        :finished="finished"
        v-model:loading="loading"
        :immediate-check="false"
        class="photo-list"
      >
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
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { showToast } from 'vant'
import { getMyPhotos, generateImage } from '@/api/index'
import type { StreetPhotoItem } from '@/api/types'
import LazyImage from '@/components/LazyImage.vue'
import { resolveMediaUrl } from '@/utils/mediaUrl'

const router = useRouter()

const loading = ref(false)
const finished = ref(false)
const photos = ref<StreetPhotoItem[]>([])
const showDetailPopup = ref(false)
const selectedPhoto = ref<StreetPhotoItem | null>(null)

const aiPrompt = ref('')
const isGenerating = ref(false)
const generatingProgress = ref(0)
const generateError = ref(false)
const displayItems = ref<any[]>([])

const promptSuggestions = [
  '日落时的城市街道',
  '雨后的小巷',
  '绿树成荫',
  '现代建筑掠影',
  '复古电车街景'
]

const handleBack = () => {
  router.back()
}

const goToMap = () => {
  showToast('该功能即将上线')
}

const goToPhoto = () => {
  router.push('/photo')
}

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

const selectSuggestion = (suggestion: string) => {
  aiPrompt.value = suggestion
  handleGenerateImage()
}

const handleGenerateImage = async () => {
  if (!aiPrompt.value.trim() || isGenerating.value) return

  isGenerating.value = true
  generateError.value = false
  generatingProgress.value = 0

  try {
    const progressInterval = setInterval(() => {
      generatingProgress.value = Math.min(generatingProgress.value + Math.random() * 15, 90)
    }, 400)

    const result = await generateImage({ 
      prompt: `城市街景照片，${aiPrompt.value}，真实城市街道，建筑，真实感强烈，高质量街拍照片，不要人物肖像，不要动物，不要船只，只包含城市街道和建筑` 
    })
    
    clearInterval(progressInterval)
    generatingProgress.value = 100

    if (result && result.imageUrl) {
      displayItems.value.unshift({
        id: Date.now(),
        imageUrl: result.imageUrl,
        title: 'AI生成作品',
        prompt: aiPrompt.value,
        isAiGenerated: true,
        isNew: true,
        favorited: false
      })
      
      showToast('图片生成成功！')
      aiPrompt.value = ''
      
      setTimeout(() => {
        const item = displayItems.value[0]
        if (item) item.isNew = false
      }, 2500)
    } else {
      generateError.value = true
    }
  } catch (e) {
    console.error('生成图片失败', e)
    generateError.value = true
  } finally {
    setTimeout(() => {
      isGenerating.value = false
      generatingProgress.value = 0
    }, 600)
  }
}

const downloadImage = (item: any) => {
  const link = document.createElement('a')
  link.href = item.imageUrl
  link.download = `city-street-${item.id}.jpg`
  link.click()
  showToast('图片已保存')
}

const shareImage = (item: any) => {
  if (navigator.share) {
    navigator.share({
      title: '城市街拍',
      text: item.prompt,
      url: item.imageUrl
    }).catch(() => {
      showToast('分享已取消')
    })
  } else {
    showToast('已复制到剪贴板')
  }
}

const triggerFAB = () => {
  goToPhoto()
}

const showDetail = (photo: StreetPhotoItem) => {
  selectedPhoto.value = photo
  showDetailPopup.value = true
}

const closeDetail = () => {
  showDetailPopup.value = false
  selectedPhoto.value = null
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

const formatTime = (dateStr?: string) => {
  if (!dateStr) return ''
  const date = new Date(dateStr)
  const now = new Date()
  const diff = now.getTime() - date.getTime()
  const days = Math.floor(diff / (1000 * 60 * 60 * 24))
  
  if (days === 0) {
    const hours = Math.floor(diff / (1000 * 60 * 60))
    if (hours === 0) {
      const minutes = Math.floor(diff / (1000 * 60))
      if (minutes === 0) {
        return '刚刚'
      }
      return `${minutes}分钟前`
    }
    return `${hours}小时前`
  } else if (days === 1) {
    return '昨天'
  } else if (days < 7) {
    return `${days}天前`
  } else {
    return date.toLocaleDateString('zh-CN')
  }
}

onMounted(() => {
  loadPhotos()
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

.nav-map-btn {
  background: none;
  border: none;
  color: #1989fa;
  cursor: pointer;
  padding: 8px;
}

.history-content {
  padding: 16px;
  padding-bottom: 150px;
}

.loading {
  display: flex;
  justify-content: center;
  padding: 60px 0;
}

.empty-state-wrapper {
  text-align: center;
  padding-top: 40px;
}

.page-header {
  margin-bottom: 24px;
}

.main-title {
  font-size: 24px;
  font-weight: 700;
  color: #323233;
  margin: 0;
}

.sub-title {
  font-size: 14px;
  color: #969799;
  margin: 8px 0 0;
}

.empty-state {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 16px;
  padding: 32px 0;
}

.camera-icon {
  opacity: 0.3;
}

.empty-title {
  font-size: 16px;
  color: #969799;
  margin: 0;
}

.inspiration-section {
  margin-top: 32px;
}

.section-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20px;
}

.section-title {
  display: flex;
  align-items: center;
  gap: 8px;
  margin: 0;
}

.title-icon {
  font-size: 20px;
}

.title-text {
  display: flex;
  flex-direction: column;
  text-align: left;
}

.title-main {
  font-size: 17px;
  font-weight: 700;
  color: #323233;
  line-height: 1.2;
}

.title-sub {
  font-size: 12px;
  color: #969799;
  margin-top: 2px;
}

.ai-input-section {
  margin-bottom: 24px;
}

.input-wrapper {
  width: 100%;
  margin-bottom: 12px;
}

.ai-input {
  width: 100%;
  padding: 14px 18px;
  border: 2px solid #E8ECF2;
  border-radius: 16px;
  font-size: 15px;
  background: white;
  transition: all 0.2s ease;
  box-sizing: border-box;
}

.ai-input:focus {
  outline: none;
  border-color: #4F46E5;
  box-shadow: 0 0 0 4px rgba(79, 70, 229, 0.1);
}

.generate-btn {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  width: 100%;
  padding: 14px 24px;
  background: linear-gradient(135deg, #4F46E5, #60A5FA);
  color: white;
  border: none;
  border-radius: 16px;
  font-size: 16px;
  font-weight: 600;
  cursor: pointer;
  transition: all 0.2s;
  box-shadow: 0 4px 16px rgba(79, 70, 229, 0.35);
}

.btn-icon {
  font-size: 18px;
}

.generate-btn:hover:not(:disabled) {
  transform: translateY(-1px);
  box-shadow: 0 6px 20px rgba(79, 70, 229, 0.45);
}

.generate-btn:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}

.generate-btn.loading {
  background: linear-gradient(135deg, #3730a3, #3b82f6);
}

.loading-spinner {
  width: 18px;
  height: 18px;
  border: 2px solid rgba(255, 255, 255, 0.3);
  border-top-color: white;
  border-radius: 50%;
  animation: spin 0.8s linear infinite;
}

@keyframes spin {
  to { transform: rotate(360deg); }
}

.suggestions-container {
  margin: 16px -16px 0;
  padding: 0 16px;
}

.suggestions-scroll {
  display: flex;
  gap: 10px;
  overflow-x: auto;
  padding: 4px 0;
  scrollbar-width: none;
  -ms-overflow-style: none;
}

.suggestions-scroll::-webkit-scrollbar {
  display: none;
}

.suggestion-tag {
  flex-shrink: 0;
  padding: 8px 16px;
  background: linear-gradient(135deg, #F5F7FA 0%, #E8ECF2 100%);
  border-radius: 20px;
  font-size: 13px;
  font-weight: 500;
  color: #646566;
  cursor: pointer;
  transition: all 0.2s ease;
  border: 1px solid rgba(0, 0, 0, 0.04);
}

.suggestion-tag:hover {
  background: linear-gradient(135deg, #4F46E5 0%, #60A5FA 100%);
  color: white;
  transform: translateY(-1px);
  box-shadow: 0 4px 12px rgba(79, 70, 229, 0.25);
}

.generating-overlay {
  margin-bottom: 24px;
}

.generating-content {
  display: flex;
  flex-direction: column;
  align-items: center;
}

.skeleton-grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 16px;
  width: 100%;
}

.skeleton-card {
  background: white;
  border-radius: 20px;
  overflow: hidden;
  padding: 0;
}

.skeleton-image {
  width: 100%;
  aspect-ratio: 1;
  background: linear-gradient(90deg, #f0f0f0 25%, #e0e0e0 50%, #f0f0f0 75%);
  background-size: 200% 100%;
  animation: shimmer 1.5s infinite;
}

.skeleton-text-1,
.skeleton-text-2 {
  height: 12px;
  margin: 12px;
  background: linear-gradient(90deg, #f0f0f0 25%, #e0e0e0 50%, #f0f0f0 75%);
  background-size: 200% 100%;
  animation: shimmer 1.5s infinite;
  border-radius: 4px;
}

.skeleton-text-1 {
  width: 60%;
}

.skeleton-text-2 {
  width: 40%;
}

@keyframes shimmer {
  0% { background-position: -200% 0; }
  100% { background-position: 200% 0; }
}

.error-state {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 12px;
  padding: 40px 20px;
  background: #FFF1F0;
  border-radius: 16px;
  margin-bottom: 24px;
}

.error-icon {
  font-size: 32px;
}

.error-text {
  font-size: 14px;
  color: #646566;
  margin: 0;
}

.retry-btn {
  padding: 10px 24px;
  background: linear-gradient(135deg, #4F46E5, #60A5FA);
  color: white;
  border: none;
  border-radius: 12px;
  font-size: 14px;
  font-weight: 600;
  cursor: pointer;
  transition: all 0.2s;
}

.inspiration-display {
  margin-top: 8px;
}

.placeholder-state {
  display: flex;
  flex-direction: column;
  align-items: center;
  padding: 40px 20px;
}

.placeholder-box {
  width: 120px;
  height: 120px;
  background: linear-gradient(135deg, #F5F7FA 0%, #E8ECF2 100%);
  border-radius: 16px;
  display: flex;
  align-items: center;
  justify-content: center;
  margin-bottom: 16px;
  border: 2px dashed #DCDEE0;
}

.placeholder-icon {
  opacity: 0.6;
}

.placeholder-text {
  font-size: 14px;
  color: #969799;
  margin: 0;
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
  0%, 40% { box-shadow: 0 0 24px rgba(79, 70, 229, 0.45); }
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
  background: #F5F7FA;
  color: #4F46E5;
}

.card-btn.download:hover {
  background: #E8ECF2;
  transform: translateY(-1px);
}

.card-btn.share {
  background: #F0F0F0;
  color: #646566;
}

.card-btn.share:hover {
  background: #E5E5E5;
  transform: translateY(-1px);
}

.shooting-reminder {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-top: 8px;
  padding: 14px 16px;
  background: linear-gradient(135deg, #F0FFF4 0%, #E6F7FF 100%);
  border-radius: 16px;
}

.reminder-text {
  font-size: 14px;
  font-weight: 500;
  color: #323233;
  margin: 0;
  flex: 1;
}

.go-shoot-btn {
  padding: 10px 20px;
  background: linear-gradient(135deg, #4F46E5, #60A5FA);
  color: white;
  border: none;
  border-radius: 12px;
  font-size: 14px;
  font-weight: 600;
  cursor: pointer;
  transition: all 0.2s;
  flex-shrink: 0;
}

.go-shoot-btn:hover {
  transform: translateY(-1px);
  box-shadow: 0 4px 12px rgba(79, 70, 229, 0.3);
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
