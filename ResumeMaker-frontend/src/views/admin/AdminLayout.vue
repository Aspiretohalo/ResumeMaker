<template>
  <el-container class="admin-layout">
    <el-header class="admin-header">
      <router-link to="/" class="back-link"><el-icon><ArrowLeft /></el-icon> 返回首页</router-link>
      <span class="admin-title">管理后台</span>
      <span></span>
    </el-header>
    <el-container>
      <el-aside width="200px" class="admin-aside">
        <el-menu :default-active="activeMenu" router>
          <el-menu-item index="/admin/templates"><el-icon><Document /></el-icon>模板管理</el-menu-item>
          <el-menu-item index="/admin/users"><el-icon><User /></el-icon>用户管理</el-menu-item>
          <el-menu-item index="/admin/parse-tasks"><el-icon><Upload /></el-icon>解析任务</el-menu-item>
        </el-menu>
      </el-aside>
      <el-main>
        <router-view />
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup>
import { computed } from 'vue'
import { useRoute } from 'vue-router'
import { ArrowLeft, Document, User, Upload } from '@element-plus/icons-vue'

const route = useRoute()
const activeMenu = computed(() => route.path)
</script>

<style scoped>
.admin-layout { min-height: 100vh; background: var(--bg); }
.admin-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  background: rgba(255, 255, 255, 0.6);
  backdrop-filter: blur(20px);
  -webkit-backdrop-filter: blur(20px);
  box-shadow: 0 1px 12px rgba(0, 0, 0, 0.06);
  border-bottom: 1px solid rgba(255, 255, 255, 0.3);
  padding: 0 24px;
}
.back-link {
  display: flex;
  align-items: center;
  gap: 4px;
  color: var(--text-secondary);
  text-decoration: none;
  font-size: 14px;
  transition: color var(--transition);
}
.back-link:hover { color: var(--primary); }
.admin-title { font-size: 16px; font-weight: 600; color: var(--text); }
.admin-aside {
  background: rgba(255, 255, 255, 0.5);
  backdrop-filter: blur(16px);
  -webkit-backdrop-filter: blur(16px);
  border-right: 1px solid rgba(255, 255, 255, 0.3);
}
</style>
