<template>
  <main class="login-page">
    <section class="login-panel">
      <div>
        <h1>图书管理系统</h1>
        <p>面向读者自助注册与馆员管理的本地图书管理平台。</p>
      </div>
      <el-form :model="form" label-position="top" @submit.prevent="submit">
        <el-form-item label="用户名">
          <el-input v-model="form.username" size="large" autofocus />
        </el-form-item>
        <el-form-item label="密码">
          <el-input v-model="form.password" size="large" type="password" show-password />
        </el-form-item>
        <el-button type="primary" size="large" :loading="loading" @click="submit">登录系统</el-button>
      </el-form>
      <div class="auth-actions">
        <span>还没有读者账号？</span>
        <el-button link type="primary" @click="router.push('/register')">读者自助注册</el-button>
      </div>
      <div class="demo-account">演示账号：admin / admin123456</div>
    </section>
  </main>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { login } from '../api'

const router = useRouter()
const loading = ref(false)
const form = reactive({ username: 'admin', password: 'admin123456' })

async function submit() {
  loading.value = true
  try {
    const data = await login(form)
    localStorage.setItem('token', data.token)
    localStorage.setItem('user', JSON.stringify(data.user))
    await router.push('/')
    window.location.reload()
  } finally {
    loading.value = false
  }
}
</script>
