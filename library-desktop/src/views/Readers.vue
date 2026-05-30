<template>
  <div class="page">
    <div class="page-heading">
      <h1>读者管理</h1>
      <el-input v-model="query.keyword" clearable placeholder="搜索姓名或读者编号" style="width: 260px" @keyup.enter="load" />
    </div>
    <el-table class="panel" :data="records" v-loading="loading">
      <el-table-column prop="readerNo" label="读者编号" width="150" />
      <el-table-column prop="name" label="姓名" width="120" />
      <el-table-column prop="phone" label="电话" width="150" />
      <el-table-column prop="department" label="院系/部门" min-width="180" />
      <el-table-column prop="maxBorrowCount" label="可借册数" width="100" />
      <el-table-column label="状态" width="100">
        <template #default="{ row }">
          <el-tag :type="row.status === 1 ? 'success' : 'info'">{{ row.status === 1 ? '正常' : '停用' }}</el-tag>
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
import { getReaders } from '../api'

const loading = ref(false)
const records = ref([])
const total = ref(0)
const query = reactive({ page: 1, size: 10, keyword: '' })

async function load() {
  loading.value = true
  try {
    const data = await getReaders(query)
    records.value = data.records || []
    total.value = data.total || 0
  } finally {
    loading.value = false
  }
}

onMounted(load)
</script>

