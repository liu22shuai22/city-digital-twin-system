<template>
  <div class="lazy-image-wrapper" :class="wrapperClass">
    <img
      ref="imgRef"
      :data-src="src"
      :alt="alt"
      :class="imgClass"
      :style="imgStyle"
      @load="onLoad"
      @error="onError"
    />
    <div v-if="isLoading" class="lazy-placeholder">
      <div class="loading-spinner"></div>
      <span v-if="showLoadingText" class="loading-text">加载中...</span>
    </div>
    <div v-else-if="hasError" class="lazy-error">
      <slot name="error">
        <span class="error-text">图片加载失败</span>
      </slot>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted, onUnmounted } from 'vue'

interface Props {
  src: string
  alt?: string
  placeholder?: string
  width?: string | number
  height?: string | number
  fit?: 'cover' | 'contain' | 'fill' | 'none' | 'scale-down'
  showLoading?: boolean
  showLoadingText?: boolean
}

const props = withDefaults(defineProps<Props>(), {
  alt: '',
  placeholder: '',
  fit: 'cover',
  showLoading: true,
  showLoadingText: false,
})

const emit = defineEmits<{
  (e: 'load'): void
  (e: 'error'): void
}>()

const imgRef = ref<HTMLImageElement | null>(null)
const isLoading = ref(true)
const hasError = ref(false)
let observer: IntersectionObserver | null = null

const wrapperClass = computed(() => ({
  'lazy-image-wrapper': true,
  'lazy-loading': isLoading.value,
  'lazy-loaded': !isLoading.value && !hasError.value,
  'lazy-error': hasError.value,
}))

const imgClass = computed(() => ({
  'lazy-image': true,
}))

const imgStyle = computed(() => ({
  width: typeof props.width === 'number' ? `${props.width}px` : props.width,
  height: typeof props.height === 'number' ? `${props.height}px` : props.height,
  objectFit: props.fit,
}))

const loadImage = () => {
  if (!imgRef.value || !props.src) return
  
  isLoading.value = true
  hasError.value = false
  
  const img = new Image()
  img.onload = () => {
    if (imgRef.value) {
      imgRef.value.src = props.src
      isLoading.value = false
      emit('load')
    }
  }
  
  img.onerror = () => {
    if (imgRef.value) {
      isLoading.value = false
      hasError.value = true
      if (props.placeholder) {
        imgRef.value.src = props.placeholder
      }
      emit('error')
    }
  }
  
  img.src = props.src
}

const onLoad = () => {
  isLoading.value = false
}

const onError = () => {
  hasError.value = true
}

onMounted(() => {
  if ('IntersectionObserver' in window) {
    observer = new IntersectionObserver(
      (entries) => {
        entries.forEach((entry) => {
          if (entry.isIntersecting) {
            loadImage()
            observer?.unobserve(entry.target)
          }
        })
      },
      {
        rootMargin: '100px',
        threshold: 0.1,
      }
    )
    
    if (imgRef.value) {
      observer.observe(imgRef.value)
    }
  } else {
    loadImage()
  }
})

onUnmounted(() => {
  observer?.disconnect()
})
</script>

<style scoped>
.lazy-image-wrapper {
  position: relative;
  overflow: hidden;
  background: #f5f5f5;
}

.lazy-image {
  width: 100%;
  height: 100%;
  transition: opacity 0.3s ease;
}

.lazy-loading .lazy-image {
  opacity: 0;
}

.lazy-loaded .lazy-image {
  opacity: 1;
}

.lazy-placeholder {
  position: absolute;
  inset: 0;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  background: linear-gradient(135deg, #f5f5f5 0%, #e8e8e8 100%);
}

.loading-spinner {
  width: 24px;
  height: 24px;
  border: 2px solid #ddd;
  border-top-color: #1989fa;
  border-radius: 50%;
  animation: spin 0.8s linear infinite;
}

@keyframes spin {
  to { transform: rotate(360deg); }
}

.loading-text {
  margin-top: 8px;
  font-size: 12px;
  color: #999;
}

.lazy-error {
  position: absolute;
  inset: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  background: #fff1f0;
}

.error-text {
  font-size: 14px;
  color: #ff4d4f;
}
</style>