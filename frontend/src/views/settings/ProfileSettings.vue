<script setup>
import { getUserInfo, updateAiShortcut, updateUserInfo, updateUserPassword, uploadUserAvatar } from '@/api/user'
import { useAuthStore } from '@/stores/auth'

const authStore = useAuthStore()

const loading = ref(false)
const userForm = reactive({
  nickname: '',
  email: '',
  avatar: '',
  username: '',
})

const passwordForm = reactive({
  oldPassword: '',
  newPassword: '',
  confirmPassword: '',
})

const shortcut = ref('Ctrl+Space')
const message = ref('')
const avatarFileInput = ref(null)
const avatarPreview = computed(() => userForm.avatar || '')

function formatShortcutKey(event) {
  const key = event.key
  if (key === ' ') return 'Space'
  if (key === 'Escape') return 'Esc'
  if (key === 'ArrowUp') return 'Up'
  if (key === 'ArrowDown') return 'Down'
  if (key === 'ArrowLeft') return 'Left'
  if (key === 'ArrowRight') return 'Right'
  if (key.length === 1) return key.toUpperCase()
  return key
}

function onShortcutKeydown(event) {
  event.preventDefault()

  if (event.key === 'Backspace' || event.key === 'Delete') {
    shortcut.value = ''
    return
  }

  const keys = []
  if (event.ctrlKey) keys.push('Ctrl')
  if (event.shiftKey) keys.push('Shift')
  if (event.altKey) keys.push('Alt')
  if (event.metaKey) keys.push('Meta')

  const pureModifier = ['Control', 'Shift', 'Alt', 'Meta'].includes(event.key)
  if (!pureModifier) {
    keys.push(formatShortcutKey(event))
  }

  shortcut.value = keys.join('+')
}

async function loadUserInfo() {
  const response = await getUserInfo()
  if (response.code === 200) {
    const data = response.data || {}
    userForm.nickname = data.nickname || ''
    userForm.email = data.email || ''
    userForm.avatar = data.avatar || ''
    userForm.username = data.username || ''
    shortcut.value = data.aiShortcut || 'Ctrl+Space'
    authStore.setUserInfo(data)
  }
}

function triggerAvatarPicker() {
  avatarFileInput.value?.click()
}

function onAvatarFileChange(event) {
  const file = event.target.files?.[0]
  if (!file) {
    return
  }
  if (!file.type.startsWith('image/')) {
    message.value = '请上传图片文件。'
    event.target.value = ''
    return
  }

  loading.value = true
  uploadUserAvatar(file)
    .then((response) => {
      if (response.code === 200) {
        const avatarUrl = typeof response.data === 'string' ? response.data : response.data?.url || ''
        if (avatarUrl) {
          userForm.avatar = avatarUrl
          authStore.setUserInfo({ ...(authStore.userInfo || {}), avatar: avatarUrl })
          message.value = '头像上传成功。'
        } else {
          message.value = '头像上传失败：未返回头像地址。'
        }
      } else {
        message.value = '头像上传失败，请重试。'
      }
    })
    .catch(() => {
      message.value = '头像上传失败，请重试。'
    })
    .finally(() => {
      loading.value = false
      event.target.value = ''
    })
}

function clearLocalAvatar() {
  userForm.avatar = ''
  authStore.setUserInfo({ ...(authStore.userInfo || {}), avatar: '' })
}

async function saveUserInfo() {
  loading.value = true
  try {
    const response = await updateUserInfo({
      nickname: userForm.nickname,
      email: userForm.email,
      avatar: userForm.avatar?.trim() || '',
    })
    if (response.code === 200) {
      authStore.setUserInfo({
        ...(authStore.userInfo || {}),
        nickname: userForm.nickname,
        email: userForm.email,
        avatar: avatarPreview.value,
      })
      message.value = '个人信息已保存。'
    } else {
      message.value = '个人信息保存失败。'
    }
  } finally {
    loading.value = false
  }
}

async function savePassword() {
  if (passwordForm.newPassword !== passwordForm.confirmPassword) {
    message.value = '两次输入的新密码不一致。'
    return
  }
  if (!passwordForm.oldPassword || !passwordForm.newPassword) {
    message.value = '请填写完整密码信息。'
    return
  }

  loading.value = true
  try {
    const response = await updateUserPassword({
      oldPassword: passwordForm.oldPassword,
      newPassword: passwordForm.newPassword,
    })
    if (response.code === 200) {
      passwordForm.oldPassword = ''
      passwordForm.newPassword = ''
      passwordForm.confirmPassword = ''
      message.value = '密码修改成功。'
    } else {
      message.value = '密码修改失败。'
    }
  } finally {
    loading.value = false
  }
}

