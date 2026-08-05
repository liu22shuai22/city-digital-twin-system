<template>
  <AuthShell
    title="加入市民参与"
    subtitle="大约 1 分钟即可完成，之后就能提建议、参与投票"
  >
    <van-form @submit="onSubmit" class="auth-form">
      <div class="auth-field-block">
        <label class="auth-field-label" for="reg-username">用户名</label>
        <van-field
          id="reg-username"
          v-model="form.username"
          name="username"
          class="auth-field"
          placeholder="用于登录，3～50 个字符"
          autocomplete="username"
          clearable
          :border="false"
          :rules="[
            { required: true, message: '请填写用户名' },
            { pattern: /^.{3,50}$/, message: '用户名需要 3～50 个字符' },
          ]"
        >
          <template #left-icon>
            <div class="field-icon"><van-icon name="contact" /></div>
          </template>
        </van-field>
      </div>

      <div class="auth-field-block">
        <label class="auth-field-label" for="reg-nickname">昵称</label>
        <van-field
          id="reg-nickname"
          v-model="form.nickname"
          name="nickname"
          class="auth-field"
          placeholder="大家会看到的名字"
          autocomplete="nickname"
          clearable
          :border="false"
          :rules="[{ required: true, message: '请填写昵称' }]"
        >
          <template #left-icon>
            <div class="field-icon"><van-icon name="smile-o" /></div>
          </template>
        </van-field>
        <p class="auth-field-hint">建议用亲切好记的称呼，不必用真实姓名</p>
      </div>

      <p class="auth-section-label">设置密码</p>

      <div class="auth-field-block">
        <label class="auth-field-label" for="reg-password">密码</label>
        <van-field
          id="reg-password"
          v-model="form.password"
          :type="showPassword ? 'text' : 'password'"
          name="password"
          class="auth-field"
          placeholder="至少 6 位即可"
          autocomplete="new-password"
          :border="false"
          :rules="[
            { required: true, message: '请设置密码' },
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
              role="button"
              :aria-label="showPassword ? '隐藏密码' : '显示密码'"
              @click="showPassword = !showPassword"
            />
          </template>
        </van-field>
        <p
          v-if="form.password.length > 0"
          class="auth-field-hint"
          :class="form.password.length >= 6 ? 'is-ok' : 'is-warn'"
        >
          {{ form.password.length >= 6 ? '密码长度已满足要求' : `再输入 ${6 - form.password.length} 位即可` }}
        </p>
      </div>

      <div class="auth-field-block">
        <label class="auth-field-label" for="reg-confirm">确认密码</label>
        <van-field
          id="reg-confirm"
          v-model="form.confirmPassword"
          :type="showConfirmPassword ? 'text' : 'password'"
          name="confirmPassword"
          class="auth-field"
          placeholder="再输入一次，避免输错"
          autocomplete="new-password"
          :border="false"
          :rules="[
            { required: true, message: '请再输入一次密码' },
            { validator: validateConfirmPassword, message: '两次密码不一致，请再检查一下' },
          ]"
        >
          <template #left-icon>
            <div class="field-icon"><van-icon name="shield-o" /></div>
          </template>
          <template #right-icon>
            <van-icon
              :name="showConfirmPassword ? 'eye-o' : 'closed-eye'"
              class="field-action"
              role="button"
              :aria-label="showConfirmPassword ? '隐藏密码' : '显示密码'"
              @click="showConfirmPassword = !showConfirmPassword"
            />
          </template>
        </van-field>
        <p
          v-if="form.confirmPassword.length > 0"
          class="auth-field-hint"
          :class="passwordsMatch ? 'is-ok' : 'is-warn'"
        >
          {{ passwordsMatch ? '两次密码一致' : '两次密码还不一致' }}
        </p>
      </div>

      <van-button
        block
        type="primary"
        native-type="submit"
        class="auth-submit-btn"
        :class="canSubmit ? 'is-ready' : 'is-dim'"
        :loading="loading"
        loading-text="正在创建账号…"
      >
        完成注册
      </van-button>

      <p class="auth-form-tip">注册即表示你同意将信息用于公众参与相关服务</p>
    </van-form>

    <template #footer>
      已有账号？
      <router-link to="/login" class="auth-link">直接登录</router-link>
    </template>
  </AuthShell>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue'
import { useRouter } from 'vue-router'
import { showToast } from 'vant'
import AuthShell from '@/components/AuthShell.vue'
import { register } from '@/api/auth'

const LAST_USERNAME_KEY = 'h5_last_username'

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

const passwordsMatch = computed(
  () =>
    form.value.confirmPassword.length > 0 &&
    form.value.confirmPassword === form.value.password
)

const canSubmit = computed(
  () =>
    form.value.username.trim().length >= 3 &&
    form.value.nickname.trim().length > 0 &&
    form.value.password.length >= 6 &&
    passwordsMatch.value
)

const validateConfirmPassword = (val: string) => val === form.value.password

const onSubmit = async () => {
  loading.value = true
  try {
    const username = form.value.username.trim()
    await register({
      username,
      nickname: form.value.nickname.trim(),
      password: form.value.password,
    })
    try {
      localStorage.setItem(LAST_USERNAME_KEY, username)
    } catch {
      /* ignore */
    }
    showToast('注册成功，请登录')
    router.replace({ path: '/login', query: { username } })
  } catch {
    /* interceptor */
  } finally {
    loading.value = false
  }
}
</script>
