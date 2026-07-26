<template>
  <div class="scenario-detail-page">
    <van-nav-bar
      title="方案详情"
      left-arrow
      @click-left="onClickLeft"
      fixed
      placeholder
    >
      <template #right>
        <van-icon name="share-o" class="nav-share" @click="onShare" />
      </template>
    </van-nav-bar>
    
    <div class="content-wrapper" v-if="scenario">
      <h2 class="title">{{ scenario.name }}</h2>
      
      <div class="section">
        <h3 class="section-title">方案描述</h3>
        <p class="desc">{{ scenario.description_for_public || scenario.desc }}</p>
      </div>

      <div class="section">
        <h3 class="section-title">改造效果对比</h3>
        <div class="comparison-box">
          <div class="compare-item">
            <span class="label">改造前：</span>
            <span class="value">{{ scenario.beforeText || '绿视率 15%' }}</span>
          </div>
          <div class="compare-item">
            <span class="label">改造后预计：</span>
            <span class="value highlight">{{ scenario.afterText || '绿视率 28%' }}</span>
          </div>
        </div>
      </div>

      <div class="section">
        <h3 class="section-title">当前投票情况</h3>
        <div class="vote-stats">
          <div class="stat-item">
            <span class="label">赞成</span>
            <span class="value agree">{{ scenario.agree }}</span>
          </div>
          <div class="stat-item">
            <span class="label">反对</span>
            <span class="value disagree">{{ scenario.disagree }}</span>
          </div>
        </div>
        <div class="progress-box">
          <van-progress 
            :percentage="agreePercentage" 
            stroke-width="8" 
            color="#07c160"
            track-color="#ee0a24"
            :show-pivot="false"
          />
          <div class="progress-labels">
            <span class="agree-label">{{ agreePercentage.toFixed(1) }}% 赞成</span>
            <span class="disagree-label">{{ (100 - agreePercentage).toFixed(1) }}% 反对</span>
          </div>
        </div>
      </div>

      <div class="actions">
        <template v-if="hasVoted">
          <van-button block round disabled class="voted-btn">已投票</van-button>
        </template>
        <template v-else>
          <div class="vote-btns">
            <van-button 
              type="primary" 
              icon="good-job-o" 
              round 
              class="vote-btn"
              @click="onVote(true)"
            >
              投赞成票
            </van-button>
            <van-button 
              type="danger" 
              icon="close" 
              round 
              plain
              class="vote-btn"
              @click="onVote(false)"
            >
              投反对票
            </van-button>
          </div>
        </template>
        <van-button 
          icon="share-o" 
          block 
          round 
          plain 
          type="primary" 
          class="share-btn"
          @click="onShare"
        >
          分享给邻居
        </van-button>
      </div>
    </div>
    
    <van-empty v-else description="加载中..." />
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { getScenarioDetail, voteScenario } from '@/api'
import { showToast } from 'vant'

const route = useRoute()
const router = useRouter()
const scenarioId = route.params.id as string

const scenario = ref<any>(null)
const hasVoted = ref(false)

const agreePercentage = computed(() => {
  if (!scenario.value) return 0
  const total = scenario.value.agree + scenario.value.disagree
  if (total === 0) return 50 // Default if no votes
  return (scenario.value.agree / total) * 100
})

onMounted(() => {
  fetchDetail()
})

const fetchDetail = async () => {
  try {
    const res: any = await getScenarioDetail(scenarioId)
    scenario.value = {
      id: res.id,
      name: res.name,
      description_for_public: res.description,
      agree: res.agreeCount ?? 0,
      disagree: res.disagreeCount ?? 0,
      beforeText: res.beforeText,
      afterText: res.afterText,
    }
    hasVoted.value = !!res.hasVoted
  } catch {
    scenario.value = null
  }
}

const onClickLeft = () => {
  router.back()
}

