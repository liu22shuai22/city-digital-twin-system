<template>
  <div class="profile-page">
    <div class="page-scroll">
      <header class="profile-header">
        <div class="header-deco d1" />
        <div class="header-deco d2" />
        <p class="header-slogan">城市数字孪生 · 市民中心</p>
      </header>

      <section class="user-card">
        <div class="user-row">
          <div class="avatar-block">
            <div class="avatar-ring">
              <van-image
                class="avatar-img"
                width="100%"
                height="100%"
                fit="cover"
                :src="displayAvatar"
              />
            </div>
            <span class="role-tag">共建员</span>
          </div>
          <div class="user-meta">
            <div class="name-row">
              <h1 class="user-name">{{ nickname }}</h1>
              <span class="rank-badge" :class="{ muted: !hasRank }">{{ rankText }}</span>
            </div>
            <p class="user-id">市民 ID · {{ userId }}</p>
            <div class="user-stats">
              <span class="stat-item">
                <strong>{{ pendingScenarios.length }}</strong>
                <em>可投票</em>
              </span>
              <span class="stat-divider" />
              <span class="stat-item">
                <strong>{{ points }}</strong>
                <em>积分</em>
              </span>
              <span class="stat-divider" />
              <span class="stat-item">
                <strong>{{ myFeedbacks.length }}</strong>
                <em>我的反馈</em>
              </span>
            </div>
          </div>
        </div>
      </section>

      <section v-if="hotspots.length" class="hotspot-banner">
        <div class="banner-inner">
          <van-icon name="volume-o" class="banner-icon" />
          <van-swipe
            class="hotspot-swipe"
            :autoplay="4000"
            vertical
            :show-indicators="false"
          >
            <van-swipe-item
              v-for="item in hotspots"
              :key="item.id"
              class="swipe-item"
              @click="onHotspotClick(item)"
            >
              <span class="hotspot-text">{{ item.text }}</span>
            </van-swipe-item>
          </van-swipe>
          <van-icon name="arrow" class="nav-arrow right" />
        </div>
      </section>

      <div class="tabs-container">
        <van-tabs
          v-model:active="activeTab"
          sticky
          animated
          swipeable
          color="#1989fa"
          title-active-color="#1989fa"
          line-width="24"
          @change="onProfileTabChange"
        >
          <van-tab title="待投票" name="vote_pending">
            <section class="content-section">
              <van-pull-refresh v-model="voteRefreshing" @refresh="onVoteRefresh">
                <van-skeleton v-if="voteLoading && !pendingScenarios.length" title :row="4" />
                <van-empty
                  v-else-if="!voteLoading && !pendingScenarios.length"
                  image="default"
                  description="暂无开放投票的改造方案"
                />
                <div v-else class="card-list">
                  <ProfileScenarioCard
                    v-for="(item, index) in pendingScenarios"
                    :key="item.id"
                    :index="index"
                    :title="displayName(item.name)"
                    :desc="item.desc || '查看方案详情并参与投票'"
                    :deadline="deadlineText(item)"
                    :urgent="item.countdown > 0 && item.countdown <= 1"
                    :agree-percent="agreePercent(item)"
                    :vote-summary="`${voteTotal(item)} 人参与 · ${item.agree} 赞 / ${item.disagree} 反对`"
                    :agree-width="agreePercent(item)"
                    :has-voted="item.hasVoted"
                    @open="openScenario(item)"
                    @vote="onVoteClick(item)"
                  />
                </div>
              </van-pull-refresh>
            </section>
          </van-tab>

          <van-tab title="历史投票" name="vote_history">
            <section class="content-section">
              <van-empty
                v-if="!historyVotes.length"
                image="search"
                description="暂无历史投票记录，快去参与吧！"
              />
              <div v-else class="card-list">
                <article
                  v-for="item in historyVotes"
                  :key="item.id"
                  class="history-card"
                  @click="openHistoryDetail(item)"
                >
                  <div class="history-head">
                    <h3 class="history-title">{{ displayName(item.name) }}</h3>
                    <span
                      class="history-status-tag"
                      :class="historyStatusClass(item.status)"
                    >
                      {{ historyStatusLabel(item.status) }}
                    </span>
                  </div>
                  <div class="history-body">
                    <div class="history-stat">
                      <span class="stat-label">最终支持率</span>
                      <span class="stat-value" :class="historyStatusClass(item.status)">
                        {{ item.total > 0 ? Math.round((item.agree / item.total) * 100) : 0 }}%
                      </span>
                    </div>
                    <p class="history-summary">
                      共有 {{ item.total }} 位市民参与了本次投票
                    </p>
                  </div>
                  <div class="history-foot">
                    <span class="history-date">{{ item.date || '日期待定' }}</span>
                    <span class="history-more">查看详情 <van-icon name="arrow" /></span>
                  </div>
                </article>
              </div>
            </section>
          </van-tab>

          <van-tab title="我的反馈" name="feedback">
            <section class="content-section">
              <div class="fb-filter-bar">
                <span
                  v-for="opt in [
                    { label: '全部', value: 'all' },
                    { label: '处理中', value: 'processing' },
                    { label: '已采纳', value: 'adopted' },
                    { label: '已驳回', value: 'rejected' },
                  ]"
                  :key="opt.value"
                  class="filter-tag"
                  :class="{ active: fbFilter === opt.value }"
                  @click="fbFilter = opt.value as any"
                >
                  {{ opt.label }}
                </span>
              </div>

              <van-pull-refresh v-model="fbRefreshing" @refresh="onFbRefresh">
                <van-skeleton v-if="fbLoading && !filteredFeedbacks.length" title :row="4" />
                <van-empty
                  v-else-if="!fbLoading && !filteredFeedbacks.length"
                  image="search"
                  description="还没有符合条件的反馈记录"
                >
                  <van-button
                    v-if="fbFilter === 'all'"
                    round
                    type="primary"
                    size="small"
                    @click="goFeedback"
                  >
                    填写第一条建议
                  </van-button>
                </van-empty>
                <div v-else class="card-list">
                  <ProfileFeedbackCard
                    v-for="item in filteredFeedbacks"
                    :key="item.id"
                    :type="item.type"
                    :status-label="item.statusLabel"
                    :status-class="statusClass(item.status)"
                    :content="item.content"
                    :address="item.address"
                    :image-url="item.imageUrl"
                    :show-adopt-tip="item.status === 'adopted'"
                    :time-text="formatTime(item.time || '')"
                    @click="openFeedbackDetail(item)"
                  />
                </div>
              </van-pull-refresh>
            </section>
          </van-tab>

          <van-tab title="即将开启" name="vote_upcoming">
            <section class="content-section">
              <van-skeleton
                v-if="upcomingLoading && !upcomingScenarios.length"
                title
                :row="3"
                class="upcoming-skeleton"
              />
              <div v-else-if="!upcomingScenarios.length" class="upcoming-empty">
                <div class="upcoming-empty-icon" aria-hidden="true">
                  <van-icon name="clock-o" />
                </div>
                <h3 class="upcoming-empty-title">改造方案筹备中</h3>
                <p class="upcoming-empty-desc">
                  下一轮城市改造计划正在筹备，公示开启后会在本页展示，并第一时间通知您参与。
                </p>
              </div>
              <van-pull-refresh
                v-else
                v-model="upcomingRefreshing"
                @refresh="onUpcomingRefresh"
              >
                <div class="card-list">
                  <article
                    v-for="item in upcomingScenarios"
                    :key="item.id"
                    class="upcoming-card"
                  >
                    <div class="upcoming-head">
                      <span class="upcoming-tag">预告</span>
                      <span class="upcoming-countdown">{{ upcomingCountdownText(item.waitDays) }}</span>
                    </div>
                    <h3 class="upcoming-title">{{ displayName(item.name) }}</h3>
                    <p class="upcoming-desc">{{ item.desc || '方案详情筹备中，敬请关注后续公示。' }}</p>
                    <div class="upcoming-foot">
                      <div class="upcoming-info">
                        <van-icon name="bell" /> 开启后将推送系统通知
                      </div>
                    </div>
                  </article>
                </div>
              </van-pull-refresh>
            </section>
          </van-tab>
        </van-tabs>
      </div>

      <section class="account-section">
        <div class="account-card">
          <button
            type="button"
            class="account-row"
            @click="router.push('/profile/settings')"
          >
            <span class="row-icon settings"><van-icon name="setting-o" /></span>
            <span class="row-text">
              <strong>个人设置</strong>
              <em>昵称、手机号、修改密码</em>
            </span>
            <van-icon name="arrow" class="row-arrow" />
          </button>
          <div class="account-divider" />
          <button type="button" class="account-row danger" @click="onLogout">
            <span class="row-icon danger"><van-icon name="warning-o" /></span>
            <span class="row-text">
              <strong>退出登录</strong>
            </span>
            <van-icon name="arrow" class="row-arrow" />
          </button>
        </div>
        <div class="footer-copyright">
          <p class="version-tip">城市数字孪生平台 · 市民端 H5</p>
          <p class="copyright-text">Copyright © 2026-2027 城市数字孪生实验室</p>
          <p class="copyright-text">All Rights Reserved. 版权所有</p>
        </div>
      </section>
    </div>



    <!-- 历史投票详情 Modal -->
    <van-dialog
      v-model:show="showHistoryDetail"
      :title="selectedHistory?.name"
      theme="round-button"
      confirm-button-text="知道了"
      confirm-button-color="#1989fa"
      close-on-click-overlay
    >
      <div v-if="selectedHistory" class="history-detail-modal">
        <div class="detail-stat-row">
          <div class="detail-stat-item">
            <span class="label">赞成票</span>
            <span class="value agree">{{ selectedHistory.agree }}</span>
          </div>
          <div class="detail-stat-item">
            <span class="label">反对票</span>
            <span class="value disagree">{{ selectedHistory.disagree }}</span>
          </div>
          <div class="detail-stat-item">
            <span class="label">总投票</span>
            <span class="value">{{ selectedHistory.total }}</span>
          </div>
        </div>
        <div v-if="selectedHistory.total > 0" class="detail-progress">
          <div class="progress-track">
            <div
              class="progress-fill agree"
              :style="{ width: (selectedHistory.agree / selectedHistory.total) * 100 + '%' }"
            />
            <div
              class="progress-fill disagree"
              :style="{ width: (selectedHistory.disagree / selectedHistory.total) * 100 + '%' }"
            />
          </div>
          <div class="progress-labels">
            <span>支持率 {{ Math.round((selectedHistory.agree / selectedHistory.total) * 100) }}%</span>
            <span>反对率 {{ Math.round((selectedHistory.disagree / selectedHistory.total) * 100) }}%</span>
          </div>
        </div>
        <div class="detail-result" :class="selectedHistory.status">
          <van-icon
            :name="
              selectedHistory.status === 'passed'
                ? 'passed'
                : selectedHistory.status === 'rejected'
                  ? 'close'
                  : selectedHistory.status === 'ongoing'
                    ? 'volume-o'
                    : 'clock-o'
            "
          />
          <span>
            {{
              selectedHistory.status === 'passed'
                ? '该方案最终结果为：已通过'
                : selectedHistory.status === 'rejected'
                  ? '该方案最终结果为：未通过'
                  : selectedHistory.status === 'ongoing'
                    ? '该方案仍在投票中，结果待公示'
                    : '该方案暂无投票结果'
            }}
          </span>
        </div>
      </div>
    </van-dialog>

    <!-- 反馈详情 Popup/Dialog -->
    <van-dialog
      v-model:show="showFeedbackDetail"
      :title="selectedFeedback?.title"
      theme="round-button"
      confirm-button-text="返回"
      confirm-button-color="#1989fa"
      close-on-click-overlay
    >
      <div v-if="selectedFeedback" class="feedback-detail-modal">
        <div class="detail-section">
          <div class="section-title">反馈内容</div>
          <div class="fb-content-box">
            <p class="content-text">{{ selectedFeedback.content }}</p>
            <div v-if="selectedFeedback.address" class="content-address">
              <van-icon name="location-o" /> {{ selectedFeedback.address }}
            </div>
            <div v-if="selectedFeedback.imageUrl" class="content-image">
              <van-image
                width="100%"
                height="120"
                fit="cover"
                radius="8"
                :src="resolveMediaUrl(selectedFeedback.imageUrl)"
              />
            </div>
          </div>
          <div class="content-time">提交于 {{ formatTime(selectedFeedback.time || '') }}</div>
        </div>

        <div class="detail-section">
          <div class="section-title">处理进度</div>
          <div class="reply-box" :class="selectedFeedback.status">
            <div class="reply-header">
              <span class="reply-tag">官方回复</span>
              <span class="reply-status">{{ selectedFeedback.statusLabel }}</span>
            </div>
            <p class="reply-text">
              {{ selectedFeedback.adminReply || '正在核实处理中，请耐心等待。' }}
            </p>
          </div>
        </div>
      </div>
    </van-dialog>


  </div>
