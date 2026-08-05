<template>
  <div class="scenario-detail-page">
    <van-nav-bar
      title="方案详情"
      left-arrow
      fixed
      placeholder
      @click-left="onClickLeft"
    >
      <template #right>
        <van-icon name="share-o" class="nav-share" @click="onShare" />
      </template>
    </van-nav-bar>

    <van-skeleton v-if="loading" title :row="8" class="page-skeleton" />

    <van-empty
      v-else-if="!scenario"
      image="error"
      description="方案加载失败，请返回重试"
    >
      <van-button round type="primary" size="small" @click="fetchDetail">重新加载</van-button>
    </van-empty>

    <template v-else>
      <div class="content-wrapper">
        <section class="hero-card">
          <span class="hero-badge">改造方案</span>
          <h1 class="title">{{ displayName }}</h1>
          <p class="hero-meta">
            {{ totalVotes > 0 ? `已有 ${totalVotes} 位市民参与投票` : '还没有人投票，欢迎成为第一位发声者' }}
          </p>
        </section>

        <section v-if="scenario.description" class="section">
          <h2 class="section-title">方案说明</h2>
          <p class="desc">{{ scenario.description }}</p>
        </section>

        <section v-if="hasCompareData" class="section">
          <h2 class="section-title">改造效果对比</h2>
          <div class="compare-grid" :class="{ single: !(beforeParsed && afterParsed) }">
            <div v-if="beforeParsed" class="compare-card before">
              <span class="compare-label">改造前</span>
              <strong class="compare-value">{{ beforeParsed.metric }}</strong>
              <span v-if="beforeParsed.note" class="compare-note">{{ beforeParsed.note }}</span>
            </div>
            <div v-if="beforeParsed && afterParsed" class="compare-arrow" aria-hidden="true">
              <van-icon name="arrow" />
            </div>
            <div v-if="afterParsed" class="compare-card after">
              <span class="compare-label">改造后预计</span>
              <strong class="compare-value">{{ afterParsed.metric }}</strong>
              <span v-if="afterParsed.note" class="compare-note">{{ afterParsed.note }}</span>
            </div>
          </div>
          <p class="compare-tip">数据来自方案模拟结果，供市民参考后投票</p>
        </section>

        <section class="section">
          <h2 class="section-title">当前投票情况</h2>
          <div v-if="totalVotes === 0" class="vote-empty">
            <p>暂无投票结果</p>
            <span>你的一票会直接影响这里的统计</span>
          </div>
          <template v-else>
            <div class="vote-stats">
              <div class="stat-item">
                <span class="label">赞成</span>
                <span class="value agree">{{ scenario.agree }}</span>
              </div>
              <div class="stat-divider" />
              <div class="stat-item">
                <span class="label">反对</span>
                <span class="value disagree">{{ scenario.disagree }}</span>
              </div>
              <div class="stat-divider" />
              <div class="stat-item">
                <span class="label">合计</span>
                <span class="value total">{{ totalVotes }}</span>
              </div>
            </div>
            <div class="progress-box">
              <div class="progress-track">
                <div
                  class="progress-fill agree"
                  :style="{ width: agreePercentage + '%' }"
                />
              </div>
              <div class="progress-labels">
                <span class="agree-label">赞成 {{ agreePercentage.toFixed(0) }}%</span>
                <span class="disagree-label">反对 {{ (100 - agreePercentage).toFixed(0) }}%</span>
              </div>
            </div>
          </template>
        </section>
      </div>

      <div class="action-bar">
        <p class="action-tip">每人每方案仅可投票一次，请谨慎选择</p>
        <template v-if="hasVoted">
          <div class="voted-panel">
            <van-icon name="checked" class="voted-icon" />
            <div>
              <strong>你已完成投票</strong>
              <span>感谢参与，结果将随市民意见持续更新</span>
            </div>
          </div>
        </template>
        <div v-else class="vote-btns">
          <button
            type="button"
            class="vote-btn agree"
            :disabled="voting"
            @click="onVote(true)"
          >
            <van-icon name="good-job-o" />
            <span>赞成</span>
          </button>
          <button
            type="button"
            class="vote-btn disagree"
            :disabled="voting"
            @click="onVote(false)"
          >
            <van-icon name="close" />
            <span>反对</span>
          </button>
        </div>
      </div>
    </template>

    <van-action-sheet
      v-model:show="showShareSheet"
      :actions="shareActions"
      cancel-text="取消"
      description="选择分享方式，发给邻居一起投票"
      close-on-click-action
      @select="onShareSelect"
    />
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { showConfirmDialog, showToast } from 'vant'
import type { ActionSheetAction } from 'vant'
import { getScenarioDetail, voteScenario } from '@/api'
import { useUserStore } from '@/stores/user'
import {
  buildInviteText,
  canUseNativeShare,
  copyText,
  nativeShare,
  type SharePayload,
} from '@/utils/share'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const scenarioId = route.params.id as string

