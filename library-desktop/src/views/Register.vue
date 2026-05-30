<template>
  <main class="login-page">
    <section class="login-panel register-panel">
      <div>
        <h1>读者自助注册</h1>
        <p>填写读者资料后会自动创建可登录账号。</p>
      </div>
      <el-form :model="form" label-position="top" @submit.prevent="submit">
        <el-form-item label="用户名">
          <el-input v-model.trim="form.username" size="large" autofocus placeholder="字母、数字或下划线" />
        </el-form-item>
        <el-form-item label="姓名">
          <el-input v-model.trim="form.name" size="large" placeholder="真实姓名" />
        </el-form-item>
        <el-form-item label="性别">
          <el-segmented v-model="form.gender" :options="genderOptions" />
        </el-form-item>
        <el-form-item label="手机号">
          <el-input v-model.trim="form.phone" size="large" placeholder="用于注册校验，可留空" />
        </el-form-item>
        <el-form-item label="院系或单位">
          <el-input v-model.trim="form.department" size="large" placeholder="例如：计算机学院" />
        </el-form-item>
        <el-form-item label="密码">
          <el-input v-model="form.password" size="large" type="password" show-password />
        </el-form-item>
        <el-form-item label="确认密码">
          <el-input v-model="form.confirmPassword" size="large" type="password" show-password />
        </el-form-item>
        <el-button type="primary" size="large" :loading="loading" @click="submit">创建读者账号</el-button>
      </el-form>
      <div class="auth-actions">
        <span>已有账号？</span>
        <el-button link type="primary" @click="router.push('/login')">返回登录</el-button>
      </div>
    </section>
  </main>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { registerReader } from '../api'

const router = useRouter()
const loading = ref(false)
const genderOptions = [
  { label: '女', value: 0 },
  { label: '男', value: 1 },
  { label: '未填写', value: 2 }
]
const form = reactive({
  username: '',
  name: '',
  gender: 2,
  phone: '',
  department: '',
  password: '',
  confirmPassword: ''
})

async function submit() {
  if (!form.username || !form.name || !form.password || !form.confirmPassword) {
    ElMessage.warning('请填写用户名、姓名和密码')
    return
  }
  if (form.password !== form.confirmPassword) {
    ElMessage.warning('两次输入的密码不一致')
    return
  }

  loading.value = true
  try {
    const data = await registerReader(form)
    localStorage.setItem('token', data.token)
    localStorage.setItem('user', JSON.stringify(data.user))
    ElMessage.success('注册成功')
    await router.push('/')
    window.location.reload()
  } finally {
    loading.value = false
  }
}
</script>
