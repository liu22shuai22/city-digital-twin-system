<template>
  <div class="settings-page">
    <van-nav-bar
      title="个人设置"
      left-arrow
      fixed
      placeholder
      safe-area-inset-top
      @click-left="onBack"
    >
      <template #right>
        <button
          v-show="profileDirty"
          type="button"
          class="nav-save"
          :disabled="savingProfile"
          @click="saveProfile"
        >
          {{ savingProfile ? '保存中' : '保存' }}
        </button>
      </template>
    </van-nav-bar>

    <div class="page-body">
      <van-skeleton v-if="loading" avatar :row="3" class="hero-skeleton" />

      <header v-else class="profile-hero">
        <label class="hero-avatar-btn" :class="{ uploading: uploadingAvatar }">
          <input
            type="file"
            accept="image/*"
            class="avatar-input"
            :disabled="uploadingAvatar"
            @change="onAvatarSelected"
          />
          <div class="hero-avatar">
            <van-image
              round
              width="72"
              height="72"
              fit="cover"
              :src="displayAvatar"
              :key="displayAvatar"
            />
            <span v-if="uploadingAvatar" class="avatar-loading">
              <van-loading type="spinner" color="#fff" size="22" />
            </span>
          </div>
          <span class="avatar-badge"><van-icon name="photograph" /></span>
        </label>
        <p class="avatar-tip">点击头像更换 · JPG/PNG，不超过 2MB</p>
        <h1 class="hero-name">{{ form.nickname || '市民用户' }}</h1>
        <p class="hero-sub">登录账号 · {{ username }}</p>
      </header>

      <p class="section-label">账号资料</p>
      <van-cell-group inset class="settings-group">
        <van-field
          v-model="form.nickname"
          label="昵称"
          placeholder="请输入昵称"
          maxlength="32"
          clearable
          input-align="right"
        />
        <van-field
          v-model="form.phone"
          label="手机号"
          type="tel"
          maxlength="11"
          placeholder="选填"
          clearable
          input-align="right"
        />
        <van-cell title="登录账号" :value="username" />
      </van-cell-group>
      <p class="section-desc">昵称将展示在「我的」与投票、反馈记录中</p>

      <p class="section-label">账号安全</p>
      <van-cell-group inset class="settings-group">
        <van-cell
          title="修改登录密码"
          label="修改后需重新登录"
          is-link
          center
          @click="openPwdPopup"
        >
          <template #icon>
            <span class="cell-icon lock"><van-icon name="lock" /></span>
          </template>
        </van-cell>
      </van-cell-group>

      <p class="page-footer">城市数字孪生 · 公众端 H5 v1.0</p>
    </div>

    <van-popup
      v-model:show="showPwdPopup"
      round
      position="bottom"
      safe-area-inset-bottom
      :style="{ maxHeight: '85%' }"
      @closed="resetPwdForm"
    >
      <div class="pwd-sheet">
        <div class="sheet-head">
          <h3>修改登录密码</h3>
          <button type="button" class="sheet-close" aria-label="关闭" @click="showPwdPopup = false">
            <van-icon name="cross" />
          </button>
        </div>

        <van-form class="pwd-form">
          <van-field
            v-model="pwd.oldPassword"
            label="当前密码"
            :type="showOldPwd ? 'text' : 'password'"
            placeholder="请输入当前密码"
            :border="false"
          >
            <template #right-icon>
              <van-icon
                :name="showOldPwd ? 'eye-o' : 'closed-eye'"
                class="pwd-eye"
                @click="showOldPwd = !showOldPwd"
              />
            </template>
          </van-field>
          <van-field
            v-model="pwd.newPassword"
            label="新密码"
            :type="showNewPwd ? 'text' : 'password'"
            placeholder="至少 6 位"
            :border="false"
          >
            <template #right-icon>
              <van-icon
                :name="showNewPwd ? 'eye-o' : 'closed-eye'"
                class="pwd-eye"
                @click="showNewPwd = !showNewPwd"
              />
            </template>
          </van-field>
          <van-field
            v-model="pwd.confirmPassword"
            label="确认密码"
            :type="showConfirmPwd ? 'text' : 'password'"
            placeholder="再次输入新密码"
            :border="false"
            :error-message="pwdMismatch ? '两次密码不一致' : ''"
          >
            <template #right-icon>
              <van-icon
                :name="showConfirmPwd ? 'eye-o' : 'closed-eye'"
                class="pwd-eye"
                @click="showConfirmPwd = !showConfirmPwd"
              />
            </template>
          </van-field>
        </van-form>

        <div class="sheet-actions">
          <van-button
            round
            block
            type="primary"
            :loading="savingPassword"
            :disabled="!canSubmitPassword"
            @click="savePassword"
          >
            确认修改
          </van-button>
        </div>
      </div>
    </van-popup>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { showConfirmDialog, showToast } from 'vant'
