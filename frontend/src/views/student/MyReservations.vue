<template>
  <div>
    <h3 style="margin-bottom:16px">我的预约</h3>
    <el-table :data="list" stripe v-loading="loading">
      <el-table-column prop="id" label="ID" width="70" />
      <el-table-column prop="seatNumber" label="座位" width="120" />
      <el-table-column prop="zoneName" label="区域" width="140" />
      <el-table-column label="时间" width="200">
        <template #default="{row}">{{ row.startTime?.slice(0,16) }} ~ {{ row.endTime?.slice(11,16) }}</template>
      </el-table-column>
      <el-table-column prop="status" label="状态" width="100">
        <template #default="{row}">
          <el-tag :type="statusTag(row.status)" size="small">{{ statusMap[row.status] }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="240">
        <template #default="{row}">
          <el-button v-if="row.status==='pending'" size="small" type="primary" @click="checkin(row.id)">签到</el-button>
          <el-button v-if="row.status==='checked_in'" size="small" type="warning" @click="handleExtend(row)">续座</el-button>
          <el-button v-if="row.status==='pending'||row.status==='checked_in'" size="small" @click="cancel(row.id)">取消</el-button>
        </template>
      </el-table-column>
    </el-table>
    <el-dialog v-model="extendDialog.visible" title="续座" width="300px">
      <el-input-number v-model="extendDialog.minutes" :min="30" :max="60" :step="30" /> 分钟
      <template #footer>
        <el-button @click="extendDialog.visible=false">取消</el-button>
        <el-button type="primary" @click="doExtend">确认</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { reservationApi } from '../../api'
import { ElMessage, ElMessageBox } from 'element-plus'

const list = ref([])
const loading = ref(false)
const extendDialog = ref({ visible: false, id: null, minutes: 30 })
const statusMap = { pending: '待签到', checked_in: '已签到', completed: '已完成', cancelled: '已取消', auto_cancelled: '系统取消' }

function statusTag(s) {
  return s === 'pending' ? 'warning' : s === 'checked_in' ? 'success' : s === 'completed' ? 'info' : 'danger'
}

async function load() {
  loading.value = true
  try { const res = await reservationApi.my(); list.value = res.data || [] } finally { loading.value = false }
}

async function checkin(id) {
  try { await reservationApi.checkin(id); ElMessage.success('签到成功'); load() } catch {}
}

async function cancel(id) {
  try { await ElMessageBox.confirm('确定取消此预约？', '确认'); await reservationApi.cancel(id); ElMessage.success('已取消'); load() } catch {}
}

function handleExtend(row) { extendDialog.value = { visible: true, id: row.id, minutes: 30 } }

async function doExtend() {
  try {
    await reservationApi.extend(extendDialog.value.id, extendDialog.value.minutes, `extend_${Date.now()}`)
    ElMessage.success('续座成功')
    extendDialog.value.visible = false
    load()
  } catch {}
}

onMounted(load)
</script>
