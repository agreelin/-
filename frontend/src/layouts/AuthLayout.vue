<template>
  <div class="auth-layout">
    <div class="auth-card">
      <RouterView />
    </div>
  </div>
</template>

<style scoped>
.auth-layout {
  min-height: 100vh;
  display: grid;
  place-items: center;
  background:
    linear-gradient(rgba(10, 10, 10, 0.52), rgba(10, 10, 10, 0.52)),
    url('../assets/bg.png') center / cover no-repeat;
  padding: 20px;
}

.auth-card {
  width: min(420px, 100%);
  background: rgba(21, 18, 16, 0.72);
  border: 1px solid rgba(255, 255, 255, 0.14);
  border-radius: var(--radius-xl);
  box-shadow: var(--shadow);
  backdrop-filter: blur(4px);
  padding: 28px;
}
</style>
