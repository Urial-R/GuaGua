<template>
  <div>
    <div style="display:flex;gap:16px;margin-bottom:16px">
      <h3>换座申请</h3>
      <el-button type="primary" @click="dialog.visible=true">申请换座</el-button>
    </div>
    <el-table :data="list" stripe v-loading="loading">
      <el-table-column prop="id" label="ID" width="70" />
      <el-table-column prop="fromReservationId" label="原预约" width="100" />
      <el-table-column prop="toSeatId" label="目标座位" width="100" />
      <el-table-column prop="reason" label="原因" />
      <el-table-column prop="status" label="状态" width="100">
        <template #default="{row}"><el-tag :type="row.status==='pending'?'warning':row.status==='approved'?'success':'danger'" size="small">{{ row.status==='pending'?'待审核':row.status==='approved'?'已通过':'已驳回' }}</el-tag></template>
      </el-table-column>
    </el-table>
    <el-dialog v-model="dialog.visible" title="申请换座" width="420px">
      <el-form>
        <el-form-item label="原预约ID"><el-input v-model.number="dialog.fromReservationId" /></el-form-item>
        <el-form-item label="目标座位ID"><el-input v-model.number="dialog.toSeatId" /></el-form-item>
        <el-form-item label="申请原因"><el-input v-model="dialog.reason" type="textarea" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialog.visible=false">取消</el-button>
        <el-button type="primary" @click="submit">提交</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive } from 'vue'
import { exchangeApi } from '../../api'
import { ElMessage } from 'element-plus'

const list = ref([])
const loading = ref(false)
const dialog = reactive({ visible: false, fromReservationId: null, toSeatId: null, reason: '' })

async function submit() {
  try {
    await exchangeApi.create({ fromReservationId: dialog.fromReservationId, toSeatId: dialog.toSeatId, reason: dialog.reason, idempotencyKey: `ex_${Date.now()}` })
    ElMessage.success('提交成功')
    dialog.visible = false
  } catch {}
}
</script>
