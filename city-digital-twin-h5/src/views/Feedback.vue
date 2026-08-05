<template>
  <div class="feedback-page">
    <van-tabs
      v-model:active="activeTab"
      sticky
      shrink
      color="#1989fa"
      title-active-color="#1989fa"
      line-width="24"
      @change="onTabChange"
    >
      <van-tab title="填写建议" name="form">
        <div class="tab-body form-tab">
          <div class="hero-banner">
            <div class="hero-text">
              <h2 class="hero-title">城市共建</h2>
              <p class="hero-desc">说说身边的问题或亮点，我们会跟进处理</p>
            </div>
            <div class="hero-icon" aria-hidden="true">
              <van-icon name="edit" />
            </div>
          </div>

          <div class="progress-strip" role="list">
            <button
              v-for="step in formSteps"
              :key="step.key"
              type="button"
              class="progress-item"
              :class="{ done: step.done, current: step.current }"
              role="listitem"
              @click="scrollToStep(step.key)"
            >
              <span class="progress-dot">
                <van-icon v-if="step.done" name="success" size="12" />
                <span v-else class="dot-inner" />
              </span>
              <span class="progress-label">{{ step.label }}</span>
            </button>
          </div>

          <van-form class="feedback-form">
            <div
              id="fb-step-type"
              class="form-card category-card"
              :class="{ focus: formSteps[0].current }"
            >
              <div class="card-title">
                <span>反馈分类</span>
                <span class="required">必选</span>
              </div>
              <div class="category-tags">
                <button
                  v-for="item in categoryOptions"
                  :key="item.value"
                  type="button"
                  class="category-tag"
                  :class="{ active: form.type === item.value }"
                  @click="selectCategory(item.value)"
                >
                  <van-icon :name="item.icon" class="tag-icon" />
                  <span class="tag-text">{{ item.text }}</span>
                  <span class="tag-desc">{{ item.desc }}</span>
                </button>
              </div>
            </div>

            <div
              id="fb-step-loc"
              class="form-card location-card"
              :class="{ selected: !!form.location, focus: formSteps[1].current }"
            >
              <button type="button" class="location-main" @click="openMapPicker">
                <div class="location-icon-wrap">
                  <van-icon name="location" />
                </div>
                <div class="location-info">
                  <span class="location-label">
                    反馈位置
                    <em class="required-inline">必选</em>
                  </span>
                  <span class="location-value" :class="{ placeholder: !form.location }">
                    {{ form.location || '点击在地图上标记位置' }}
                  </span>
                </div>
                <van-icon name="arrow" class="location-arrow" />
              </button>
              <button
                v-if="hasGeo"
                type="button"
                class="locate-btn"
                @click="useMyLocation"
              >
                <van-icon name="aim" />
                <span>一键使用当前位置</span>
              </button>
            </div>

            <div
              id="fb-step-content"
              class="form-card content-card"
              :class="{ focus: formSteps[2].current }"
            >
              <div class="card-title">
                <span>建议内容</span>
                <span class="char-count" :class="{ warn: contentLen > 180 }">
                  {{ contentLen }}/200
                </span>
              </div>
              <div v-if="form.type && contentHints.length" class="hint-chips">
                <button
                  v-for="hint in contentHints"
                  :key="hint"
                  type="button"
                  class="hint-chip"
                  @click="appendHint(hint)"
                >{{ hint }}</button>
              </div>
              <van-field
                v-model="form.content"
                rows="4"
                autosize
                type="textarea"
                maxlength="200"
                placeholder="请具体描述情况，便于我们跟进处理…"
                :border="false"
                class="content-field"
              />
              <div class="content-bar">
                <div class="content-bar-fill" :style="{ width: contentBarWidth }" />
              </div>
            </div>

            <div class="form-card photo-card">
              <div class="card-title">
                <span>现场照片</span>
                <span class="optional">选填 · 有图更好跟进</span>
              </div>
              <van-uploader
                v-model="fileList"
                :max-count="1"
                accept="image/*"
                :max-size="10 * 1024 * 1024"
                preview-size="72"
                @oversize="onOversize"
                :before-read="beforeRead"
                :after-read="onAfterRead"
                @delete="onDeleteImage"
                upload-icon="photograph"
              >
                <template #default>
                  <div class="upload-slot" v-if="fileList.length === 0">
                    <van-icon name="photograph" size="28" color="#969799" />
                    <span>拍照 / 相册</span>
                  </div>
                </template>
              </van-uploader>
            </div>

            <div class="form-bottom-spacer" />
          </van-form>
        </div>

        <div class="submit-bar">
          <p v-if="!canSubmit && submitHint" class="submit-hint">{{ submitHint }}</p>
          <van-button
            round
            block
            type="primary"
            class="submit-btn"
            :class="{ ready: canSubmit }"
            :loading="submitting"
            :disabled="!canSubmit"
            loading-text="正在提交…"
            @click="onSubmitClick"
          >
            {{ canSubmit ? '提交建议' : nextActionLabel }}
          </van-button>
        </div>
      </van-tab>

      <van-tab name="list">
        <template #title>
          <span>我的反馈</span>
          <van-badge v-if="feedbackCount > 0" :content="feedbackCount" class="tab-badge" />
        </template>
        <van-pull-refresh v-model="refreshing" @refresh="onRefresh" class="tab-body list-tab">
          <van-skeleton v-if="listLoading && myFeedbacks.length === 0" title :row="4" class="list-skeleton" />
          <van-empty
            v-else-if="!listLoading && myFeedbacks.length === 0"
            image="default"
            description="还没有反馈记录"
          >
            <van-button round type="primary" size="small" @click="activeTab = 'form'">
              填写第一条建议
            </van-button>
          </van-empty>
          <div v-else class="list-wrapper">
            <p class="list-summary">共 {{ myFeedbacks.length }} 条记录</p>
            <div
              class="feedback-card"
              v-for="item in myFeedbacks"
              :key="item.id"
              @click="openFeedback(item)"
            >
              <van-image
                v-if="item.imageUrl"
                width="56"
                height="56"
                fit="cover"
                radius="8"
                :src="resolveMediaUrl(item.imageUrl)"
                class="card-thumb"
              />
              <div class="card-body" :class="{ 'has-thumb': item.imageUrl }">
                <div class="card-header">
                  <van-tag :type="tagType(item.type)" size="medium">{{ item.type }}</van-tag>
                  <span class="status-pill" :class="statusClass(item.status)">
                    <i class="status-dot" />
                    {{ item.statusLabel }}
                  </span>
                </div>
            <div class="content">{{ item.content }}</div>
            <div v-if="item.address" class="card-address">
              <van-icon name="location-o" size="12" />
              {{ item.address }}
            </div>
            <div class="card-footer">
                  <van-icon name="clock-o" size="12" />
                  <span class="time">{{ formatTime(item.time) }}</span>
                  <span class="view-detail">查看详情</span>
                  <van-icon name="arrow" class="arrow" />
                </div>
              </div>
            </div>
          </div>
        </van-pull-refresh>
      </van-tab>
    </van-tabs>

    <van-popup
      v-model:show="showMapPopup"
      position="bottom"
      round
      :style="{ height: '82%' }"
      @open="onMapPopupOpen"
    >
      <div class="map-select-wrapper">
        <div class="map-select-header">
          <van-icon name="cross" class="map-close" @click="showMapPopup = false" />
          <span class="map-title">标记反馈位置</span>
          <van-button
            size="small"
            type="primary"
            round
            :disabled="selectMarkers.length === 0"
            @click="confirmLocation"
          >
            确定
          </van-button>
        </div>
        <p class="map-tip">
          <van-icon name="info-o" />
          拖动地图后点击目标位置落点
        </p>
        <div class="map-box">
          <MapContainer
            :center="mapCenter"
            :zoom="15"
            :markers="selectMarkers"
            @map-click="onMapClick"
          />
          <van-button
            v-if="hasGeo"
            class="map-locate-fab"
            round
            icon="aim"
            type="primary"
            size="small"
            @click="centerToMyLocation"
          />
        </div>
        <div v-if="pendingLocation" class="map-preview">
          <van-loading v-if="resolvingAddress" size="16px" vertical>正在解析地址…</van-loading>
          <template v-else>
            <van-icon name="location-o" />
            <span>{{ form.location || `已选（${pendingLocation.lat.toFixed(4)}, ${pendingLocation.lng.toFixed(4)}）` }}</span>
          </template>
        </div>
      </div>
    </van-popup>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { submitFeedback, getMyFeedbacks, uploadFeedbackImage, reverseGeocode } from '@/api'
