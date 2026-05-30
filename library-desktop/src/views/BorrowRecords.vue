<template>
  <div class="page">
    <div class="page-heading">
      <h1>借阅记录</h1>
      <div class="toolbar">
        <el-input v-model="query.keyword" clearable placeholder="搜索读者、图书或借阅号" style="width: 280px" @keyup.enter="load" />
        <el-button v-if="!isReader" type="primary" @click="openBorrowDialog">新增借阅</el-button>
      </div>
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
      <el-table-column v-if="!isReader" label="操作" width="220" fixed="right">
        <template #default="{ row }">
          <el-button size="small" :disabled="!isOpen(row.status)" @click="returnRecord(row)">归还</el-button>
          <el-button size="small" :disabled="row.status !== 0" @click="renewRecord(row)">续借</el-button>
          <el-button size="small" type="danger" plain :disabled="!isOpen(row.status)" @click="markLost(row)">遗失</el-button>
        </template>
      </el-table-column>
    </el-table>
    <div class="pager">
      <el-pagination layout="prev, pager, next, total" :total="total" :page-size="query.size" v-model:current-page="query.page" @current-change="load" />
    </div>

    <el-dialog v-model="borrowDialogVisible" title="新增借阅" width="520px">
      <el-form :model="borrowForm" label-width="92px">
        <el-form-item label="读者">
          <el-select v-model="borrowForm.readerId" filterable placeholder="选择读者" style="width: 100%">
            <el-option
              v-for="reader in readerOptions"
              :key="reader.id"
              :label="`${reader.readerNo} - ${reader.name}`"
              :value="reader.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="可借副本">
          <el-select
            v-model="borrowForm.copyId"
            filterable
            remote
            reserve-keyword
            placeholder="搜索书名、ISBN 或副本号"
            :remote-method="loadCopyOptions"
            :loading="copyLoading"
            style="width: 100%"
          >
            <el-option
              v-for="copy in copyOptions"
              :key="copy.id"
              :label="`${copy.copyNo} - ${copy.bookTitle}`"
              :value="copy.id"
            >
              <span>{{ copy.copyNo }} - {{ copy.bookTitle }}</span>
              <span class="option-extra">{{ copy.shelfCode }}</span>
            </el-option>
          </el-select>
        </el-form-item>
        <el-form-item label="借阅天数">
          <el-input-number v-model="borrowForm.days" :min="1" :max="180" />
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="borrowForm.remark" maxlength="255" show-word-limit />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="borrowDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitBorrow">确认借阅</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  createBorrowRecord,
  getAvailableCopies,
  getBorrowRecords,
  getReaders,
  markBorrowRecordLost,
  renewBorrowRecord,
  returnBorrowRecord
} from '../api'

const currentUser = JSON.parse(localStorage.getItem('user') || 'null')
const isReader = currentUser?.role === 3
const loading = ref(false)
const submitting = ref(false)
const copyLoading = ref(false)
const records = ref([])
const total = ref(0)
const query = reactive({ page: 1, size: 10, keyword: '' })
const borrowDialogVisible = ref(false)
const readerOptions = ref([])
const copyOptions = ref([])
const borrowForm = reactive({ readerId: null, copyId: null, days: 30, remark: '' })
const statusText = (status) => ['借阅中', '已归还', '逾期', '遗失'][status] || '未知'
const statusType = (status) => ['warning', 'success', 'danger', 'info'][status] || 'info'
const isOpen = (status) => status === 0 || status === 2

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

async function openBorrowDialog() {
  resetBorrowForm()
  borrowDialogVisible.value = true
  await Promise.all([loadReaderOptions(), loadCopyOptions('')])
}

async function loadReaderOptions() {
  const data = await getReaders({ page: 1, size: 100 })
  readerOptions.value = data.records || []
}

async function loadCopyOptions(keyword) {
  copyLoading.value = true
  try {
    copyOptions.value = await getAvailableCopies({ keyword })
  } finally {
    copyLoading.value = false
  }
}

function resetBorrowForm() {
  borrowForm.readerId = null
  borrowForm.copyId = null
  borrowForm.days = 30
  borrowForm.remark = ''
}

async function submitBorrow() {
  if (!borrowForm.readerId || !borrowForm.copyId) {
    ElMessage.warning('请选择读者和可借副本')
    return
  }
  submitting.value = true
  try {
    await createBorrowRecord(borrowForm)
    ElMessage.success('借阅办理成功')
    borrowDialogVisible.value = false
    await load()
  } finally {
    submitting.value = false
  }
}

async function returnRecord(row) {
  try {
    await ElMessageBox.confirm(`确认归还借阅号 ${row.borrowNo}？`, '归还确认', { type: 'warning' })
    await returnBorrowRecord(row.id, { remark: '前端归还操作' })
    ElMessage.success('归还成功')
    await load()
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') {
      throw error
    }
  }
}

async function renewRecord(row) {
  await renewBorrowRecord(row.id, { days: 30, remark: '续借30天' })
  ElMessage.success('续借成功')
  await load()
}

async function markLost(row) {
  try {
    await ElMessageBox.confirm(`确认将借阅号 ${row.borrowNo} 标记为遗失？`, '遗失处理', { type: 'warning' })
    await markBorrowRecordLost(row.id, { remark: '前端遗失处理' })
    ElMessage.success('已标记遗失')
    await load()
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') {
      throw error
    }
  }
}

onMounted(load)
</script>