</template>

<script setup lang="ts">
import { computed, onActivated, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { showConfirmDialog, showToast } from 'vant'
import { useUserStore } from '@/stores/user'
import { getCurrentUser } from '@/api/auth'
import { getMyFeedbacks, getUpcomingScenarios, getHistoryVotes, getScenarios } from '@/api'
import type { FeedbackListItemDto, ScenarioDto } from '@/api/types'
import { clearAuth, getUserInfo, setAuthInfo } from '@/utils/token'
import ProfileScenarioCard from '@/components/ProfileScenarioCard.vue'
import ProfileFeedbackCard from '@/components/ProfileFeedbackCard.vue'
import { resolveMediaUrl } from '@/utils/mediaUrl'
import { formatDateTimeShort } from '@/utils/feedbackDisplay'

const DEFAULT_AVATAR =
  'https://fastly.jsdelivr.net/npm/@vant/assets/cat.jpeg'

// 用户 Store
const userStore = useUserStore()

interface ScenarioItem {
  id: number
  name: string
  desc: string
  agree: number
  disagree: number
  countdown: number // 剩余天数
  hasVoted: boolean // 是否已投票
}

interface FeedbackItem {
  id: number
  title: string
  type: string
  status: 'processing' | 'adopted' | 'rejected'
  statusLabel: string
  content: string
  time?: string
  address?: string
  imageUrl?: string
  adminReply?: string
}

interface HistoryVoteItem {
  id: number
  name: string
  agree: number
  disagree: number
  total: number
  status: 'ongoing' | 'passed' | 'rejected' | 'pending'
  date: string
}

interface UpcomingScenarioItem {
  id: number
  name: string
  desc: string
  waitDays: number
}

const router = useRouter()
const avatarRaw = ref<string | null>(null)
const avatarVersion = ref(0)

const displayAvatar = computed(() => {
  if (!avatarRaw.value) return DEFAULT_AVATAR
  return resolveMediaUrl(avatarRaw.value, avatarVersion.value) || DEFAULT_AVATAR
})

// 从 store 获取用户数据
const nickname = computed(() => userStore.nickname)
const userId = computed(() => userStore.userId ?? '-')
const points = computed(() => userStore.points)
const ranking = computed(() => userStore.ranking)
const hasRank = computed(() => ranking.value > 0)
const rankText = computed(() =>
  hasRank.value ? `第 ${ranking.value} 名` : '暂未上榜'
)

const activeTab = ref<'vote_pending' | 'vote_history' | 'feedback' | 'vote_upcoming'>('vote_pending')
const scenarios = ref<ScenarioItem[]>([])
const myFeedbacks = ref<FeedbackItem[]>([])
const historyVotes = ref<HistoryVoteItem[]>([])
const upcomingScenarios = ref<UpcomingScenarioItem[]>([])

const showHistoryDetail = ref(false)
const selectedHistory = ref<HistoryVoteItem | null>(null)

const showFeedbackDetail = ref(false)
const selectedFeedback = ref<FeedbackItem | null>(null)
const fbFilter = ref<'all' | 'processing' | 'adopted' | 'rejected'>('all')

const filteredFeedbacks = computed(() => {
  if (fbFilter.value === 'all') return myFeedbacks.value
  return myFeedbacks.value.filter((item) => item.status === fbFilter.value)
})

const pendingScenarios = computed(() => scenarios.value.filter((item) => !item.hasVoted))

const resolveHistoryStatus = (
  item: ScenarioDto,
  agree: number,
  disagree: number,
  total: number
): HistoryVoteItem['status'] => {
  if (item.ongoing) return 'ongoing'
  if (total === 0) return 'pending'
  return agree > disagree ? 'passed' : 'rejected'
}

const historyStatusLabel = (status: HistoryVoteItem['status']) => {
  if (status === 'ongoing') return '投票进行中'
  if (status === 'passed') return '已通过'
  if (status === 'rejected') return '未通过'
  return '暂无结果'
}

const historyStatusClass = (status: HistoryVoteItem['status']) => {
  if (status === 'ongoing') return 'ongoing'
  if (status === 'passed') return 'passed'
  if (status === 'rejected') return 'rejected'
  return 'pending'
}

const onProfileTabChange = (name: string | number) => {
  if (name === 'vote_history') fetchHistoryVotes()
  if (name === 'vote_pending') fetchScenarios()
  if (name === 'vote_upcoming') fetchUpcomingScenarios()
}

const voteLoading = ref(false)
const upcomingLoading = ref(false)
const fbLoading = ref(false)
const voteRefreshing = ref(false)
const upcomingRefreshing = ref(false)
const fbRefreshing = ref(false)

/** 热议条优先用真实投票数据，避免写死人数造成不信任感 */
const hotspots = computed(() => {
  if (scenarios.value.length > 0) {
    return scenarios.value.slice(0, 3).map((item) => {
      const total = voteTotal(item)
      const text =
        total > 0
          ? `${displayName(item.name)}投票中，已有 ${total} 人参与`
          : `${displayName(item.name)}正在征集意见，欢迎参与`
      return { id: item.id, text, scenarioId: item.id }
    })
  }
  if (upcomingScenarios.value.length > 0) {
    return upcomingScenarios.value.slice(0, 2).map((item) => ({
      id: item.id,
      text:
        item.waitDays > 0
          ? `${displayName(item.name)}预计 ${item.waitDays} 天后开启`
          : `${displayName(item.name)}即将开启，敬请关注`,
      scenarioId: null as number | null,
    }))
  }
  return [
    {
      id: 0,
      text: '参与方案投票与建议反馈，一起共建更好城市',
      scenarioId: null as number | null,
    },
  ]
})

const onHotspotClick = (item: { scenarioId: number | null }) => {
  if (item.scenarioId) {
    router.push(`/scenario/${item.scenarioId}`)
    return
  }
  activeTab.value = scenarios.value.length ? 'vote_pending' : 'vote_upcoming'
}

const displayName = (name: string) => name.replace(/^【演示】\s*/, '')

const upcomingCountdownText = (days: number) => {
  if (days <= 0) return '开启日期待定'
  if (days === 1) return '预计明天开启'
  return `预计 ${days} 天后开启`
}

const voteTotal = (item: ScenarioItem) => item.agree + item.disagree

const agreePercent = (item: ScenarioItem) => {
  const total = voteTotal(item)
  if (total === 0) return 0
  return Math.round((item.agree / total) * 100)
}

/** 没有真实截止日时，不展示「倒计时 0 天」，避免误以为已过期 */
const deadlineText = (item: ScenarioItem) => {
  if (item.countdown <= 0) return '投票进行中'
  if (item.countdown === 1) return '今天截止'
  return `还剩 ${item.countdown} 天`
}

const statusClass = (status: string) => {
  if (status === 'adopted') return 'chip-success'
  if (status === 'rejected') return 'chip-closed'
  return 'chip-warning'
}

const formatTime = formatDateTimeShort

onMounted(() => {
  loadUserInfo()
  fetchUserStats()
  fetchScenarios()
  fetchFeedbacks()
  fetchHistoryVotes()
  fetchUpcomingScenarios()
})

onActivated(() => {
  loadUserInfo()
  fetchUserStats()
  fetchScenarios()
  fetchHistoryVotes()
  fetchUpcomingScenarios()
})

const loadUserInfo = async () => {
  const cached = getUserInfo()
  if (cached) {
    userStore.setUser({
      userId: cached.userId,
      nickname: cached.nickname,
    })
  }
  try {
    const res = await getCurrentUser()
    userStore.setUser({
      userId: res.id,
      nickname: res.nickname,
      avatar: res.avatarUrl,
    })
    avatarRaw.value = res.avatarUrl || null
    avatarVersion.value = Date.now()
    const token = localStorage.getItem('auth_token')
    if (token) setAuthInfo(token, res.id, res.nickname)
  } catch {
    /* 缓存 */
  }
}

const fetchUserStats = async () => {
  try {
    await userStore.fetchUserStats()
  } catch {
    /* 默认值 */
  }
}

const fetchHistoryVotes = async () => {
  try {
    const list = await getHistoryVotes()
    historyVotes.value = (list ?? []).map((item: ScenarioDto) => {
      const agree = item.agreeCount ?? 0
      const disagree = item.disagreeCount ?? 0
      const total = agree + disagree
      return {
        id: item.id,
        name: item.name,
        agree,
        disagree,
        total,
        status: resolveHistoryStatus(item, agree, disagree, total),
        date: item.date ?? '',
      }
    })
  } catch {
    historyVotes.value = []
    showToast('历史投票加载失败')
  }
}

const fetchUpcomingScenarios = async () => {
  upcomingLoading.value = true
  try {
    const list = await getUpcomingScenarios()
    upcomingScenarios.value = (list ?? []).map((item: ScenarioDto) => ({
      id: item.id,
      name: item.name,
      desc: item.description || '',
      waitDays: item.waitDays ?? 0,
    }))
  } catch {
    upcomingScenarios.value = []
    showToast('即将开启列表加载失败')
  } finally {
    upcomingLoading.value = false
  }
}

const fetchScenarios = async () => {
  voteLoading.value = true
  try {
    const list = await getScenarios()
    scenarios.value = (list ?? []).map((item: ScenarioDto) => {
      return {
        id: item.id,
        name: item.name,
        desc: item.description || '',
        agree: item.agreeCount || 0,
        disagree: item.disagreeCount || 0,
        countdown: item.waitDays && item.waitDays > 0 ? item.waitDays : 0,
        hasVoted: Boolean(item.hasVoted),
      }
    })
  } catch {
    scenarios.value = []
    showToast('方案列表加载失败')
  } finally {
    voteLoading.value = false
  }
}

const fetchFeedbacks = async () => {
  fbLoading.value = true
  try {
    const list = await getMyFeedbacks()
    myFeedbacks.value = (list ?? []).map((item: FeedbackListItemDto) => {
      const content = item.content?.trim() || ''
      return {
        id: item.id,
        title: content.length > 24 ? `${content.slice(0, 24)}…` : content || `${item.type}反馈`,
        type: item.type,
        status:
          item.status === 'adopted' || item.status === 'rejected' || item.status === 'processing'
            ? item.status
            : 'processing',
        statusLabel: item.statusLabel || '处理中',
        content: item.content,
        time: item.time,
        address: item.address,
        imageUrl: item.imageUrl,
        adminReply: item.adminReply,
      }
    })
  } catch {
    myFeedbacks.value = []
    showToast('反馈列表加载失败')
  } finally {
    fbLoading.value = false
  }
}

const onVoteRefresh = async () => {
  await fetchScenarios()
  await fetchHistoryVotes()
  await fetchUserStats()
  voteRefreshing.value = false
}

const onUpcomingRefresh = async () => {
  await fetchUpcomingScenarios()
  upcomingRefreshing.value = false
}

const onFbRefresh = async () => {
  await fetchFeedbacks()
  fbRefreshing.value = false
}

const openHistoryDetail = (item: HistoryVoteItem) => {
  selectedHistory.value = item
  showHistoryDetail.value = true
}

const openScenario = (item: ScenarioItem) => {
  router.push(`/scenario/${item.id}`)
}

const onVoteClick = async (item: ScenarioItem) => {
  try {
    await showConfirmDialog({
      title: '前往投票',
      message: `进入「${displayName(item.name)}」详情页进行投票，每人每方案仅可投一次。`,
      confirmButtonText: '前往',
      cancelButtonText: '取消',
    })
    openScenario(item)
  } catch {
    // 取消
  }
}

const openFeedbackDetail = (item: FeedbackItem) => {
  selectedFeedback.value = item
  showFeedbackDetail.value = true
}

const goFeedback = () => {
  router.push('/feedback')
}

const onLogout = async () => {
  try {
    await showConfirmDialog({
      title: '退出登录',
      message: '确定要退出当前账号吗？',
      confirmButtonColor: '#ee0a24',
    })
    clearAuth()
    showToast('已退出登录')
    router.replace('/login')
  } catch {
    /* 取消 */
  }
}
</script>

<style scoped>
.profile-page {
  height: 100%;
  background: #e8ecf2;
}

.page-scroll {
  height: 100%;
  overflow-y: auto;
  -webkit-overflow-scrolling: touch;
  padding-bottom: var(--app-tabbar-reserve);
}

.profile-header {
  position: relative;
  height: 128px;
  background: linear-gradient(155deg, #0a5fd4 0%, #1989fa 42%, #5eb3ff 100%);
  overflow: hidden;
  padding: 18px 16px;
}

.header-slogan {
  position: relative;
  z-index: 1;
  color: rgba(255, 255, 255, 0.95);
  font-size: 14px;
  font-weight: 600;
  letter-spacing: 0.3px;
}

.header-deco {
  position: absolute;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.1);
}

.header-deco.d1 {
  width: 180px;
  height: 180px;
  top: -70px;
  right: -50px;
}

.header-deco.d2 {
  width: 110px;
  height: 110px;
  bottom: -40px;
  left: -30px;
}

.user-card {
  margin: -52px 14px 0;
  position: relative;
  z-index: 2;
  background: #fff;
  border-radius: 18px;
  padding: 18px 16px 14px;
  box-shadow: 0 10px 32px rgba(15, 40, 90, 0.12);
}

.user-row {
  display: flex;
  gap: 14px;
  margin-bottom: 0;
}

.avatar-block {
  flex-shrink: 0;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 6px;
}

.avatar-ring {
  width: 72px;
  height: 72px;
  border-radius: 50%;
  padding: 3px;
  background: #f0f9f4;
  box-sizing: border-box;
  flex-shrink: 0;
  border: 1px solid rgba(25, 137, 250, 0.08);
}

.avatar-ring :deep(.van-image),
.avatar-ring :deep(.avatar-img) {
  display: block;
  width: 100% !important;
  height: 100% !important;
  border-radius: 50%;
  overflow: hidden;
}

.avatar-ring :deep(img) {
  border-radius: 50%;
  object-fit: cover;
}

.role-tag {
  font-size: 10px;
  color: #07c160;
  background: #e8f8ef;
  padding: 2px 8px;
  border-radius: 10px;
  font-weight: 600;
  white-space: nowrap;
}

.user-meta {
  flex: 1;
  min-width: 0;
  padding-top: 4px;
}

.name-row {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 4px;
}

.user-name {
  font-size: 20px;
  font-weight: 700;
  color: #1a1a1a;
  line-height: 1.25;
  margin: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.rank-badge {
  font-size: 11px;
  color: #fff;
  background: linear-gradient(90deg, #ff976a, #ed6a0c);
  padding: 2px 8px;
  border-radius: 20px;
  font-weight: 600;
  white-space: nowrap;
  box-shadow: 0 2px 6px rgba(237, 106, 12, 0.2);
}

.rank-badge.muted {
  color: #8a93a3;
  background: #f2f4f7;
  box-shadow: none;
  font-weight: 500;
}

.user-id {
  font-size: 12px;
  color: #969799;
  margin: 0 0 10px;
}

.user-stats {
  display: flex;
  align-items: center;
  gap: 16px;
}

.stat-item {
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.stat-item strong {
  font-size: 18px;
  font-weight: 700;
  color: #1989fa;
  line-height: 1;
}

.stat-item em {
  font-size: 11px;
  color: #969799;
  font-style: normal;
}

.stat-divider {
  width: 1px;
  height: 24px;
  background: #f2f3f5;
}

.hotspot-banner {
  margin: 12px 14px 0;
  padding: 0;
}

.banner-inner {
  background: linear-gradient(90deg, #f0f7ff 0%, #e6f1fe 100%);
  border-radius: 14px;
  height: 44px;
  display: flex;
  align-items: center;
  padding: 0 12px;
  border: 1px solid rgba(25, 137, 250, 0.12);
}

.banner-icon {
  flex-shrink: 0;
  font-size: 16px;
  color: #1989fa;
}

.hotspot-swipe {
  flex: 1;
  height: 100%;
  margin: 0 8px;
}

.swipe-item {
  display: flex;
  align-items: center;
  height: 100%;
}

.hotspot-text {
  font-size: 13px;
  color: #1989fa;
  font-weight: 500;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.nav-arrow {
  font-size: 14px;
  color: #1989fa;
  opacity: 0.7;
  flex-shrink: 0;
}

.tabs-container {
  margin: 16px 14px 0;
  border-radius: 20px;
  overflow: hidden;
  background: #fff;
  box-shadow: 0 10px 32px rgba(15, 40, 90, 0.08);
}

.tabs-container :deep(.van-tabs__wrap) {
  height: 52px;
  border-bottom: 1px solid #f2f3f5;
}

.tabs-container :deep(.van-tabs__nav) {
  background: #fff;
  padding: 0 8px;
}

.tabs-container :deep(.van-tab) {
  font-size: 14px;
  font-weight: 500;
  color: #646566;
}

.tabs-container :deep(.van-tab--active) {
  color: #1989fa;
  font-weight: 700;
}

.content-section {
  padding: 20px 14px;
  min-height: 300px;
}


.card-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
  padding-bottom: 8px;
}

.history-card {
  background: #fff;
  border-radius: 16px;
  padding: 16px;
  box-shadow: 0 2px 14px rgba(0, 0, 0, 0.05);
  border: 1px solid rgba(0, 0, 0, 0.02);
}

.history-head {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  margin-bottom: 12px;
  gap: 12px;
}

.history-title {
  flex: 1;
  font-size: 15px;
  font-weight: 600;
  color: #323233;
  line-height: 1.4;
  margin: 0;
}

.history-status-tag {
  flex-shrink: 0;
  font-size: 11px;
  padding: 2px 8px;
  border-radius: 6px;
  font-weight: 600;
}

.history-status-tag.passed {
  background: #e8f8ef;
  color: #07c160;
}

.history-status-tag.rejected {
  background: #f2f3f5;
  color: #969799;
}

.history-status-tag.pending {
  background: #fff7e6;
  color: #fa8c16;
}

.history-status-tag.ongoing {
  background: rgba(25, 137, 250, 0.1);
  color: #1989fa;
}

.history-body {
  margin-bottom: 12px;
}

.history-stat {
  display: flex;
  align-items: baseline;
  gap: 8px;
  margin-bottom: 4px;
}

.stat-label {
  font-size: 12px;
  color: #969799;
}

.stat-value {
  font-size: 18px;
  font-weight: 700;
}

.stat-value.passed {
  color: #07c160;
}

.stat-value.rejected {
  color: #faab0c;
}

.stat-value.pending {
  color: #fa8c16;
}

.stat-value.ongoing {
  color: #1989fa;
}

.history-summary {
  font-size: 12px;
  color: #646566;
  margin: 0;
}

.history-foot {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding-top: 10px;
  border-top: 1px solid #f2f3f5;
}

.history-date {
  font-size: 11px;
  color: #c8c9cc;
}

.history-more {
  font-size: 12px;
  color: #1989fa;
  display: flex;
  align-items: center;
  gap: 2px;
}

.history-detail-modal {
  padding: 20px 24px 10px;
}

.detail-stat-row {
  display: flex;
  justify-content: space-between;
  margin-bottom: 24px;
}

.detail-stat-item {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 6px;
}

.detail-stat-item .label {
  font-size: 12px;
  color: #969799;
}

.detail-stat-item .value {
  font-size: 18px;
  font-weight: 700;
  color: #323233;
}

.detail-stat-item .value.agree {
  color: #07c160;
}

.detail-stat-item .value.disagree {
  color: #ee0a24;
}

.detail-progress {
  margin-bottom: 24px;
}

.detail-progress .progress-track {
  display: flex;
  height: 12px;
  background: #f2f3f5;
  border-radius: 6px;
  overflow: hidden;
  margin-bottom: 8px;
}

.detail-progress .progress-fill.agree {
  background: #07c160;
}

.detail-progress .progress-fill.disagree {
  background: #ee0a24;
}

.detail-progress .progress-labels {
  display: flex;
  justify-content: space-between;
  font-size: 12px;
  color: #646566;
}

.detail-result {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  padding: 12px;
  border-radius: 10px;
  font-size: 14px;
  font-weight: 600;
}

.detail-result.passed {
  background: #e8f8ef;
  color: #07c160;
}

.detail-result.rejected {
  background: #fef0f0;
  color: #ee0a24;
}

.detail-result.pending {
  background: #fff7e6;
  color: #fa8c16;
}


.upcoming-card {
  background: #fff;
  border-radius: 16px;
  padding: 16px 16px 16px 20px;
  box-shadow: 0 2px 14px rgba(0, 0, 0, 0.05);
  border: 1px solid rgba(25, 137, 250, 0.08);
  position: relative;
  overflow: hidden;
}

.upcoming-card::before {
  content: '';
  position: absolute;
  top: 0;
  left: 0;
  width: 4px;
  height: 100%;
  background: linear-gradient(to bottom, #1989fa, #69b9ff);
}

.upcoming-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 10px;
}

.upcoming-tag {
  font-size: 11px;
  font-weight: 600;
  color: #1989fa;
  background: #ecf5ff;
  padding: 2px 8px;
  border-radius: 4px;
}

.upcoming-countdown {
  font-size: 12px;
  color: #ed6a0c;
  font-weight: 600;
}

.upcoming-title {
  font-size: 16px;
  font-weight: 700;
  color: #323233;
  margin: 0 0 8px;
}

.upcoming-desc {
  font-size: 13px;
  color: #969799;
  line-height: 1.6;
  margin: 0 0 16px;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.upcoming-foot {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding-top: 12px;
  border-top: 1px solid #f2f3f5;
}

.upcoming-info {
  font-size: 11px;
  color: #969799;
  display: flex;
  align-items: center;
  gap: 4px;
}

.upcoming-empty {
  margin: 8px 0 4px;
  padding: 28px 20px 32px;
  text-align: center;
  background: #fff;
  border-radius: 16px;
  border: 1px dashed #ebedf0;
}

.upcoming-empty-icon {
  width: 72px;
  height: 72px;
  margin: 0 auto 16px;
  border-radius: 50%;
  background: linear-gradient(145deg, #f0f7ff 0%, #e8f3ff 100%);
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 36px;
  color: #1989fa;
}

.upcoming-empty-title {
  margin: 0 0 8px;
  font-size: 16px;
  font-weight: 600;
  color: #323233;
}

.upcoming-empty-desc {
  margin: 0;
  font-size: 13px;
  line-height: 1.6;
  color: #969799;
  max-width: 280px;
  margin-inline: auto;
}

.upcoming-skeleton {
  padding: 8px 0;
}

.fb-filter-bar {
  display: flex;
  gap: 12px;
  margin-bottom: 16px;
  padding-bottom: 4px;
  overflow-x: auto;
}

.filter-tag {
  flex-shrink: 0;
  font-size: 13px;
  padding: 6px 14px;
  background: #f5f7fa;
  color: #646566;
  border-radius: 16px;
  transition: all 0.2s;
}

.filter-tag.active {
  background: #1989fa;
  color: #fff;
  font-weight: 600;
  box-shadow: 0 4px 10px rgba(25, 137, 250, 0.2);
}

.feedback-detail-modal {
  padding: 20px 24px;
}

.detail-section {
  margin-bottom: 24px;
}

.detail-section:last-child {
  margin-bottom: 10px;
}

.section-title {
  font-size: 13px;
  color: #969799;
  margin-bottom: 12px;
  font-weight: 500;
}

.fb-content-box {
  background: #f7f8fa;
  padding: 14px;
  border-radius: 12px;
}

.content-text {
  font-size: 15px;
  color: #323233;
  line-height: 1.6;
  margin: 0 0 10px;
}

.content-address {
  font-size: 12px;
  color: #969799;
  margin-bottom: 10px;
}

.content-time {
  font-size: 11px;
  color: #c8c9cc;
  text-align: right;
  margin-top: 8px;
}

.reply-box {
  background: #fffbe6;
  border: 1px solid #ffe58f;
  padding: 16px;
  border-radius: 12px;
}

.reply-box.adopted {
  background: #f6ffed;
  border-color: #b7eb8f;
}

.reply-box.rejected {
  background: #f5f5f5;
  border-color: #d9d9d9;
}

.reply-header {
  display: flex;
  justify-content: space-between;
  margin-bottom: 10px;
}

.reply-tag {
  font-size: 12px;
  font-weight: 600;
  color: #323233;
}

.reply-status {
  font-size: 11px;
  font-weight: 600;
}

.adopted .reply-status { color: #52c41a; }
.rejected .reply-status { color: #969799; }
.processing .reply-status { color: #faad14; }

.reply-text {
  font-size: 14px;
  color: #4b5563;
  line-height: 1.6;
  margin: 0;
}

.account-section {
  margin: 20px 14px 8px;
}

.account-card {
  background: #fff;
  border-radius: 14px;
  overflow: hidden;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.04);
}

.account-row {
  width: 100%;
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 14px 16px;
  border: none;
  background: #fff;
  font-size: 15px;
  color: #323233;
  text-align: left;
}

.account-row.danger {
  color: #ee0a24;
}

.account-row.danger .row-text strong {
  color: #ee0a24;
}

.account-divider {
  height: 1px;
  margin: 0 16px;
  background: #f2f3f5;
}

.row-icon {
  flex-shrink: 0;
  width: 32px;
  height: 32px;
  border-radius: 10px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 18px;
}

.row-icon.settings {
  background: #ecf5ff;
  color: #1989fa;
}

.row-icon.danger {
  background: #fff1f0;
  color: #ee0a24;
}

.row-text {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.row-text strong {
  font-size: 15px;
  font-weight: 600;
  color: #323233;
}

.row-text em {
  font-size: 12px;
  font-style: normal;
  color: #969799;
}

.account-row .row-arrow {
  flex-shrink: 0;
  color: #c8c9cc;
  font-size: 14px;
}

.account-row:active {
  background: #f7f8fa;
}

.account-row.danger:active {
  background: #fff5f5;
}

.version-tip {
  text-align: center;
  font-size: 11px;
  color: #c8c9cc;
  margin: 0;
}

.footer-copyright {
  margin-top: 14px;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 4px;
}

.copyright-text {
  font-size: 10px;
  color: #d1d3d6;
  margin: 0;
}

.content-section :deep(.van-empty) {
  padding: 36px 0;
}

.content-section :deep(.van-skeleton) {
  padding: 16px 0;
}

:deep(.action-bold) {
  font-weight: 700 !important;
}

:deep(.van-action-sheet__cancel) {
  color: #999 !important;
  font-size: 14px;
  position: relative;
  background-color: #f7f8fa;
}
</style>