import { showToast, showSuccessToast } from 'vant'
import type { UploaderFileListItem } from 'vant'
import MapContainer from '@/components/MapContainer.vue'
import { wgs84ToGcj02, gcj02ToWgs84 } from '@/utils/coordTransform'
import { resolveMediaUrl } from '@/utils/mediaUrl'
import { compressImage } from '@/utils/imageCompression'
import { useLocationStore } from '@/stores/location'
import { DEFAULT_MAP_CENTER } from '@/constants/mapCenter'
import {
  feedbackTagType,
  feedbackStatusClass,
  formatDateTimeShort,
} from '@/utils/feedbackDisplay'

interface FeedbackItem {
  id: number
  type: string
  status: string
  statusLabel: string
  content: string
  time: string
  imageUrl?: string
  address?: string
}

const route = useRoute()
const router = useRouter()
const locationStore = useLocationStore()
const activeTab = ref('form')
const listLoading = ref(false)
const refreshing = ref(false)
const submitting = ref(false)
const hasGeo = ref(false)
const fileList = ref<UploaderFileListItem[]>([])

const form = ref({
  type: '建议',
  location: '',
  address: '',
  lng: 0,
  lat: 0,
  content: '',
  image: '',
})

const resolvingAddress = ref(false)

const categoryOptions = [
  { text: '建议', value: '建议', icon: 'bulb-o', desc: '改进想法' },
  { text: '点赞', value: '点赞', icon: 'good-job-o', desc: '值得表扬' },
  { text: '投诉', value: '投诉', icon: 'warning-o', desc: '问题反映' },
]

