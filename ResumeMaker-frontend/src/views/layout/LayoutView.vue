<template>
  <el-container class="layout-container">
    <el-header class="layout-header">
      <div class="header-left">
        <router-link to="/" class="logo">简历制作器</router-link>
        <nav class="header-nav">
          <router-link to="/" class="nav-link">我的简历</router-link>
          <router-link to="/templates" class="nav-link">模板中心</router-link>
          <router-link to="/parse" class="nav-link">上传解析</router-link>
          <router-link v-if="isAdmin" to="/admin" class="nav-link">管理后台</router-link>
        </nav>
      </div>
      <div class="header-right" v-if="userInfo">
        <span class="username">{{ userInfo.nickname || userInfo.username }}</span>
        <el-button type="text" @click="handleLogout">退出登录</el-button>
      </div>
    </el-header>
    <el-main>
      <router-view />
    </el-main>
  </el-container>
</template>

<script setup>
import { computed, onMounted } from 'vue'
import { useStore } from 'vuex'
import { useRouter } from 'vue-router'

const store = useStore()
const router = useRouter()

const userInfo = computed(() => store.state.user.userInfo)
const isAdmin = computed(() => userInfo.value?.role === 'ADMIN')

onMounted(async () => {
  if (store.state.user.token && !store.state.user.userInfo) {
    try {
      await store.dispatch('user/getUserInfo')
    } catch (e) {
      // handled by interceptor
    }
  }
})

const handleLogout = () => {
  store.dispatch('user/logout')
  router.push('/login')
}
</script>

<style scoped>
.layout-container {
  min-height: 100vh;
  background: var(--bg);
}
.layout-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  background: rgba(255, 255, 255, 0.6);
  backdrop-filter: blur(20px);
  -webkit-backdrop-filter: blur(20px);
  border-bottom: 1px solid rgba(255, 255, 255, 0.3);
  box-shadow: 0 1px 12px rgba(0, 0, 0, 0.06);
  padding: 0 24px;
  position: sticky;
  top: 0;
  z-index: 100;
}
.header-left {
  display: flex;
  align-items: center;
  gap: 28px;
}
.logo {
  font-size: 20px;
  font-weight: 700;
  background: var(--primary-gradient);
  -webkit-background-clip: text;
  -webkit-text-fill-color: transparent;
  background-clip: text;
  text-decoration: none;
}
.header-nav {
  display: flex;
  gap: 6px;
}
.nav-link {
  color: var(--text-secondary);
  text-decoration: none;
  font-size: 14px;
  padding: 6px 14px;
  border-radius: var(--radius-sm);
  transition: all var(--transition);
}
.nav-link:hover {
  color: var(--text);
  background: rgba(107, 141, 227, 0.08);
}
.nav-link.router-link-exact-active {
  color: var(--primary);
  background: rgba(107, 141, 227, 0.1);
  font-weight: 500;
}
.header-right {
  display: flex;
  align-items: center;
  gap: 12px;
}
.username {
  color: var(--text-secondary);
  font-size: 14px;
}
@media (max-width: 768px) {
  .layout-header { padding: 0 12px; }
  .logo { font-size: 16px; }
  .header-nav { gap: 2px; }
  .nav-link { font-size: 12px; padding: 4px 8px; }
}
</style>