const scenario = ref<{
  id: number | string
  name: string
  description: string
  agree: number
  disagree: number
  beforeText?: string
  afterText?: string
} | null>(null)
const loading = ref(true)
const hasVoted = ref(false)
const voting = ref(false)
const showShareSheet = ref(false)

const displayName = computed(() =>
  (scenario.value?.name || '').replace(/^【演示】\s*/, '')
)

const sharePayload = computed<SharePayload>(() => {
  const title = displayName.value
    ? `邀请你看看：${displayName.value}`
    : '城市数字孪生 · 改造方案'
  return {
    title,
    text: '我在城市数字孪生看到一个改造方案，邀请你一起看看并投票。',
    url: typeof window !== 'undefined' ? window.location.href : '',
  }
})

const shareActions = computed<ActionSheetAction[]>(() => {
  const actions: ActionSheetAction[] = [
    {
      name: '复制链接',
      subname: '粘贴到微信、短信即可发给邻居',
    },
    {
      name: '复制邀请文案',
      subname: '包含方案名称和链接',
    },
  ]
  if (canUseNativeShare(sharePayload.value)) {
    actions.push({
      name: '系统分享',
      subname: '调用手机自带分享面板',
    })
  }
  return actions
})

const totalVotes = computed(() => {
  if (!scenario.value) return 0
  return scenario.value.agree + scenario.value.disagree
})

const agreePercentage = computed(() => {
  if (totalVotes.value === 0) return 0
  return (scenario.value!.agree / totalVotes.value) * 100
})

interface CompareParsed {
  metric: string
  note?: string
}

const parseCompare = (raw: string | undefined): CompareParsed | null => {
  const text = (raw || '').trim()
  if (!text) return null
  const labeled = text.match(/^(.+?)\s*([\d.]+%)\s*[（(](.+?)[）)]\s*$/)
  if (labeled) {
    return {
      metric: labeled[2],
      note: labeled[1].trim() || labeled[3].trim(),
    }
  }
  const pct = text.match(/([\d.]+%)/)
  if (pct) {
    const note = text.replace(pct[0], '').replace(/[（(]/g, '').replace(/[）)]/g, '').trim()
    return { metric: pct[1], note: note || undefined }
  }
  return { metric: text.slice(0, 24) }
}

const beforeParsed = computed(() => parseCompare(scenario.value?.beforeText))
const afterParsed = computed(() => parseCompare(scenario.value?.afterText))
const hasCompareData = computed(() => beforeParsed.value || afterParsed.value)

onMounted(() => {
  fetchDetail()
})

const fetchDetail = async () => {
  loading.value = true
  try {
    const res: any = await getScenarioDetail(scenarioId)
    scenario.value = {
      id: res.id,
      name: res.name,
      description: res.description || '',
      agree: res.agreeCount ?? 0,
      disagree: res.disagreeCount ?? 0,
      beforeText: res.beforeText,
      afterText: res.afterText,
    }
    hasVoted.value = !!res.hasVoted
  } catch {
    scenario.value = null
    showToast('方案详情加载失败')
  } finally {
    loading.value = false
  }
}

const onClickLeft = () => {
  router.back()
}