const hintMap: Record<string, string[]> = {
  建议: ['希望增设公共设施', '建议优化步行环境', '希望加强夜间照明'],
  点赞: ['周边环境优美', '设施维护到位', '便民服务很贴心'],
  投诉: ['噪音扰民需处理', '道路破损待修复', '环境卫生待改善'],
}

const contentHints = computed(() => hintMap[form.value.type] || [])

const contentLen = computed(() => form.value.content.trim().length)

const contentBarWidth = computed(() => `${Math.min(100, (contentLen.value / 200) * 100)}%`)

const canSubmit = computed(
  () =>
    !!form.value.type &&
    !!form.value.location &&
    contentLen.value > 0 &&
    form.value.lng &&
    form.value.lat
)

const formSteps = computed(() => {
  const hasType = !!form.value.type
  const hasLoc = !!form.value.location
  const hasContent = contentLen.value > 0
  return [
    { key: 'type', label: '分类', done: hasType, current: !hasType },
    { key: 'loc', label: '位置', done: hasLoc, current: hasType && !hasLoc },
    { key: 'content', label: '内容', done: hasContent, current: hasType && hasLoc && !hasContent },
  ]
})

const submitHint = computed(() => {
  if (!form.value.type) return '下一步：选择反馈分类'
  if (!form.value.location) return '下一步：标记反馈发生的位置'
  if (!contentLen.value) return '下一步：简单写几句具体情况'
  return ''
})

const nextActionLabel = computed(() => {
  if (!form.value.type) return '请选择分类'
  if (!form.value.location) return '请先标记位置'
  if (!contentLen.value) return '请填写内容'
  return '请完善必填项'
})

