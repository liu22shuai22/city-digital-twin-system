import { computed } from 'vue'
import { useUserStore } from '@/stores/user'

export const useUser = () => {
  const userStore = useUserStore()

  const isLoggedIn = computed(() => userStore.isLoggedIn)
  const userId = computed(() => userStore.userId)
  const nickname = computed(() => userStore.nickname)
  const avatar = computed(() => userStore.avatar)
  const points = computed(() => userStore.points)
  const ranking = computed(() => userStore.ranking)

  const stats = computed(() => ({
    points: userStore.points,
    ranking: userStore.ranking,
    totalScenarios: userStore.scenarios.length,
    votedScenarios: userStore.voteStats.voted,
    pendingScenarios: userStore.voteStats.pending,
    feedbackCount: userStore.myFeedbacks.length,
  }))

  const login = (user: {
    userId: number
    nickname: string
    avatar?: string
    points?: number
    ranking?: number
  }) => {
    userStore.setUser(user)
  }

  const logout = () => {
    userStore.clearUser()
  }

  const refreshStats = async () => {
    await userStore.fetchUserStats()
  }

  const refreshScenarios = async () => {
    await userStore.fetchScenarios(true)
  }

  const refreshFeedbacks = async () => {
    await userStore.fetchMyFeedbacks(true)
  }

  const voteScenario = (scenarioId: number) => {
    userStore.setVoted(scenarioId)
    userStore.updatePoints(10)
  }

  return {
    userId,
    nickname,
    avatar,
    points,
    ranking,
    isLoggedIn,
    stats,
    login,
    logout,
    refreshStats,
    refreshScenarios,
    refreshFeedbacks,
    voteScenario,
    hasVoted: (id: number) => userStore.hasVoted(id),
    scenarios: computed(() => userStore.scenarios),
    feedbacks: computed(() => userStore.myFeedbacks),
    userStore,
  }
}