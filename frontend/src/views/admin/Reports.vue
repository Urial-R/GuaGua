<template>
  <div>
    <h3 style="margin-bottom:16px">举报审核</h3>
    <el-table :data="list" stripe v-loading="loading">
      <el-table-column prop="id" label="ID" width="70" />
      <el-table-column prop="reporterName" label="举报人" width="100" />
      <el-table-column prop="targetResId" label="目标预约" width="100" />
      <el-table-column prop="reason" label="原因" width="140" />
      <el-table-column prop="description" label="详情" show-overflow-tooltip />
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
import { reportApi } from '../../api'
import { ElMessage } from 'element-plus'
const list = ref([]); const loading = ref(false)
async function load() { loading.value = true; try { const r = await reportApi.pending(); list.value = r.data || [] } finally { loading.value = false } }
async function handle(id, status) { try { await reportApi.handle(id, { status, handleNote: status==='approved'?'举报属实':'证据不足' }); ElMessage.success('处理完成'); load() } catch {} }
onMounted(load)
</script>
