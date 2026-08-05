<template>
  <AuthShell
    :title="greetingTitle"
    :subtitle="greetingSubtitle"
    :notice="redirectNotice"
  >
    <van-form @submit="onSubmit" class="auth-form">
      <div class="auth-field-block">
        <label class="auth-field-label" for="login-username">账号</label>
        <van-field
          id="login-username"
          v-model="form.username"
          name="username"
          class="auth-field"
          placeholder="请输入用户名"
          autocomplete="username"
          clearable
          :border="false"
          :rules="[{ required: true, message: '请填写账号后再登录' }]"
        >
          <template #left-icon>
            <div class="field-icon"><van-icon name="user-o" /></div>
          </template>
        </van-field>
      </div>

      <div class="auth-field-block">
        <label class="auth-field-label" for="login-password">密码</label>
        <van-field
          ref="passwordFieldRef"
          id="login-password"
          v-model="form.password"
          :type="showPassword ? 'text' : 'password'"
          name="password"
          class="auth-field"
          placeholder="请输入密码"
          autocomplete="current-password"
          :border="false"
          :rules="[{ required: true, message: '请填写密码后再登录' }]"
        >
          <template #left-icon>
            <div class="field-icon"><van-icon name="lock" /></div>
          </template>
          <template #right-icon>
            <van-icon
              :name="showPassword ? 'eye-o' : 'closed-eye'"
              class="field-action"
              role="button"
              :aria-label="showPassword ? '隐藏密码' : '显示密码'"
              @click="showPassword = !showPassword"
            />
          </template>
        </van-field>
      </div>

      <van-button
        block
        type="primary"
        native-type="submit"
        class="auth-submit-btn"
        :class="canSubmit ? 'is-ready' : 'is-dim'"
        :loading="loading"
        loading-text="正在登录…"
      >
        登录
      </van-button>
    </van-form>

    <template #footer>
      还没有账号？
      <router-link to="/register" class="auth-link">免费注册</router-link>
    </template>
  </AuthShell>
</template>

<script setup lang="ts">
import { computed, nextTick, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { showToast } from 'vant'
import AuthShell from '@/components/AuthShell.vue'
import { login } from '@/api/auth'
import { setAuthInfo } from '@/utils/token'

const LAST_USERNAME_KEY = 'h5_last_username'

const route = useRoute()
const router = useRouter()
const loading = ref(false)
const showPassword = ref(false)
const form = ref({ username: '', password: '' })
const passwordFieldRef = ref<{ focus?: () => void } | null>(null)

const canSubmit = computed(
  () => form.value.username.trim().length > 0 && form.value.password.length > 0
)

const hasRedirect = computed(() => Boolean(route.query.redirect))

/** 有跳转来源时用情境标题；日常访问用欢迎语。说明只留一处，避免重复说教 */
const greetingTitle = computed(() =>
  hasRedirect.value ? '先登录一下' : '欢迎回来'
)

const greetingSubtitle = computed(() =>
  hasRedirect.value ? '' : '登录后，一起看看身边的城市变化'
)

const redirectNotice = computed(() =>
  hasRedirect.value ? '登录后会自动回到刚才的页面' : ''
)

onMounted(() => {
  const fromRegister = typeof route.query.username === 'string' ? route.query.username : ''
  const remembered = localStorage.getItem(LAST_USERNAME_KEY) || ''
  form.value.username = fromRegister || remembered

  if (form.value.username) {
    nextTick(() => {
      passwordFieldRef.value?.focus?.()
    })
  }
})

const onSubmit = async () => {
  loading.value = true
  try {
    const username = form.value.username.trim()
    const res = await login({
      username,
      password: form.value.password,
    })
    setAuthInfo(res.token, res.id, res.nickname)
    try {
      localStorage.setItem(LAST_USERNAME_KEY, username)
      localStorage.removeItem('ai_chat_v1')
    } catch {
      /* ignore */
    }
    showToast(`欢迎回来，${res.nickname}`)
    router.replace((route.query.redirect as string) || '/')
  } catch {
    /* interceptor */
  } finally {
    loading.value = false
  }
}
</script>
