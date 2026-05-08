<script setup>
import { adminLogin } from '@/api/admin'
import { useAdminAuthStore } from '@/stores/adminAuth'

const router = useRouter()
const adminAuth = useAdminAuthStore()
const loading = ref(false)
const message = ref('')
const form = reactive({ username: '', password: '' })

async function onSubmit() {
  if (!form.username.trim() || !form.password) {
    message.value = '请输入管理员账号和密码'
    return
  }
  loading.value = true
  try {
    const response = await adminLogin({ username: form.username.trim(), password: form.password })
    if (response.code === 200 && response.data?.token) {
      adminAuth.setToken(response.data.token)
      adminAuth.setUserInfo(response.data.userInfo || null)
      router.push('/admin/dashboard')
    } else {
      message.value = response.message || '登录失败'
    }
  } catch (error) {
    message.value = error?.response?.data?.message || '登录失败'
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <section class="admin-login">
    <div class="card">
      <h1>学迹管理端</h1>
      <p>管理员独立入口</p>
      <input v-model="form.username" placeholder="管理员账号或邮箱" @keydown.enter.prevent="onSubmit" />
      <input v-model="form.password" type="password" placeholder="管理员密码" @keydown.enter.prevent="onSubmit" />
      <button :disabled="loading" @click="onSubmit">{{ loading ? '登录中...' : '登录管理端' }}</button>
      <span v-if="message">{{ message }}</span>
    </div>
  </section>
</template>

<style scoped>
.admin-login {
  min-height: 100vh;
  display: grid;
  place-items: center;
  background: radial-gradient(circle at top, #22304a, #0b0f19 58%);
  color: #f6f7fb;
}

.card {
  width: min(380px, calc(100vw - 40px));
  display: grid;
  gap: 14px;
  padding: 28px;
  border: 1px solid rgba(255, 255, 255, 0.1);
  border-radius: 18px;
  background: rgba(16, 20, 32, 0.88);
}

h1 { font-size: 28px; }
p { color: #aeb7ca; }
input, button {
  height: 42px;
  border-radius: 10px;
  border: 1px solid rgba(255, 255, 255, 0.12);
  padding: 0 12px;
}
input { background: #151b2b; color: #f6f7fb; }
button { background: #e8834a; color: white; cursor: pointer; border: 0; }
button:disabled { opacity: 0.7; cursor: not-allowed; }
span { color: #ff9a9a; font-size: 13px; }
</style>
