<template>
  <div>
    <h3 style="margin-bottom:16px">违规管理</h3>
    <el-table :data="list" stripe v-loading="loading">
      <el-table-column prop="id" label="ID" width="70" />
      <el-table-column prop="studentName" label="学生" width="100" />
      <el-table-column prop="studentNo" label="学号" width="120" />
      <el-table-column prop="reason" label="原因" />
      <el-table-column prop="deductionPoints" label="扣分" width="80" />
      <el-table-column prop="createTime" label="时间" width="180" />
    </el-table>
    <h4 style="margin:24px 0 12px">违规排名</h4>
    <el-table :data="stats" stripe>
      <el-table-column prop="studentName" label="学生" />
      <el-table-column prop="count" label="违规次数" />
    </el-table>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { violationApi } from '../../api'
const list = ref([]); const stats = ref([]); const loading = ref(false)
onMounted(async () => {
  loading.value = true
  try { const [r1, r2] = await Promise.all([violationApi.all(), violationApi.stats()]); list.value = r1.data||[]; stats.value = r2.data||[] } catch {}
  loading.value = false
})
</script>
