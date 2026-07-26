<template>
  <AuthShell
    title="创建账号"
    subtitle="注册成为市民用户，为城市更新献言献策"
    :show-tags="true"
    :tags="['免费注册', '参与投票', '提交反馈']"
  >
    <van-form @submit="onSubmit" class="auth-form">
      <div class="auth-field-group">
        <van-field
          v-model="form.username"
          name="username"
          class="auth-field"
          placeholder="用户名（3-50 个字符）"
          autocomplete="username"
          clearable
          :border="false"
          :rules="[
            { required: true, message: '请输入用户名' },
            { pattern: /^.{3,50}$/, message: '用户名为 3-50 个字符' },
          ]"
        >
          <template #left-icon>
            <div class="field-icon"><van-icon name="contact" /></div>
          </template>
        </van-field>

        <van-field
          v-model="form.nickname"
          name="nickname"
          class="auth-field"
          placeholder="昵称（平台显示名称）"
          autocomplete="nickname"
          clearable
          :border="false"
          :rules="[{ required: true, message: '请输入昵称' }]"
        >
          <template #left-icon>
            <div class="field-icon"><van-icon name="smile-o" /></div>
          </template>
        </van-field>
      </div>

      <p class="auth-section-label">设置密码</p>

      <div class="auth-field-group">
        <van-field
          v-model="form.password"
          :type="showPassword ? 'text' : 'password'"
          name="password"
          class="auth-field"
          placeholder="密码（至少 6 位）"
          autocomplete="new-password"
          :border="false"
          :rules="[
            { required: true, message: '请输入密码' },
            { pattern: /^.{6,100}$/, message: '密码至少 6 位' },
          ]"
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

        <van-field
          v-model="form.confirmPassword"
          :type="showConfirmPassword ? 'text' : 'password'"
          name="confirmPassword"
          class="auth-field"
          placeholder="再次输入密码"
          autocomplete="new-password"
          :border="false"
          :rules="[
            { required: true, message: '请确认密码' },
            { validator: validateConfirmPassword, message: '两次密码不一致' },
          ]"
        >
          <template #left-icon>
            <div class="field-icon"><van-icon name="shield-o" /></div>
          </template>
          <template #right-icon>
            <van-icon
              :name="showConfirmPassword ? 'eye-o' : 'closed-eye'"
              class="field-action"
              @click="showConfirmPassword = !showConfirmPassword"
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
        loading-text="注册中..."
      >
        完成注册
      </van-button>
    </van-form>

    <template #footer>
      已有账号？<router-link to="/login" class="auth-link">返回登录</router-link>
    </template>
  </AuthShell>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { showToast } from 'vant'
import AuthShell from '@/components/AuthShell.vue'
import { register } from '@/api/auth'

const router = useRouter()
const loading = ref(false)
const showPassword = ref(false)
const showConfirmPassword = ref(false)
const form = ref({
  username: '',
  nickname: '',
  password: '',
  confirmPassword: '',
})

const validateConfirmPassword = (val: string) => val === form.value.password

const onSubmit = async () => {
  loading.value = true
  try {
    await register({
      username: form.value.username.trim(),
      nickname: form.value.nickname.trim(),
      password: form.value.password,
    })
    showToast('注册成功')
    router.replace('/login')
  } catch {
    /* interceptor */
  } finally {
    loading.value = false
  }
}
</script>