const onVote = async (agree: boolean) => {
  try {
    await showConfirmDialog({
      title: agree ? '确认投赞成票？' : '确认投反对票？',
      message: agree
        ? `你将支持「${displayName.value}」。每人仅可投一次，提交后不可更改。`
        : `你将反对「${displayName.value}」。每人仅可投一次，提交后不可更改。`,
      confirmButtonText: '确认投票',
      cancelButtonText: '再想想',
      confirmButtonColor: agree ? '#07c160' : '#ee0a24',
    })
  } catch {
    return
  }

  voting.value = true
  try {
    const res: any = await voteScenario({
      scenarioId,
      voteType: agree ? 'agree' : 'disagree',
    })
    if (res && res.success === false) {
      showToast(res.message || '投票失败')
      return
    }
    showToast(res?.message || '投票成功，感谢参与')
    hasVoted.value = true
    userStore.setVoted(Number(scenarioId))
    await userStore.fetchUserStats()
    await fetchDetail()
  } catch {
    /* interceptor */
  } finally {
    voting.value = false
  }
}

const onShare = () => {
  showShareSheet.value = true
}

const onShareSelect = async (action: ActionSheetAction) => {
  const payload = sharePayload.value
  try {
    if (action.name === '复制链接') {
      await copyText(payload.url)
      showToast('链接已复制，去微信粘贴发给邻居吧')
      return
    }
    if (action.name === '复制邀请文案') {
      await copyText(buildInviteText(payload))
      showToast('邀请文案已复制')
      return
    }
    if (action.name === '系统分享') {
      const shared = await nativeShare(payload)
      if (shared) showToast('已打开系统分享')
    }
  } catch {
    showToast('分享失败，请稍后重试或手动复制地址栏链接')
  }
}
</script>

<style scoped>
.scenario-detail-page {
  min-height: 100vh;
  min-height: 100dvh;
  background: #eef2f7;
  padding-bottom: calc(168px + env(safe-area-inset-bottom, 0px));
}

.nav-share {
  font-size: 18px;
  color: #1989fa;
  padding: 4px;
}

.page-skeleton {
  margin: 16px;
  padding: 16px;
  background: #fff;
  border-radius: 16px;
}

.content-wrapper {
  padding: 12px 14px 8px;
}

.hero-card {
  background: linear-gradient(155deg, #0a5fd4 0%, #1989fa 48%, #5eb3ff 100%);
  border-radius: 18px;
  padding: 18px 18px 20px;
  color: #fff;
  margin-bottom: 12px;
  box-shadow: 0 10px 28px rgba(25, 137, 250, 0.22);
}

.hero-badge {
  display: inline-block;
  font-size: 11px;
  padding: 3px 8px;
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.18);
  border: 1px solid rgba(255, 255, 255, 0.22);
  margin-bottom: 10px;
}

.title {
  margin: 0;
  font-size: 22px;
  font-weight: 700;
  line-height: 1.35;
  letter-spacing: 0.2px;
}

.hero-meta {
  margin: 10px 0 0;
  font-size: 13px;
  line-height: 1.5;
  color: rgba(255, 255, 255, 0.88);
}

.section {
  background: #fff;
  border-radius: 16px;
  padding: 16px;
  margin-bottom: 12px;
  box-shadow: 0 4px 16px rgba(15, 40, 90, 0.05);
}

.section-title {
  margin: 0 0 12px;
  font-size: 15px;
  font-weight: 700;
  color: #1f2329;
  display: flex;
  align-items: center;
}

.section-title::before {
  content: '';
  display: inline-block;
  width: 3px;
  height: 14px;
  background: #1989fa;
  margin-right: 8px;
  border-radius: 2px;
}

.desc {
  margin: 0;
  font-size: 15px;
  color: #5c6573;
  line-height: 1.7;
}

.compare-grid {
  display: grid;
  grid-template-columns: 1fr 28px 1fr;
  align-items: stretch;
  gap: 8px;
}

.compare-grid.single {
  grid-template-columns: 1fr;
}