const scrollToStep = (key: string) => {
  const idMap: Record<string, string> = {
    type: 'fb-step-type',
    loc: 'fb-step-loc',
    content: 'fb-step-content',
  }
  const el = document.getElementById(idMap[key] || '')
  el?.scrollIntoView({ behavior: 'smooth', block: 'center' })
}

const showMapPopup = ref(false)
const myLng = ref(DEFAULT_MAP_CENTER.lng)
const myLat = ref(DEFAULT_MAP_CENTER.lat)
const [initGcjLng, initGcjLat] = wgs84ToGcj02(DEFAULT_MAP_CENTER.lng, DEFAULT_MAP_CENTER.lat)
const mapCenter = ref<[number, number]>([initGcjLat, initGcjLng])
const selectMarkers = ref<{ lat: number; lng: number }[]>([])
const pendingLocation = ref<{ lat: number; lng: number } | null>(null)

const myFeedbacks = ref<FeedbackItem[]>([])
const feedbackCount = computed(() => myFeedbacks.value.length)

const tagType = feedbackTagType
const statusClass = feedbackStatusClass
const formatTime = formatDateTimeShort

const applyLocation = async (gcjLat: number, gcjLng: number, silent = false) => {
  const [wgsLng, wgsLat] = gcj02ToWgs84(gcjLng, gcjLat)
  form.value.lng = wgsLng
  form.value.lat = wgsLat
  selectMarkers.value = [{ lat: gcjLat, lng: gcjLng }]
  pendingLocation.value = { lat: gcjLat, lng: gcjLng }
  resolvingAddress.value = true
  form.value.location = '正在解析地址…'
  try {
    const geo = await reverseGeocode(wgsLng, wgsLat)
    form.value.address = geo.address
    form.value.location = geo.address
  } catch {
    form.value.address = ''
    form.value.location = `已标记（${gcjLat.toFixed(4)}, ${gcjLng.toFixed(4)}）`
  } finally {
    resolvingAddress.value = false
    locationStore.setLocation({
      lng: wgsLng,
      lat: wgsLat,
      address: form.value.address || form.value.location || undefined,
    })
    if (!silent) showToast('位置已更新')
  }
}

onMounted(async () => {
  const qType = String(route.query.category ?? route.query.type ?? '')
  if (['建议', '点赞', '投诉'].includes(qType)) {
    form.value.type = qType
  }
  const qContent = String(route.query.content ?? '')
  if (qContent.trim()) {
    form.value.content = qContent.trim().slice(0, 200)
  }

  const qLng = parseFloat(String(route.query.lng ?? ''))
  const qLat = parseFloat(String(route.query.lat ?? ''))
  if (!Number.isNaN(qLng) && !Number.isNaN(qLat)) {
    myLng.value = qLng
    myLat.value = qLat
    const [gcjLng, gcjLat] = wgs84ToGcj02(qLng, qLat)
    mapCenter.value = [gcjLat, gcjLng]
    hasGeo.value = true
    await applyLocation(gcjLat, gcjLng, true)
    showToast('已带入助手选点位置')
    return
  }

  if (navigator.geolocation) {
    navigator.geolocation.getCurrentPosition(
      (pos) => {
        myLng.value = pos.coords.longitude
        myLat.value = pos.coords.latitude
        const [gcjLng, gcjLat] = wgs84ToGcj02(myLng.value, myLat.value)
        mapCenter.value = [gcjLat, gcjLng]
        hasGeo.value = true
      },
      () => {
        hasGeo.value = false
      },
      { enableHighAccuracy: true, timeout: 8000 }
    )
  }
})

const selectCategory = (value: string) => {
  form.value.type = value
}

const appendHint = (hint: string) => {
  const cur = form.value.content.trim()
  if (cur.includes(hint)) return
  form.value.content = cur ? `${cur}；${hint}` : hint
}

const openMapPicker = () => {
  showMapPopup.value = true
}

const onMapPopupOpen = () => {
  if (selectMarkers.value.length) {
    pendingLocation.value = { ...selectMarkers.value[0] }
  } else if (hasGeo.value) {
    centerToMyLocation(true)
  }
}

