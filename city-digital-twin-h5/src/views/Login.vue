<template>
  <AuthShell
    title="欢迎回来"
    subtitle="登录后即可探索周边活力、参与城市共建"
    :show-tags="true"
  >
    <van-form @submit="onSubmit" class="auth-form">
      <div class="auth-field-group">
        <van-field
          v-model="form.username"
          name="username"
          class="auth-field"
          placeholder="手机号或用户名"
          autocomplete="username"
          clearable
          :border="false"
          :rules="[{ required: true, message: '请输入账号' }]"
        >
          <template #left-icon>
            <div class="field-icon"><van-icon name="user-o" /></div>
          </template>
        </van-field>

        <van-field
          v-model="form.password"
          :type="showPassword ? 'text' : 'password'"
          name="password"
          class="auth-field"
          placeholder="请输入登录密码"
          autocomplete="current-password"
          :border="false"
          :rules="[{ required: true, message: '请输入密码' }]"
        >
          <template #left-icon>
            <div class="field-icon"><van-icon name="lock" /></div>
          </template>
          <template #right-icon>
            <van-icon
              :name="showPassword ? 'eye-o' : 'closed-eye'"
              class="field-action"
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
        :loading="loading"
        loading-text="登录中..."
      >
        登录
      </van-button>

      <p class="auth-form-tip">安全登录 · 数据仅用于公众参与服务</p>
    </van-form>

    <template #footer>
      还没有账号？<router-link to="/register" class="auth-link">立即注册</router-link>
    </template>
  </AuthShell>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { showToast } from 'vant'
import AuthShell from '@/components/AuthShell.vue'
import { login } from '@/api/auth'
import { setAuthInfo } from '@/utils/token'

const route = useRoute()
const router = useRouter()
const loading = ref(false)
const showPassword = ref(false)
const form = ref({ username: '', password: '' })

const onSubmit = async () => {
  loading.value = true
  try {
    const res = await login({
      username: form.value.username.trim(),
      password: form.value.password,
    })
    setAuthInfo(res.token, res.id, res.nickname)
    try {
      localStorage.removeItem('ai_chat_v1')
    } catch {
      /* ignore */
    }
    showToast('登录成功')
    router.replace((route.query.redirect as string) || '/')
  } catch {
    /* interceptor */
  } finally {
    loading.value = false
  }
}
</script>