.compare-card {
  border-radius: 14px;
  padding: 14px 12px;
  text-align: center;
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.compare-card.before {
  background: #f5f7fa;
}

.compare-card.after {
  background: #eefaf3;
}

.compare-label {
  font-size: 12px;
  color: #8a93a3;
}

.compare-value {
  font-size: 22px;
  font-weight: 700;
  color: #1f2329;
  line-height: 1.2;
}

.compare-card.after .compare-value {
  color: #059669;
}

.compare-note {
  font-size: 12px;
  color: #8a93a3;
  line-height: 1.4;
}

.compare-arrow {
  display: flex;
  align-items: center;
  justify-content: center;
  color: #c0c4cc;
  font-size: 16px;
}

.compare-tip {
  margin: 10px 0 0;
  font-size: 12px;
  color: #9aa3b2;
  line-height: 1.5;
}

.vote-empty {
  text-align: center;
  padding: 18px 8px 8px;
}

.vote-empty p {
  margin: 0 0 4px;
  font-size: 15px;
  font-weight: 600;
  color: #323233;
}

.vote-empty span {
  font-size: 12px;
  color: #969799;
}

.vote-stats {
  display: flex;
  align-items: center;
  justify-content: space-around;
  margin-bottom: 14px;
}

.stat-item {
  text-align: center;
  flex: 1;
}

.stat-item .label {
  font-size: 12px;
  color: #969799;
  display: block;
  margin-bottom: 4px;
}

.stat-item .value {
  font-size: 22px;
  font-weight: 700;
  line-height: 1.1;
}

.stat-item .value.agree {
  color: #07c160;
}

.stat-item .value.disagree {
  color: #ee0a24;
}

.stat-item .value.total {
  color: #1989fa;
}

.stat-divider {
  width: 1px;
  height: 28px;
  background: #ebedf0;
}

.progress-box {
  padding: 0 2px;
}

.progress-track {
  height: 10px;
  border-radius: 999px;
  overflow: hidden;
  background: #ffe1e1;
}

.progress-fill.agree {
  height: 100%;
  background: linear-gradient(90deg, #52c41a, #07c160);
  border-radius: 999px;
  transition: width 0.45s ease;
}

.progress-labels {
  display: flex;
  justify-content: space-between;
  margin-top: 8px;
  font-size: 12px;
  font-weight: 600;
}

.agree-label {
  color: #07c160;
}

.disagree-label {
  color: #ee0a24;
}

.action-bar {
  position: fixed;
  left: 0;
  right: 0;
  bottom: 0;
  z-index: 20;
  padding: 10px 16px calc(12px + env(safe-area-inset-bottom, 0px));
  background: rgba(255, 255, 255, 0.96);
  backdrop-filter: blur(10px);
  border-top: 1px solid #ebedf0;
  box-shadow: 0 -8px 24px rgba(15, 40, 90, 0.06);
}

.action-tip {
  margin: 0 0 10px;
  text-align: center;
  font-size: 12px;
  color: #9aa3b2;
}

.vote-btns {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 12px;
}

.vote-btn {
  height: 48px;
  border-radius: 14px;
  border: none;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 6px;
  font-size: 16px;
  font-weight: 600;
  cursor: pointer;
  transition: transform 0.15s ease, opacity 0.15s ease;
}

.vote-btn:active:not(:disabled) {
  transform: scale(0.98);
}

.vote-btn:disabled {
  opacity: 0.65;
}

.vote-btn.agree {
  color: #fff;
  background: linear-gradient(135deg, #39c96a, #07c160);
  box-shadow: 0 6px 16px rgba(7, 193, 96, 0.28);
}

.vote-btn.disagree {
  color: #fff;
  background: linear-gradient(135deg, #ff6b6b, #ee0a24);
  box-shadow: 0 6px 16px rgba(238, 10, 36, 0.22);
}

.voted-panel {
  display: flex;
  align-items: flex-start;
  gap: 10px;
  padding: 14px 16px;
  border-radius: 14px;
  background: #eefaf3;
}

.voted-icon {
  margin-top: 2px;
  font-size: 20px;
  color: #07c160;
}

.voted-panel strong {
  display: block;
  font-size: 15px;
  color: #07c160;
  margin-bottom: 2px;
}

.voted-panel span {
  font-size: 12px;
  color: #646566;
  line-height: 1.45;
}
</style>
