<template>
  <section class="recent-section">
    <div class="section-head">
      <span class="section-title">我的街拍</span>
      <button
        v-if="photos.length"
        type="button"
        class="section-link"
        @click="$emit('go-history')"
      >
        全部 {{ photoCount }}
      </button>
    </div>

    <div v-if="!photos.length" class="recent-empty">
      <p class="recent-empty-title">还没有街拍记录</p>
      <p class="recent-empty-desc">拍下身边的街道，马上生成舒适度报告</p>
      <button type="button" class="recent-empty-btn" @click="$emit('open-camera')">
        开始第一张
      </button>
    </div>

    <div v-else class="recent-scroll">
      <button type="button" class="recent-add" @click="$emit('open-camera')">
        <van-icon name="plus" size="22" color="#1989fa" />
        <span>拍一张</span>
      </button>

      <button
        v-for="item in photos"
        :key="item.id"
        type="button"
        class="recent-thumb"
        @click="$emit('go-history')"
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
</template>

<script setup lang="ts">
import type { StreetPhotoItem } from '@/api/types'
import { resolveMediaUrl } from '@/utils/mediaUrl'
import { getScoreLevel } from '@/utils/scoreLevel'

defineProps<{
  photos: StreetPhotoItem[]
  photoCount: number
}>()

defineEmits<{
  'open-camera': []
  'go-history': []
}>()
</script>

<style scoped>
.recent-section {
  --blue: #1989fa;
  --green: #07c160;
  --orange: #ff976a;
  --red: #ee0a24;
  margin-bottom: 12px;
  background: #fff;
  border-radius: 14px;
  padding: 14px 12px 12px;
  box-shadow: 0 2px 12px rgba(15, 35, 80, 0.05);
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

.recent-empty {
  text-align: center;
  padding: 18px 12px 14px;
  border-radius: 12px;
  background: #f7f9fc;
}

.recent-empty-title {
  margin: 0 0 4px;
  font-size: 14px;
  font-weight: 600;
  color: #323233;
}

.recent-empty-desc {
  margin: 0 0 12px;
  font-size: 12px;
  color: #969799;
  line-height: 1.5;
}

.recent-empty-btn {
  border: none;
  border-radius: 999px;
  padding: 8px 18px;
  background: linear-gradient(135deg, #4dabf7, #1989fa);
  color: #fff;
  font-size: 13px;
  font-weight: 600;
  box-shadow: 0 4px 12px rgba(25, 137, 250, 0.28);
}

.recent-empty-btn:active {
  transform: scale(0.98);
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
</style>