import { changePassword, getCurrentUser, updateProfile, uploadAvatar } from '@/api/auth'
import { clearAuth, getAuthToken, setAuthInfo } from '@/utils/token'
import { resolveMediaUrl } from '@/utils/mediaUrl'

const DEFAULT_AVATAR =
  'https://fastly.jsdelivr.net/npm/@vant/assets/cat.jpeg'
const AVATAR_MAX_BYTES = 2 * 1024 * 1024

const router = useRouter()

const loading = ref(true)
const username = ref('')
const avatarRaw = ref<string | null>(null)
const avatarVersion = ref(0)
const uploadingAvatar = ref(false)
const savingProfile = ref(false)
const savingPassword = ref(false)
const showPwdPopup = ref(false)

const showOldPwd = ref(false)
const showNewPwd = ref(false)
const showConfirmPwd = ref(false)

const snapshot = reactive({ nickname: '', phone: '' })

const form = reactive({
  nickname: '',
  phone: '',
})

const pwd = reactive({
  oldPassword: '',
  newPassword: '',
  confirmPassword: '',
})

const profileDirty = computed(
  () =>
    form.nickname.trim() !== snapshot.nickname ||
    form.phone.trim() !== snapshot.phone
)

const pwdMismatch = computed(
  () =>
    pwd.confirmPassword.length > 0 && pwd.newPassword !== pwd.confirmPassword
)

const canSubmitPassword = computed(
  () =>
    pwd.oldPassword.length > 0 &&
    pwd.newPassword.length >= 6 &&
    pwd.newPassword === pwd.confirmPassword
)

const displayAvatar = computed(() => {
  if (!avatarRaw.value) return DEFAULT_AVATAR
  return resolveMediaUrl(avatarRaw.value, avatarVersion.value) || DEFAULT_AVATAR
})

onMounted(async () => {
  try {
    const res = await getCurrentUser()
    username.value = res.username
    form.nickname = res.nickname
    form.phone = res.phone || ''
    snapshot.nickname = res.nickname
    snapshot.phone = res.phone || ''
    avatarRaw.value = res.avatarUrl || null
  } catch {
    showToast('加载用户信息失败')
  } finally {
    loading.value = false
  }
})

const onAvatarSelected = async (e: Event) => {
  const input = e.target as HTMLInputElement
  const file = input.files?.[0]
  input.value = ''
  if (!file) return

  if (!file.type.startsWith('image/')) {
    showToast('请选择图片文件')
    return
  }
  if (file.size > AVATAR_MAX_BYTES) {
    showToast('头像不能超过 2MB')
    return
  }

  uploadingAvatar.value = true
  try {
    const res = await uploadAvatar(file)
    avatarRaw.value = res.avatarUrl || null
    avatarVersion.value = Date.now()
    const token = getAuthToken()
    if (token) setAuthInfo(token, res.id, res.nickname)
    showToast('头像已更新')
  } catch (err: unknown) {
    const msg = (err as { response?: { data?: { message?: string } } })?.response?.data
      ?.message
    showToast(msg || '头像上传失败')
  } finally {
    uploadingAvatar.value = false
  }
}

const openPwdPopup = () => {
  resetPwdForm()
  showPwdPopup.value = true
}

const resetPwdForm = () => {
  pwd.oldPassword = ''
  pwd.newPassword = ''
  pwd.confirmPassword = ''
  showOldPwd.value = false
  showNewPwd.value = false
  showConfirmPwd.value = false
}

const onBack = async () => {
  if (showPwdPopup.value) {
    showPwdPopup.value = false
    return
  }
  if (!profileDirty.value) {
    router.back()
    return
  }
  try {
    await showConfirmDialog({
      title: '未保存修改',
      message: '昵称或手机号已改动，确定不保存并离开？',
      confirmButtonText: '离开',
      cancelButtonText: '继续编辑',
    })
    router.back()
  } catch {
    /* 取消 */
  }
}

const saveProfile = async () => {
  const nickname = form.nickname.trim()
  if (!nickname) {
    showToast('请填写昵称')
    return
  }
  if (form.phone && !/^1[3-9]\d{9}$/.test(form.phone.trim())) {
    showToast('手机号格式不正确')
    return
  }
  savingProfile.value = true
  try {
    const res = await updateProfile({
      nickname,
      phone: form.phone.trim(),
    })
    const token = getAuthToken()
    if (token) setAuthInfo(token, res.id, res.nickname)
    snapshot.nickname = nickname
    snapshot.phone = form.phone.trim()
    showToast('已保存')
  } catch (e: unknown) {
    const msg = (e as { response?: { data?: { message?: string } } })?.response?.data
      ?.message
    showToast(msg || '保存失败')
  } finally {
    savingProfile.value = false
  }
}

