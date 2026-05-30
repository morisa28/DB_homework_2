<template>
  <div class="page">
    <div class="page-heading">
      <h1>图书目录</h1>
      <el-input v-model="query.keyword" clearable placeholder="搜索书名、作者或 ISBN" style="width: 280px" @keyup.enter="load" />
    </div>
    <el-table class="panel" :data="records" v-loading="loading">
      <el-table-column prop="isbn" label="ISBN" min-width="150" />
      <el-table-column prop="title" label="书名" min-width="220" />
      <el-table-column prop="author" label="作者" width="160" />
      <el-table-column prop="categoryName" label="分类" width="150" />
      <el-table-column prop="location" label="馆藏位置" width="120" />
      <el-table-column prop="totalCopies" label="总册数" width="90" />
      <el-table-column prop="availableCopies" label="在馆" width="80" />
    </el-table>
    <div class="pager">
      <el-pagination layout="prev, pager, next, total" :total="total" :page-size="query.size" v-model:current-page="query.page" @current-change="load" />
    </div>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { getBooks } from '../api'

const loading = ref(false)
const records = ref([])
const total = ref(0)
const query = reactive({ page: 1, size: 10, keyword: '' })

async function load() {
  loading.value = true
  try {
    const data = await getBooks(query)
    records.value = data.records || []
    total.value = data.total || 0
  } finally {
    loading.value = false
  }
}

onMounted(load)
</script>

