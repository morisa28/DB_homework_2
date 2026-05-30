<template>
  <div class="page">
    <div class="page-heading">
      <h1>借阅记录</h1>
      <el-input v-model="query.keyword" clearable placeholder="搜索读者、图书或借阅号" style="width: 280px" @keyup.enter="load" />
    </div>
    <el-table class="panel" :data="records" v-loading="loading">
      <el-table-column prop="borrowNo" label="借阅号" min-width="160" />
      <el-table-column prop="readerName" label="读者" width="120" />
      <el-table-column prop="bookTitle" label="图书" min-width="220" />
      <el-table-column prop="copyNo" label="副本编号" width="130" />
      <el-table-column prop="borrowTime" label="借出时间" width="180" />
      <el-table-column prop="dueTime" label="应还时间" width="180" />
      <el-table-column label="状态" width="100">
        <template #default="{ row }">
          <el-tag :type="statusType(row.status)">{{ statusText(row.status) }}</el-tag>
        </template>
      </el-table-column>
    </el-table>
    <div class="pager">
      <el-pagination layout="prev, pager, next, total" :total="total" :page-size="query.size" v-model:current-page="query.page" @current-change="load" />
    </div>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { getBorrowRecords } from '../api'

const loading = ref(false)
const records = ref([])
const total = ref(0)
const query = reactive({ page: 1, size: 10, keyword: '' })
const statusText = (status) => ['借阅中', '已归还', '逾期', '遗失'][status] || '未知'
const statusType = (status) => ['warning', 'success', 'danger', 'info'][status] || 'info'

async function load() {
  loading.value = true
  try {
    const data = await getBorrowRecords(query)
    records.value = data.records || []
    total.value = data.total || 0
  } finally {
    loading.value = false
  }
}

onMounted(load)
</script>

