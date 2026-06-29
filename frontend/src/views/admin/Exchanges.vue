<template>
  <div>
    <h3 style="margin-bottom:16px">换座审核</h3>
    <el-table :data="list" stripe v-loading="loading">
      <el-table-column prop="id" label="ID" width="70" />
      <el-table-column prop="studentName" label="学生" width="100" />
      <el-table-column prop="fromSeatNumber" label="原座位" width="120" />
      <el-table-column prop="toSeatNumber" label="目标座位" width="120" />
      <el-table-column prop="reason" label="原因" show-overflow-tooltip />
      <el-table-column label="操作" width="200">
        <template #default="{row}">
          <el-button size="small" type="success" @click="handle(row.id, 'approved')">通过</el-button>
          <el-button size="small" type="danger" @click="handle(row.id, 'rejected')">驳回</el-button>
        </template>
      </el-table-column>
    </el-table>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { exchangeApi } from '../../api'
import { ElMessage } from 'element-plus'
const list = ref([]); const loading = ref(false)
async function load() { loading.value = true; try { const r = await exchangeApi.pending(); list.value = r.data || [] } finally { loading.value = false } }
async function handle(id, status) { try { await exchangeApi.handle(id, { status, handleNote: '' }); ElMessage.success('处理完成'); load() } catch {} }
onMounted(load)
</script>
