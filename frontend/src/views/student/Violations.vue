<template>
  <div>
    <h3 style="margin-bottom:16px">违规记录</h3>
    <el-table :data="list" stripe v-loading="loading">
      <el-table-column prop="id" label="ID" width="70" />
      <el-table-column prop="reason" label="违规原因" />
      <el-table-column prop="deductionPoints" label="扣分" width="80" />
      <el-table-column prop="createTime" label="时间" width="180" />
    </el-table>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { violationApi } from '../../api'

const list = ref([])
const loading = ref(false)
onMounted(async () => { loading.value = true; try { const r = await violationApi.my(); list.value = r.data || [] } finally { loading.value = false } })
</script>