const onVote = async (agree: boolean) => {
  try {
    const res: any = await voteScenario({
      scenarioId,
      voteType: agree ? 'agree' : 'disagree',
    })
    if (res && res.success === false) {
      showToast(res.message || '投票失败')
      return
    }
    showToast(res?.message || '投票成功')
    hasVoted.value = true
    await fetchDetail()
  } catch {
    // 错误已在 request 中提示
  }
}

const copyText = async (text: string) => {
  if (navigator.clipboard?.writeText) {
    await navigator.clipboard.writeText(text)
    return
  }
  const textarea = document.createElement('textarea')
  textarea.value = text
  textarea.setAttribute('readonly', 'readonly')
  textarea.style.position = 'fixed'
  textarea.style.top = '-1000px'
  textarea.style.opacity = '0'
  document.body.appendChild(textarea)
  textarea.select()
  document.execCommand('copy')
  document.body.removeChild(textarea)
}

const onShare = async () => {
  const url = window.location.href
  const title = scenario.value?.name ? `【方案详情】${scenario.value.name}` : '方案详情'
  const text = '我在城市数字孪生平台看到一个改造方案，邀请你一起看看并参与投票。'

  if (navigator.share) {
    try {
      await navigator.share({ title, text, url })
      return
    } catch {
      // ignore
    }
  }

  try {
    await copyText(url)
    showToast('链接已复制，可粘贴发送')
  } catch {
    showToast('复制失败，请手动复制地址栏链接')
  }
}
</script>

<style scoped>
.scenario-detail-page {
  min-height: 100vh;
  background: #f7f8fa;
  padding-bottom: 24px;
}

.nav-share {
  font-size: 18px;
  color: #1989fa;
}

.content-wrapper {
  padding: 16px;
}

.title {
  font-size: 22px;
  color: #333;
  margin-bottom: 24px;
  font-weight: bold;
}

.section {
  background: #fff;
  border-radius: 8px;
  padding: 16px;
  margin-bottom: 16px;
  box-shadow: 0 2px 8px rgba(0,0,0,0.04);
}

.section-title {
  font-size: 16px;
  font-weight: bold;
  color: #333;
  margin-bottom: 12px;
  display: flex;
  align-items: center;
}

.section-title::before {
  content: '';
  display: inline-block;
  width: 4px;
  height: 16px;
  background: #1989fa;
  margin-right: 8px;
  border-radius: 2px;
}

.desc {
  font-size: 15px;
  color: #666;
  line-height: 1.6;
}

.comparison-box {
  background: #f8f9fb;
  border-radius: 6px;
  padding: 12px;
}

.compare-item {
  display: flex;
  margin-bottom: 8px;
  font-size: 14px;
}

.compare-item:last-child {
  margin-bottom: 0;
}

.compare-item .label {
  color: #666;
  width: 90px;
  flex-shrink: 0;
}

.compare-item .value {
  color: #333;
}

.compare-item .value.highlight {
  color: #07c160;
  font-weight: bold;
}

.vote-stats {
  display: flex;
  justify-content: space-around;
  margin-bottom: 16px;
}

.stat-item {
  text-align: center;
}

.stat-item .label {
  font-size: 13px;
  color: #999;
  display: block;
  margin-bottom: 4px;
}

.stat-item .value {
  font-size: 24px;
  font-weight: bold;
}

.stat-item .value.agree {
  color: #07c160;
}

.stat-item .value.disagree {
  color: #ee0a24;
}

.progress-box {
  padding: 0 8px;
}

.progress-labels {
  display: flex;
  justify-content: space-between;
  margin-top: 8px;
  font-size: 12px;
}

.agree-label {
  color: #07c160;
}

.disagree-label {
  color: #ee0a24;
}

.actions {
  margin-top: 32px;
}

.vote-btns {
  display: flex;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 16px;
}

.vote-btn {
  flex: 1;
}

.voted-btn {
  margin-bottom: 16px;
}

.share-btn {
  margin-top: 16px;
}
</style>
