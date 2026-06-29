<template>
  <div>
    <h3 style="margin-bottom:16px">预约管理</h3>
    <el-table :data="list" stripe v-loading="loading">
      <el-table-column prop="id" label="ID" width="70" />
      <el-table-column prop="seatNumber" label="座位" width="120" />
      <el-table-column prop="studentName" label="学生" width="100" />
      <el-table-column prop="studentNo" label="学号" width="120" />
      <el-table-column label="时间" width="200"><template #default="{row}">{{ row.startTime?.slice(0,16) }} ~ {{ row.endTime?.slice(11,16) }}</template></el-table-column>
      <el-table-column prop="status" label="状态" width="100">
        <template #default="{row}"><el-tag size="small">{{ row.status }}</el-tag></template>
      </el-table-column>
    </el-table>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { reservationApi } from '../../api'
const list = ref([]); const loading = ref(false)
onMounted(async () => { loading.value = true; try { const r = await reservationApi.all({ page:1, size:100 }); list.value = r.data || [] } finally { loading.value = false } })
</script>
