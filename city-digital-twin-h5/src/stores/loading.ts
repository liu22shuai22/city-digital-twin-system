import { defineStore } from 'pinia'
import { ref, computed } from 'vue'

interface LoadingTask {
  id: string
  message: string
  startTime: number
}

export const useLoadingStore = defineStore('loading', () => {
  const tasks = ref<LoadingTask[]>([])
  const globalLoading = ref(false)
  const loadingMessage = ref('')

  const isLoading = computed(() => tasks.value.length > 0 || globalLoading.value)

  const activeTaskCount = computed(() => tasks.value.length)

  const addTask = (id: string, message = '加载中...') => {
    const existing = tasks.value.find((t) => t.id === id)
    if (!existing) {
      tasks.value.push({ id, message, startTime: Date.now() })
    }
  }

  const removeTask = (id: string) => {
    const index = tasks.value.findIndex((t) => t.id === id)
    if (index > -1) {
      tasks.value.splice(index, 1)
    }
  }

  const clearAll = () => {
    tasks.value = []
    globalLoading.value = false
    loadingMessage.value = ''
  }

  const setGlobalLoading = (loading: boolean, message = '') => {
    globalLoading.value = loading
    loadingMessage.value = message
  }

  const wrapLoading = async <T>(
    taskId: string,
    fn: () => Promise<T>,
    message = '加载中...'
  ): Promise<T> => {
    addTask(taskId, message)
    try {
      return await fn()
    } finally {
      removeTask(taskId)
    }
  }

  return {
    tasks,
    globalLoading,
    loadingMessage,
    isLoading,
    activeTaskCount,
    addTask,
    removeTask,
    clearAll,
    setGlobalLoading,
    wrapLoading,
  }
})