const centerToMyLocation = async (silent = false) => {
  const [gcjLng, gcjLat] = wgs84ToGcj02(myLng.value, myLat.value)
  mapCenter.value = [gcjLat, gcjLng]
  await applyLocation(gcjLat, gcjLng, silent)
}

const useMyLocation = async () => {
  if (!hasGeo.value) {
    showToast('无法获取定位，请手动选点')
    openMapPicker()
    return
  }
  await centerToMyLocation()
}

const onTabChange = (name: string | number) => {
  if (name === 'list') fetchFeedbacks()
}

const onRefresh = async () => {
  await fetchFeedbacks()
  refreshing.value = false
}

const beforeRead = async (file: File | File[]) => {
  const f = Array.isArray(file) ? file[0] : file
  if (!f) return undefined

  // 大于 1MB 时前端压缩；async beforeRead 不能返回 true，否则会当作 Blob 传给 FileReader
  if (f.size > 1 * 1024 * 1024) {
    try {
      return await compressImage(f, {
        maxWidth: 1280,
        maxHeight: 1280,
        quality: 0.8,
      })
    } catch (e) {
      console.error('图片压缩失败:', e)
      return f
    }
  }
  return undefined
}

const onOversize = () => showToast('图片不能超过 10MB')

const onAfterRead = async (item: UploaderFileListItem | UploaderFileListItem[]) => {
  const fileItem = Array.isArray(item) ? item[0] : item
  const file = fileItem.file as File | undefined
  if (!file) return
  fileItem.status = 'uploading'
  fileItem.message = '上传中'
  try {
    const res = await uploadFeedbackImage(file)
    form.value.image = res.url
    fileItem.url = resolveMediaUrl(res.url)
    fileItem.status = 'done'
    fileItem.message = ''
  } catch {
    fileList.value = []
    form.value.image = ''
    showToast('图片上传失败，请重试')
  }
}

const onDeleteImage = () => {
  form.value.image = ''
}

const onMapClick = (e: { latlng: { lat: number; lng: number } }) => {
  const { lat, lng } = e.latlng
  selectMarkers.value = [{ lat, lng }]
  pendingLocation.value = { lat, lng }
}

const confirmLocation = async () => {
  if (!pendingLocation.value) {
    showToast('请先在地图上点击选择')
    return
  }
  const { lat, lng } = pendingLocation.value
  await applyLocation(lat, lng, true)
  showMapPopup.value = false
}

const onSubmitClick = () => {
  if (!canSubmit.value) {
    showToast(submitHint.value || '请完善必填项')
    return
  }
  onSubmit()
}

const onSubmit = async () => {
  if (submitting.value) return
  submitting.value = true
  try {
    const res = (await submitFeedback({
      lng: form.value.lng,
      lat: form.value.lat,
      content: form.value.content.trim(),
      type: form.value.type,
      image: form.value.image || undefined,
      address: form.value.address || form.value.location || undefined,
    })) as { success?: boolean; message?: string }
    if (res?.success === false) {
      showToast(res.message || '提交失败')
      return
    }
    showSuccessToast(res?.message || '提交成功')
    form.value = { type: '建议', location: '', address: '', lng: 0, lat: 0, content: '', image: '' }
    fileList.value = []
    selectMarkers.value = []
    pendingLocation.value = null
    activeTab.value = 'list'
    fetchFeedbacks()
  } catch {
    /* interceptor */
  } finally {
    submitting.value = false
  }
}

const fetchFeedbacks = async () => {
  listLoading.value = true
  try {
    const list = await getMyFeedbacks()
    myFeedbacks.value = (list ?? []).map((item) => ({
      id: item.id,
      type: item.type,
      status: item.statusLabel || item.status,
      statusLabel: item.statusLabel || item.status,
      content: item.content,
      time: item.time ?? '',
      imageUrl: item.imageUrl,
      address: item.address,
    }))
  } catch {
    myFeedbacks.value = []
    showToast('反馈列表加载失败')
  } finally {
    listLoading.value = false
  }
}

