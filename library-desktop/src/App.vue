<template>
  <router-view v-if="$route.name === 'login' || $route.name === 'register'" />
  <el-container v-else class="app-shell">
    <el-aside width="232px" class="sidebar">
      <div class="brand">
        <span class="brand-mark">L</span>
        <div>
          <strong>图书管理系统</strong>
          <small>Database Coursework</small>
        </div>
      </div>
      <el-menu router :default-active="$route.path" class="menu">
        <el-menu-item index="/">概览</el-menu-item>
        <el-menu-item index="/books">图书目录</el-menu-item>
        <el-menu-item v-if="user?.role !== 3" index="/readers">读者管理</el-menu-item>
        <el-menu-item index="/borrows">借阅记录</el-menu-item>
      </el-menu>
    </el-aside>
    <el-container>
      <el-header class="topbar">
        <div>
          <strong>{{ user?.realName || '馆员' }}</strong>
          <span class="muted">{{ roleText }}</span>
        </div>
        <el-button @click="logout">退出登录</el-button>
      </el-header>
      <el-main>
        <router-view />
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup>
import { computed, ref } from 'vue'
import { useRouter } from 'vue-router'

const router = useRouter()
const user = ref(JSON.parse(localStorage.getItem('user') || 'null'))
const roleText = computed(() => {
  if (user.value?.role === 1) {
    return '管理员'
  }
  if (user.value?.role === 2) {
    return '馆员'
  }
  return '读者'
})

function logout() {
  localStorage.removeItem('token')
  localStorage.removeItem('user')
  router.push('/login')
}
</script>
