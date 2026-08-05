import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import { getUserStats } from '@/api'

export const useUserStore = defineStore('user', () => {
  const userId = ref<number | null>(null)
  const nickname = ref<string>('')
  const avatar = ref<string>('')
  const points = ref<number>(0)
  const ranking = ref<number>(0)
  const phone = ref<string>('')
  const joinTime = ref<string>('')

  /** 本会话内已投票的方案（跨页同步用，不全量缓存方案列表） */
  const votedScenarioIds = ref<Set<number>>(new Set())

  const isLoggedIn = computed(() => !!userId.value)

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
    votedScenarioIds.value.clear()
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

  return {
    userId,
    nickname,
    avatar,
    points,
    ranking,
    phone,
    joinTime,
    votedScenarioIds,
    isLoggedIn,
    setUser,
    clearUser,
    setVoted,
    hasVoted,
    fetchUserStats,
  }
})