const openFeedback = (item: { id: number }) => {
  router.push(`/feedback/${item.id}`)
}
</script>

<style scoped>
.feedback-page {
  height: 100%;
  display: flex;
  flex-direction: column;
  padding-bottom: var(--app-tabbar-reserve);
  background: #f0f2f5;
}

.feedback-page :deep(.van-tabs) {
  display: flex;
  flex-direction: column;
  height: 100%;
}

.feedback-page :deep(.van-tabs__content) {
  flex: 1;
  min-height: 0;
}

.feedback-page :deep(.van-tab__panel) {
  height: 100%;
}

.feedback-page :deep(.van-tabs__wrap) {
  background: #fff;
}

.tab-body {
  height: 100%;
  overflow-y: auto;
  -webkit-overflow-scrolling: touch;
}

.tab-badge {
  margin-left: 4px;
  transform: translateY(-2px);
}

/* Hero */
.hero-banner {
  margin: 10px 12px 0;
  padding: 14px 16px;
  border-radius: 14px;
  background: linear-gradient(135deg, #1989fa 0%, #3aa1ff 55%, #69b9ff 100%);
  display: flex;
  justify-content: space-between;
  align-items: center;
  color: #fff;
  box-shadow: 0 6px 18px rgba(25, 137, 250, 0.24);
}

.hero-title {
  font-size: 18px;
  font-weight: 700;
  margin: 0 0 4px;
  letter-spacing: 0.4px;
}

.hero-desc {
  margin: 0;
  font-size: 12px;
  opacity: 0.92;
  line-height: 1.45;
  max-width: 240px;
}

.hero-icon {
  width: 42px;
  height: 42px;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.2);
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 22px;
  flex-shrink: 0;
}

/* Progress */
.progress-strip {
  display: flex;
  justify-content: space-between;
  margin: 12px 16px 2px;
  padding: 0 4px;
}

.progress-item {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 6px;
  position: relative;
  border: none;
  background: transparent;
  padding: 0;
  cursor: pointer;
}

.progress-item:not(:last-child)::after {
  content: '';
  position: absolute;
  top: 10px;
  left: calc(50% + 14px);
  width: calc(100% - 28px);
  height: 2px;
  background: #dcdee0;
}

.progress-item.done:not(:last-child)::after {
  background: #1989fa;
}

.progress-dot {
  width: 22px;
  height: 22px;
  border-radius: 50%;
  background: #fff;
  border: 2px solid #dcdee0;
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 1;
}

.progress-item.done .progress-dot {
  background: #1989fa;
  border-color: #1989fa;
  color: #fff;
}

.progress-item.current .progress-dot {
  border-color: #1989fa;
  box-shadow: 0 0 0 3px rgba(25, 137, 250, 0.15);
}

.dot-inner {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: #c8c9cc;
}

.progress-item.current .dot-inner {
  background: #1989fa;
}

.progress-label {
  font-size: 11px;
  color: #969799;
}

.progress-item.done .progress-label,
.progress-item.current .progress-label {
  color: #323233;
  font-weight: 500;
}

/* Cards */
.feedback-form {
  padding-bottom: 8px;
}

.form-card {
  margin: 12px 12px 0;
  background: #fff;
  border-radius: 14px;
  overflow: hidden;
  box-shadow: 0 2px 14px rgba(0, 0, 0, 0.05);
  border: 1.5px solid transparent;
  transition: border-color 0.2s ease, box-shadow 0.2s ease;
}

.form-card.focus {
  border-color: rgba(25, 137, 250, 0.35);
  box-shadow: 0 4px 18px rgba(25, 137, 250, 0.1);
}

