<template>
  <div class="feedback-detail-page">
    <van-nav-bar
      title="反馈详情"
      left-arrow
      fixed
      placeholder
      @click-left="onClickLeft"
    />

    <van-skeleton v-if="loading" title :row="5" class="detail-skeleton" />

    <div v-else-if="feedback" class="content-wrapper">
      <div class="status-banner" :class="statusBannerClass">
        <van-icon :name="statusIcon" />
        <div class="status-text">
          <span class="status-label">{{ feedback.status }}</span>
          <span class="status-tip">{{ statusTip }}</span>
        </div>
      </div>

      <div class="detail-card">
        <div class="card-row">
          <van-tag :type="tagType" size="medium">{{ feedback.type }}</van-tag>
          <span class="time">{{ formatTime(feedback.time) }}</span>
        </div>

        <div v-if="feedback.address" class="address-row">
          <van-icon name="location-o" />
          <span>{{ feedback.address }}</span>
        </div>

        <h3 class="section-title">反馈内容</h3>
        <p class="content-text">{{ feedback.content }}</p>

        <div v-if="imageList.length" class="images">
          <van-image
            v-for="(img, idx) in imageList"
            :key="img"
            width="88"
            height="88"
            fit="cover"
            radius="10"
            :src="resolveMediaUrl(img)"
            @click="previewImage(idx)"
          />
        </div>
      </div>

      <div class="detail-card result-card" v-if="isProcessed">
        <div class="result-header">
          <van-icon name="checked" />
          <h3 class="section-title">处理结果</h3>
        </div>
        <p v-if="feedback.resultDesc" class="result-text">{{ feedback.resultDesc }}</p>
        <p v-else class="result-text muted">暂无处理说明</p>
      </div>

      <van-button block round type="primary" class="back-btn" @click="onClickLeft">
        返回我的反馈
      </van-button>
    </div>

    <van-empty v-else description="反馈不存在或已删除" />
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { showImagePreview, showToast } from 'vant'
import { getFeedbackDetail } from '@/api'
import { resolveMediaUrl } from '@/utils/mediaUrl'
import { feedbackTagType, formatDateTimeShort } from '@/utils/feedbackDisplay'

interface FeedbackDetail {
  id: number
  type: string
  status: string
  statusLabel?: string
  content: string
  time?: string
  address?: string
  imageUrl?: string
  images?: string[]
  resultDesc?: string
}

const route = useRoute()
const router = useRouter()
const feedbackId = route.params.id as string

const loading = ref(true)
const feedback = ref<FeedbackDetail | null>(null)

const imageList = computed(() => {
  if (!feedback.value) return []
  if (feedback.value.images?.length) return feedback.value.images
  if (feedback.value.imageUrl) return [feedback.value.imageUrl]
  return []
})

const isProcessed = computed(() => {
  if (!feedback.value) return false
  const s = feedback.value.status
  return s === '已处理' || s === '已关闭' || s === 'reviewed' || s === 'closed'
})

const tagType = computed(() => feedbackTagType(feedback.value?.type || ''))

const statusBannerClass = computed(() => {
  const s = feedback.value?.status
  if (s === '已处理' || s === 'reviewed') return 'banner-success'
  if (s === '已关闭' || s === 'closed') return 'banner-closed'
  return 'banner-pending'
})

const statusIcon = computed(() => {
  const s = feedback.value?.status
  if (s === '已处理' || s === 'reviewed') return 'checked'
  if (s === '已关闭' || s === 'closed') return 'info-o'
  return 'clock-o'
})

const statusTip = computed(() => {
  const s = feedback.value?.status
  if (s === '已处理' || s === 'reviewed') return '您的反馈已处理完成'
  if (s === '已关闭' || s === 'closed') return '该反馈已归档关闭'
  return '工作人员正在跟进中'
})

const formatTime = formatDateTimeShort

const previewImage = (startPosition: number) => {
  showImagePreview({
    images: imageList.value.map((u) => resolveMediaUrl(u)),
    startPosition,
  })
}

onMounted(() => {
  fetchDetail()
})

const fetchDetail = async () => {
  loading.value = true
  try {
    const res = await getFeedbackDetail(feedbackId)
    feedback.value = {
      ...res,
      status: res.statusLabel || res.status,
    }
  } catch {
    feedback.value = null
    showToast('反馈详情加载失败')
  } finally {
    loading.value = false
  }
}

const onClickLeft = () => {
  router.back()
}
</script>

<style scoped>
.feedback-detail-page {
  min-height: 100vh;
  background: #f0f2f5;
  padding-bottom: 24px;
}

.detail-skeleton {
  padding: 16px;
}

.content-wrapper {
  padding: 12px;
}

.status-banner {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 16px;
  border-radius: 14px;
  margin-bottom: 12px;
  color: #fff;
}

.banner-pending {
  background: linear-gradient(135deg, #1989fa, #3aa1ff);
}

.banner-success {
  background: linear-gradient(135deg, #07c160, #39c96a);
}

.banner-closed {
  background: linear-gradient(135deg, #969799, #b1b3b8);
}

.status-banner .van-icon {
  font-size: 28px;
}

.status-text {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.status-label {
  font-size: 16px;
  font-weight: 600;
}

.status-tip {
  font-size: 12px;
  opacity: 0.9;
}

.detail-card {
  background: #fff;
  border-radius: 14px;
  padding: 16px;
  margin-bottom: 12px;
  box-shadow: 0 2px 14px rgba(0, 0, 0, 0.05);
}

.card-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 12px;
}

.time {
  font-size: 12px;
  color: #969799;
}

.address-row {
  display: flex;
  align-items: flex-start;
  gap: 6px;
  font-size: 13px;
  color: #646566;
  margin-bottom: 14px;
  padding: 10px 12px;
  background: #f7f8fa;
  border-radius: 8px;
  line-height: 1.45;
}

.section-title {
  font-size: 14px;
  font-weight: 600;
  color: #323233;
  margin-bottom: 8px;
}

.content-text {
  font-size: 15px;
  color: #646566;
  line-height: 1.65;
  white-space: pre-wrap;
}

.images {
  margin-top: 14px;
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.result-card {
  background: linear-gradient(180deg, #f0f9eb 0%, #fff 100%);
  border: 1px solid #e1f3d8;
}

.result-header {
  display: flex;
  align-items: center;
  gap: 6px;
  margin-bottom: 8px;
  color: #07c160;
}

.result-header .section-title {
  margin: 0;
  color: #07c160;
}

.result-text {
  font-size: 14px;
  color: #646566;
  line-height: 1.6;
}

.result-text.muted {
  color: #969799;
}

.back-btn {
  margin-top: 8px;
  height: 44px;
  font-weight: 600;
  background: linear-gradient(90deg, #1989fa, #3aa1ff);
  border: none;
}
</style>
