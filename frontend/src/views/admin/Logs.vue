<template>
  <div>
    <h3 style="margin-bottom:16px">操作日志</h3>
    <el-table :data="list" stripe v-loading="loading">
      <el-table-column prop="id" label="ID" width="70" />
      <el-table-column prop="operatorType" label="角色" width="80" />
      <el-table-column prop="operatorId" label="操作者ID" width="100" />
      <el-table-column prop="action" label="动作" width="140" />
      <el-table-column prop="targetType" label="目标类型" width="100" />
      <el-table-column prop="targetId" label="目标ID" width="80" />
      <el-table-column prop="detail" label="详情" show-overflow-tooltip />
      <el-table-column prop="createTime" label="时间" width="180" />
    </el-table>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { adminApi } from '../../api'
const list = ref([]); const loading = ref(false)
onMounted(async () => { loading.value = true; try { const r = await adminApi.logs(1,50); list.value = r.data || [] } finally { loading.value = false } })
</script>
