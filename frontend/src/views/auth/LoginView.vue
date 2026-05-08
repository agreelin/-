<script setup>
import { login } from '@/api/auth'
import { useAuthStore } from '@/stores/auth'

const router = useRouter()
const authStore = useAuthStore()

const loading = ref(false)
const message = ref('')

const form = reactive({
  username: '',
  password: '',
})

async function onSubmit() {
  if (!form.username.trim() || !form.password) {
    message.value = '请输入用户名/邮箱和密码。'
    return
  }
  loading.value = true
  try {
    const response = await login({
      username: form.username.trim(),
      password: form.password,
    })
    if (response.code === 200 && response.data?.token) {
      authStore.setToken(response.data.token)
      authStore.setUserInfo(response.data.userInfo || null)
      message.value = ''
      router.push('/home')
    } else {
      message.value = '登录失败，请检查账号密码。'
    }
  } catch {
    message.value = '登录失败，请稍后重试。'
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <section class="auth-form">
    <header>
      <h1>欢迎回来</h1>
      <p>使用用户名或邮箱登录你的「学迹」知识库</p>
    </header>

    <label>
      <span>用户名 / 邮箱</span>
      <input v-model="form.username" placeholder="请输入用户名或邮箱" @keydown.enter.prevent="onSubmit" />
    </label>

    <label>
      <span>密码</span>
      <input v-model="form.password" type="password" placeholder="请输入密码" @keydown.enter.prevent="onSubmit" />
    </label>

    <button class="submit-btn" :disabled="loading" @click="onSubmit">{{ loading ? '登录中...' : '登录' }}</button>
    <p v-if="message" class="message">{{ message }}</p>

    <footer>
      <span>还没有账号？</span>
      <RouterLink to="/register">去注册</RouterLink>
    </footer>
  </section>
</template>

<style scoped>
.auth-form {
  display: grid;
  gap: 12px;
}

h1 {
  font-size: 30px;
  font-family: var(--font-display);
}

header p {
  margin-top: 4px;
  color: var(--text-secondary);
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
  height: 38px;
  background: var(--bg-tertiary);
  color: var(--text-primary);
  padding: 0 10px;
}

.submit-btn {
  border: 0;
  border-radius: var(--radius-md);
  height: 40px;
  background: var(--accent);
  color: #fff;
  cursor: pointer;
}

.submit-btn:disabled {
  opacity: 0.65;
  cursor: not-allowed;
}

.message {
  color: #ff9a9a;
  font-size: 13px;
}

footer {
  color: var(--text-secondary);
  font-size: 13px;
}

footer a {
  margin-left: 6px;
  color: var(--accent-light);
}
</style>