const savePassword = async () => {
  if (!canSubmitPassword.value) {
    if (pwdMismatch.value) showToast('两次输入的新密码不一致')
    else showToast('请填写完整密码')
    return
  }
  savingPassword.value = true
  try {
    await changePassword({
      oldPassword: pwd.oldPassword,
      newPassword: pwd.newPassword,
    })
    showPwdPopup.value = false
    showToast('密码已修改，请重新登录')
    clearAuth()
    router.replace('/login')
  } catch (e: unknown) {
    const msg = (e as { response?: { data?: { message?: string } } })?.response?.data
      ?.message
    showToast(msg || '修改失败')
  } finally {
    savingPassword.value = false
  }
}
</script>

<style scoped>
.settings-page {
  height: 100%;
  display: flex;
  flex-direction: column;
  background: #f7f8fa;
}

.nav-save {
  border: none;
  background: none;
  padding: 0 4px;
  font-size: 15px;
  font-weight: 600;
  color: #1989fa;
}

.nav-save:disabled {
  opacity: 0.5;
}

.page-body {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  -webkit-overflow-scrolling: touch;
  padding-bottom: calc(24px + env(safe-area-inset-bottom, 0px));
}

.hero-skeleton {
  margin: 20px 16px;
  padding: 16px;
  background: #fff;
  border-radius: 14px;
}

.profile-hero {
  display: flex;
  flex-direction: column;
  align-items: center;
  padding: 20px 16px 8px;
  text-align: center;
}

.hero-avatar-btn {
  position: relative;
  display: inline-block;
  margin-bottom: 6px;
  cursor: pointer;
}

.hero-avatar-btn.uploading {
  pointer-events: none;
  cursor: default;
}

.avatar-input {
  position: absolute;
  inset: 0;
  z-index: 3;
  width: 100%;
  height: 100%;
  opacity: 0;
  cursor: pointer;
}

.avatar-input:disabled {
  cursor: default;
}

.hero-avatar {
  position: relative;
  padding: 3px;
  border-radius: 50%;
  background: linear-gradient(135deg, #1989fa, #69b9ff);
}

.avatar-loading {
  position: absolute;
  inset: 3px;
  border-radius: 50%;
  background: rgba(0, 0, 0, 0.45);
  display: flex;
  align-items: center;
  justify-content: center;
}

.avatar-badge {
  position: absolute;
  right: 0;
  bottom: 0;
  width: 26px;
  height: 26px;
  border-radius: 50%;
  background: #1989fa;
  color: #fff;
  border: 2px solid #fff;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 14px;
  box-shadow: 0 2px 8px rgba(25, 137, 250, 0.35);
}

.avatar-tip {
  margin: 0 0 10px;
  font-size: 12px;
  color: #969799;
}

.hero-name {
  margin: 0;
  font-size: 20px;
  font-weight: 700;
  color: #323233;
}

.hero-sub {
  margin: 6px 0 0;
  font-size: 13px;
  color: #969799;
}

.section-label {
  margin: 16px 16px 8px;
  font-size: 13px;
  color: #969799;
}

.section-desc {
  margin: 6px 16px 0;
  font-size: 12px;
  line-height: 1.5;
  color: #c8c9cc;
}

.settings-group {
  margin: 0 14px;
  border-radius: 14px;
  overflow: hidden;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.04);
}

.cell-icon {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 28px;
  height: 28px;
  margin-right: 10px;
  border-radius: 8px;
  font-size: 16px;
}

.cell-icon.lock {
  background: #fff7e8;
  color: #ed6a0c;
}

.page-footer {
  margin: 28px 0 0;
  text-align: center;
  font-size: 11px;
  color: #c8c9cc;
}

.pwd-sheet {
  padding: 4px 0 calc(12px + env(safe-area-inset-bottom, 0px));
}

.sheet-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 16px 16px 8px;
}

.sheet-head h3 {
  margin: 0;
  font-size: 17px;
  font-weight: 600;
  color: #323233;
}

.sheet-close {
  width: 32px;
  height: 32px;
  border: none;
  border-radius: 50%;
  background: #f2f3f5;
  color: #646566;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 16px;
}

.pwd-form {
  margin: 0 8px;
  background: #f7f8fa;
  border-radius: 12px;
  overflow: hidden;
}

.pwd-form :deep(.van-cell) {
  background: transparent;
}

.pwd-eye {
  color: #969799;
  font-size: 18px;
  padding: 4px;
}

.sheet-actions {
  padding: 16px;
}
</style>
