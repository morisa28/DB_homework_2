<template>
  <div class="page">
    <div class="page-heading">
      <h1>系统概览</h1>
      <el-button @click="load" :loading="loading">刷新状态</el-button>
    </div>
    <div class="stats-grid">
      <section class="panel stat-card">
        <span>后端服务</span>
        <strong>{{ healthStatus }}</strong>
      </section>
      <section class="panel stat-card">
        <span>数据库</span>
        <strong>{{ readyStatus }}</strong>
      </section>
      <section class="panel stat-card">
        <span>图书示例</span>
        <strong>{{ bookTotal }}</strong>
      </section>
      <section class="panel stat-card">
        <span>借阅记录</span>
        <strong>{{ borrowTotal }}</strong>
      </section>
    </div>
    <section class="panel block">
      <h2>框架说明</h2>
      <p>当前版本提供登录鉴权、图书分页、读者分页、借阅记录查询和课程文档初稿。后续可继续扩展借书、还书、续借、逾期处理和统计报表。</p>
    </section>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { getBooks, getBorrowRecords, health, ready } from '../api'

const loading = ref(false)
const healthStatus = ref('-')
const readyStatus = ref('-')
const bookTotal = ref(0)
const borrowTotal = ref(0)

async function load() {
  loading.value = true
  try {
    const [healthData, readyData, books, borrows] = await Promise.all([
      health(),
      ready(),
      getBooks({ page: 1, size: 1 }),
      getBorrowRecords({ page: 1, size: 1 })
    ])
    healthStatus.value = healthData.status
    readyStatus.value = readyData.database
    bookTotal.value = books.total
    borrowTotal.value = borrows.total
  } finally {
    loading.value = false
  }
}

onMounted(load)
</script>

