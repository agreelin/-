<script setup>
import { register, sendRegisterEmailCode } from '@/api/auth'

const router = useRouter()
const loading = ref(false)
const sendingCode = ref(false)
const countdown = ref(0)
const message = ref('')
let countdownTimer = null

const form = reactive({
  username: '',
  email: '',
  emailCode: '',
  password: '',
  confirmPassword: '',
  nickname: '',
})

const canSendCode = computed(() => !sendingCode.value && countdown.value <= 0)

function isValidEmail(email) {
  return /^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email)
}

function startCountdown() {
  countdown.value = 60
  if (countdownTimer) {
    clearInterval(countdownTimer)
  }
  countdownTimer = setInterval(() => {
    countdown.value -= 1
    if (countdown.value <= 0) {
      clearInterval(countdownTimer)
      countdownTimer = null
    }
  }, 1000)
}

async function onSendCode() {
  const email = form.email.trim()
  if (!email) {
    message.value = '请输入邮箱。'
    return
  }
  if (!isValidEmail(email)) {
    message.value = '邮箱格式不正确。'
    return
  }

  sendingCode.value = true
  try {
    const response = await sendRegisterEmailCode(email)
    if (response.code === 200) {
      message.value = '验证码已发送，请在5分钟内完成注册。'
      startCountdown()
    } else {
      message.value = response.message || '验证码发送失败。'
    }
  } catch (error) {
    message.value = error?.response?.data?.message || '验证码发送失败，请稍后重试。'
  } finally {
    sendingCode.value = false
  }
}

async function onSubmit() {
  const username = form.username.trim()
  const nickname = form.nickname.trim()
  const email = form.email.trim()
  const emailCode = form.emailCode.trim()

  if (!username || !email || !form.password || !emailCode) {
    message.value = '用户名、邮箱、验证码和密码不能为空。'
    return
  }
  if (!isValidEmail(email)) {
    message.value = '邮箱格式不正确。'
    return
  }
  if (form.password !== form.confirmPassword) {
    message.value = '两次输入的密码不一致。'
    return
  }

  loading.value = true
  try {
    const response = await register({
      username,
      email,
      emailCode,
      password: form.password,
      nickname,
    })
    if (response.code === 200) {
      message.value = '注册成功，请登录。'
      setTimeout(() => {
        router.push('/login')
      }, 500)
    } else {
      message.value = response.message || '注册失败，请检查输入信息。'
    }
  } catch (error) {
    message.value = error?.response?.data?.message || '注册失败，请稍后重试。'
  } finally {
    loading.value = false
  }
}

onBeforeUnmount(() => {
  if (countdownTimer) {
    clearInterval(countdownTimer)
  }
})
</script>

<template>
  <section class="auth-form">
    <header>
      <h1>创建账号</h1>
      <p>开启你的「学迹」知识库之旅</p>
    </header>

    <label>
      <span>用户名</span>
      <input v-model="form.username" placeholder="3-50 位用户名" />
    </label>

    <label>
      <span>邮箱</span>
      <input v-model="form.email" type="email" placeholder="用于接收注册验证码，也可用于登录" />
    </label>

    <label>
      <span>邮箱验证码</span>
      <div class="code-row">
        <input v-model="form.emailCode" placeholder="请输入6位验证码" maxlength="6" @keydown.enter.prevent="onSubmit" />
        <button class="code-btn" :disabled="!canSendCode" @click="onSendCode">
          {{ countdown > 0 ? `${countdown}s后重发` : sendingCode ? '发送中...' : '发送验证码' }}
        </button>
      </div>
    </label>

    <label>
      <span>昵称（选填）</span>
      <input v-model="form.nickname" placeholder="用于首页欢迎语显示" />
    </label>

    <label>
      <span>密码</span>
      <input v-model="form.password" type="password" placeholder="6-20 位密码" />
    </label>

    <label>
      <span>确认密码</span>
      <input v-model="form.confirmPassword" type="password" placeholder="请再次输入密码" @keydown.enter.prevent="onSubmit" />
    </label>

    <button class="submit-btn" :disabled="loading" @click="onSubmit">{{ loading ? '注册中...' : '注册' }}</button>
    <p v-if="message" class="message">{{ message }}</p>

    <footer>
      <span>已有账号？</span>
      <RouterLink to="/login">去登录</RouterLink>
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

.code-row {
  display: grid;
  grid-template-columns: 1fr 112px;
  gap: 8px;
}

.code-btn {
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  height: 38px;
  background: var(--bg-tertiary);
  color: var(--accent-light);
  cursor: pointer;
}

.code-btn:disabled {
  opacity: 0.65;
  cursor: not-allowed;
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
  color: var(--accent-light);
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