async function saveShortcut() {
  loading.value = true
  try {
    const response = await updateAiShortcut({ aiShortcut: shortcut.value })
    if (response.code === 200) {
      authStore.setUserInfo({ ...(authStore.userInfo || {}), aiShortcut: shortcut.value })
      message.value = 'AI 快捷键已更新。'
    } else {
      message.value = 'AI 快捷键更新失败。'
    }
  } finally {
    loading.value = false
  }
}

onMounted(loadUserInfo)
</script>

<template>
  <section class="profile-settings">
    <header class="section-head">
      <h3>个人信息</h3>
      <button class="x-btn" :disabled="loading" @click="saveUserInfo">保存资料</button>
    </header>

    <div class="form-grid">
      <label>
        <span>头像上传</span>
        <div class="avatar-upload-row">
          <div class="avatar-preview">
            <img v-if="avatarPreview" :src="avatarPreview" alt="avatar" />
            <span v-else>{{ (userForm.nickname || userForm.username || '学').slice(0, 1) }}</span>
          </div>
          <button class="x-btn secondary" type="button" :disabled="loading" @click="triggerAvatarPicker">上传头像</button>
          <button class="x-btn secondary" type="button" :disabled="loading" @click="clearLocalAvatar">清空头像</button>
          <input ref="avatarFileInput" class="hidden-file" type="file" accept="image/*" @change="onAvatarFileChange" />
        </div>
      </label>

      <label>
        <span>用户名</span>
        <input v-model="userForm.username" disabled />
      </label>
      <label>
        <span>昵称</span>
        <input v-model="userForm.nickname" maxlength="50" placeholder="请输入昵称" />
      </label>
      <label>
        <span>邮箱</span>
        <input v-model="userForm.email" maxlength="100" placeholder="请输入邮箱" />
      </label>
      <label>
        <span>头像链接</span>
        <input v-model="userForm.avatar" maxlength="255" placeholder="https://" />
      </label>
    </div>

    <header class="section-head password-head">
      <h3>修改密码</h3>
      <button class="x-btn" :disabled="loading" @click="savePassword">更新密码</button>
    </header>

    <div class="form-grid">
      <label>
        <span>旧密码</span>
        <input v-model="passwordForm.oldPassword" type="password" placeholder="请输入旧密码" />
      </label>
      <label>
        <span>新密码</span>
        <input v-model="passwordForm.newPassword" type="password" placeholder="请输入新密码" />
      </label>
      <label>
        <span>确认新密码</span>
        <input v-model="passwordForm.confirmPassword" type="password" placeholder="请再次输入新密码" />
      </label>
    </div>

    <header class="section-head password-head">
      <h3>AI 快捷键</h3>
      <button class="x-btn" :disabled="loading" @click="saveShortcut">保存快捷键</button>
    </header>

    <div class="shortcut-row">
      <input v-model="shortcut" maxlength="30" placeholder="例如 Ctrl+Space" @keydown="onShortcutKeydown" />
      <small>点击输入框后直接键入组合键文本。</small>
    </div>

    <p v-if="message" class="message">{{ message }}</p>
  </section>
</template>

<style scoped>
.profile-settings {
  display: grid;
  gap: 14px;
}

.section-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.password-head {
  margin-top: 6px;
}

.form-grid {
  display: grid;
  gap: 10px;
}

label {
  display: grid;
  gap: 6px;
}

label span {
  color: var(--text-secondary);
  font-size: 13px;
}

input {
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-tertiary);
  color: var(--text-primary);
  height: 36px;
  padding: 0 10px;
}

input:disabled {
  opacity: 0.75;
}

.x-btn {
  border: 0;
  border-radius: var(--radius-md);
  height: 34px;
  padding: 0 12px;
  background: var(--accent);
  color: #fff;
  cursor: pointer;
}

.x-btn.secondary {
  background: var(--bg-tertiary);
  border: 1px solid var(--border);
  color: var(--text-primary);
}

.avatar-upload-row {
  display: flex;
  align-items: center;
  gap: 12px;
}

.avatar-preview {
  width: 56px;
  height: 56px;
  border-radius: 50%;
  border: 1px solid var(--border);
  background: var(--bg-tertiary);
  display: grid;
  place-items: center;
  overflow: hidden;
  color: var(--text-secondary);
}

.avatar-preview img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.hidden-file {
  display: none;
}

.x-btn:disabled {
  opacity: 0.65;
  cursor: not-allowed;
}

.shortcut-row {
  display: grid;
  gap: 6px;
}

.shortcut-row small {
  color: var(--text-muted);
}

.message {
  color: var(--accent-light);
}
</style>