.card-title {
  padding: 14px 16px 8px;
  font-size: 14px;
  font-weight: 600;
  color: #323233;
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.required {
  font-size: 11px;
  color: #ee0a24;
  font-weight: 400;
}

.optional {
  font-size: 11px;
  color: #969799;
  font-weight: 400;
}

.char-count {
  font-size: 12px;
  color: #969799;
  font-weight: 400;
}

.char-count.warn {
  color: #ff976a;
}

/* Category */
.category-tags {
  display: flex;
  gap: 8px;
  padding: 0 12px 14px;
}

.category-tag {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 2px;
  padding: 12px 6px;
  border-radius: 10px;
  background: #f7f8fa;
  border: 1.5px solid transparent;
  transition: transform 0.15s, border-color 0.15s, background 0.15s;
  cursor: pointer;
  font: inherit;
  color: inherit;
}

.category-tag:active {
  transform: scale(0.97);
}

.category-tag.active {
  background: linear-gradient(180deg, #ecf5ff 0%, #f5faff 100%);
  border-color: #1989fa;
}

.tag-icon {
  font-size: 22px;
  color: #969799;
  margin-bottom: 2px;
}

.category-tag.active .tag-icon {
  color: #1989fa;
}

.tag-text {
  font-size: 14px;
  font-weight: 600;
  color: #323233;
}

.category-tag.active .tag-text {
  color: #1989fa;
}

.tag-desc {
  font-size: 10px;
  color: #969799;
}

/* Location */
.location-card {
  padding: 12px 14px 14px;
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.location-card.selected {
  background: linear-gradient(180deg, #fff 0%, #f8fbff 100%);
}

.location-main {
  display: flex;
  align-items: center;
  gap: 12px;
  width: 100%;
  border: none;
  background: transparent;
  padding: 2px 0;
  text-align: left;
  cursor: pointer;
}

.location-icon-wrap {
  width: 40px;
  height: 40px;
  border-radius: 10px;
  background: #ecf5ff;
  color: #1989fa;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 20px;
  flex-shrink: 0;
}

.location-info {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.location-label {
  font-size: 12px;
  color: #969799;
  display: inline-flex;
  align-items: center;
  gap: 6px;
}

.required-inline {
  font-style: normal;
  font-size: 11px;
  color: #ee0a24;
}

.location-value {
  font-size: 14px;
  color: #323233;
  font-weight: 500;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.location-value.placeholder {
  color: #b0b7c3;
  font-weight: 400;
}

.location-arrow {
  color: #c8c9cc;
  flex-shrink: 0;
}

.locate-btn {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 6px;
  width: 100%;
  height: 40px;
  border-radius: 10px;
  border: 1px dashed rgba(25, 137, 250, 0.45);
  background: #f5faff;
  color: #1989fa;
  font-size: 13px;
  font-weight: 600;
  cursor: pointer;
}

.locate-btn:active {
  background: #ecf5ff;
}

/* Content */
.hint-chips {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  padding: 0 16px 8px;
}

.hint-chip {
  font-size: 12px;
  color: #1989fa;
  background: #ecf5ff;
  padding: 5px 10px;
  border-radius: 14px;
  line-height: 1.4;
  border: none;
  cursor: pointer;
}

.hint-chip:active {
  opacity: 0.75;
}

.content-field {
  padding: 0 16px 8px;
}

.content-field :deep(.van-field__control) {
  min-height: 100px;
  font-size: 15px;
  line-height: 1.55;
}

.content-bar {
  height: 3px;
  margin: 0 16px 14px;
  background: #f2f3f5;
  border-radius: 2px;
  overflow: hidden;
}

.content-bar-fill {
  height: 100%;
  background: linear-gradient(90deg, #1989fa, #69b9ff);
  border-radius: 2px;
  transition: width 0.2s;
}

/* Photo */
.photo-card {
  padding-bottom: 14px;
}

.photo-card :deep(.van-uploader) {
  padding: 0 16px;
}

.upload-slot {
  width: 72px;
  height: 72px;
  border-radius: 10px;
  border: 1px dashed #dcdee0;
  background: #fafafa;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 4px;
  font-size: 11px;
  color: #969799;
}

.form-bottom-spacer {
  height: 118px;
}

/* Submit */
.submit-bar {
  position: fixed;
  left: 0;
  right: 0;
  bottom: var(--app-tabbar-reserve);
  padding: 8px 16px 10px;
  background: rgba(255, 255, 255, 0.96);
  backdrop-filter: blur(10px);
  z-index: 10;
  border-top: 1px solid #ebedf0;
  box-shadow: 0 -6px 18px rgba(15, 40, 90, 0.05);
}

.submit-hint {
  font-size: 12px;
  color: #8a93a3;
  text-align: center;
  margin: 0 0 8px;
}

.submit-bar :deep(.submit-btn.van-button--primary) {
  height: 46px;
  font-size: 15px;
  font-weight: 600;
  border: none;
  background: #c8c9cc;
  box-shadow: none;
}

.submit-bar :deep(.submit-btn.ready.van-button--primary) {
  background: linear-gradient(90deg, #1989fa, #3aa1ff);
  box-shadow: 0 4px 14px rgba(25, 137, 250, 0.35);
}

.submit-bar :deep(.van-button--disabled) {
  opacity: 1;
}

/* List */
.list-tab {
  min-height: 100%;
}

.list-skeleton {
  padding: 16px;
}

.list-wrapper {
  padding: 12px 12px 24px;
}

.list-summary {
  font-size: 12px;
  color: #969799;
  margin-bottom: 10px;
  padding-left: 4px;
}

.feedback-card {
  background: #fff;
  border-radius: 14px;
  padding: 14px;
  margin-bottom: 10px;
  box-shadow: 0 2px 14px rgba(0, 0, 0, 0.05);
  display: flex;
  gap: 12px;
}

.feedback-card:active {
  transform: scale(0.995);
}

.card-thumb {
  flex-shrink: 0;
}

.card-body {
  flex: 1;
  min-width: 0;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 8px;
  gap: 8px;
}

.status-pill {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  font-size: 11px;
  font-weight: 500;
  padding: 2px 8px;
  border-radius: 10px;
  background: #ecf5ff;
  color: #1989fa;
  flex-shrink: 0;
}

.status-pill.success {
  background: #e8f8ef;
  color: #07c160;
}

.status-pill.closed {
  background: #f2f3f5;
  color: #969799;
}

.status-pill.pending .status-dot {
  background: #1989fa;
}

.status-dot {
  width: 5px;
  height: 5px;
  border-radius: 50%;
  background: currentColor;
}

.card-address {
  display: flex;
  align-items: center;
  gap: 4px;
  font-size: 12px;
  color: #969799;
  margin-bottom: 8px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.content {
  font-size: 14px;
  color: #646566;
  margin-bottom: 8px;
  line-height: 1.55;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.card-footer {
  display: flex;
  align-items: center;
  gap: 4px;
  font-size: 12px;
  color: #969799;
}

.view-detail {
  margin-left: auto;
  color: #1989fa;
  font-size: 12px;
}

.card-footer .arrow {
  font-size: 12px;
  color: #1989fa;
}

/* Map popup */
.map-select-wrapper {
  height: 100%;
  display: flex;
  flex-direction: column;
  background: #fff;
}

.map-select-header {
  padding: 14px 16px;
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.map-close {
  font-size: 20px;
  color: #969799;
  padding: 4px;
}

.map-title {
  font-size: 16px;
  font-weight: 600;
  color: #323233;
}

.map-tip {
  padding: 0 16px 10px;
  font-size: 12px;
  color: #969799;
  display: flex;
  align-items: center;
  gap: 4px;
}

.map-box {
  flex: 1;
  min-height: 0;
  position: relative;
}

.map-locate-fab {
  position: absolute;
  right: 12px;
  bottom: 12px;
  z-index: 500;
  box-shadow: 0 2px 10px rgba(25, 137, 250, 0.35);
}

.map-preview {
  padding: 10px 16px 16px;
  font-size: 12px;
  color: #646566;
  background: #f7f8fa;
  border-top: 1px solid #ebedf0;
  display: flex;
  align-items: center;
  gap: 6px;
  min-height: 40px;
}
</style>
