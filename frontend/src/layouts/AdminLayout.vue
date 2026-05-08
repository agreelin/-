<script setup>
import { useAdminAuthStore } from '@/stores/adminAuth'

const router = useRouter()
const adminAuth = useAdminAuthStore()

function logout() {
  adminAuth.logout()
  router.push('/admin/login')
}
</script>

<template>
  <div class="admin-layout">
    <aside class="admin-sidebar">
      <h1>学迹管理</h1>
      <nav>
        <RouterLink to="/admin/dashboard">概览</RouterLink>
        <RouterLink to="/admin/users">用户管理</RouterLink>
        <RouterLink to="/admin/logs">操作日志</RouterLink>
        <RouterLink to="/admin/backups">日志备份</RouterLink>
      </nav>
      <button class="logout" @click="logout">退出管理端</button>
    </aside>
    <main class="admin-main">
      <RouterView />
    </main>
  </div>
</template>

<style scoped>
.admin-layout {
  display: grid;
  grid-template-columns: 240px 1fr;
  min-height: 100vh;
  background: #101420;
  color: #f6f7fb;
}

.admin-sidebar {
  padding: 24px 18px;
  background: #0b0f19;
  border-right: 1px solid rgba(255, 255, 255, 0.08);
  display: flex;
  flex-direction: column;
}

h1 {
  font-size: 22px;
  margin-bottom: 28px;
}

nav {
  display: grid;
  gap: 10px;
}

nav a {
  color: #aeb7ca;
  text-decoration: none;
  padding: 10px 12px;
  border-radius: 10px;
}

nav a.router-link-active {
  background: #e8834a;
  color: white;
}

.logout {
  margin-top: auto;
  height: 38px;
  border: 1px solid rgba(255, 255, 255, 0.12);
  border-radius: 10px;
  background: transparent;
  color: #f6f7fb;
  cursor: pointer;
}

.admin-main {
  padding: 28px;
  overflow: auto;
}

@media (max-width: 860px) {
  .admin-layout {
    grid-template-columns: 1fr;
  }

  .admin-sidebar {
    position: sticky;
    top: 0;
    z-index: 10;
  }
}
</style>
