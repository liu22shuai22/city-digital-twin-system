import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import { getUserStats, getScenarios, getMyFeedbacks, getUserProfile } from '@/api'
import type { ScenarioDto, FeedbackListItemDto, UserProfileDto } from '@/api/types'

export const useUserStore = defineStore('user', () => {
  const userId = ref<number | null>(null)
  const nickname = ref<string>('')
  const avatar = ref<string>('')
  const points = ref<number>(0)
  const ranking = ref<number>(0)
  const phone = ref<string>('')
  const joinTime = ref<string>('')

  const scenarios = ref<ScenarioDto[]>([])
  const scenariosLoaded = ref(false)
  const votedScenarioIds = ref<Set<number>>(new Set())

  const myFeedbacks = ref<FeedbackListItemDto[]>([])
  const feedbacksLoaded = ref(false)

  const profile = ref<UserProfileDto | null>(null)
  const profileLoaded = ref(false)

  const isLoggedIn = computed(() => !!userId.value)

  const voteStats = computed(() => ({
    total: scenarios.value.length,
    voted: votedScenarioIds.value.size,
    pending: scenarios.value.length - votedScenarioIds.value.size,
  }))

  const setUser = (user: {
    userId: number
    nickname: string
    avatar?: string
    points?: number
    ranking?: number
    phone?: string
    joinTime?: string
  }) => {
    userId.value = user.userId
    nickname.value = user.nickname
    avatar.value = user.avatar || ''
    points.value = user.points || 0
    ranking.value = user.ranking || 0
    phone.value = user.phone || ''
    joinTime.value = user.joinTime || ''
  }

  const clearUser = () => {
    userId.value = null
    nickname.value = ''
    avatar.value = ''
    points.value = 0
    ranking.value = 0
    phone.value = ''
    joinTime.value = ''
    scenarios.value = []
    scenariosLoaded.value = false
    votedScenarioIds.value.clear()
    myFeedbacks.value = []
    feedbacksLoaded.value = false
    profile.value = null
    profileLoaded.value = false
  }

  const updatePoints = (delta: number) => {
    points.value = Math.max(0, points.value + delta)
  }

  const updateRanking = (rank: number) => {
    ranking.value = rank
  }

  const setVoted = (scenarioId: number) => {
    votedScenarioIds.value.add(scenarioId)
  }

  const hasVoted = (scenarioId: number) => {
    return votedScenarioIds.value.has(scenarioId)
  }

  const fetchUserStats = async () => {
    try {
      const stats = await getUserStats()
      points.value = stats.points || 0
      ranking.value = stats.ranking || 0
    } catch {
      // ignore
    }
  }

  const fetchScenarios = async (force = false) => {
    if (scenariosLoaded.value && !force) return
    try {
      const list = await getScenarios()
      scenarios.value = list ?? []
      scenariosLoaded.value = true
    } catch {
      scenarios.value = []
    }
  }

  const fetchMyFeedbacks = async (force = false) => {
    if (feedbacksLoaded.value && !force) return
    try {
      const list = await getMyFeedbacks()
      myFeedbacks.value = list ?? []
      feedbacksLoaded.value = true
    } catch {
      myFeedbacks.value = []
    }
  }

  const fetchProfile = async (force = false) => {
    if (profileLoaded.value && !force) return
    try {
      const data = await getUserProfile()
      profile.value = data
      profileLoaded.value = true
      if (data) {
        nickname.value = data.nickname || nickname.value
        avatar.value = data.avatar || avatar.value
        phone.value = data.phone || phone.value
        joinTime.value = data.joinTime || joinTime.value
      }
    } catch {
      profile.value = null
    }
  }

  return {
    userId,
    nickname,
    avatar,
    points,
    ranking,
    phone,
    joinTime,
    scenarios,
    scenariosLoaded,
    votedScenarioIds,
    myFeedbacks,
    feedbacksLoaded,
    profile,
    profileLoaded,
    isLoggedIn,
    voteStats,
    setUser,
    clearUser,
    updatePoints,
    updateRanking,
    setVoted,
    hasVoted,
    fetchUserStats,
    fetchScenarios,
    fetchMyFeedbacks,
    fetchProfile,
  }
})