<template>
  <div>
    <h3 style="margin-bottom:16px">收藏座位</h3>
    <el-table :data="list" stripe v-loading="loading">
      <el-table-column prop="seatNumber" label="座位编号" width="140" />
      <el-table-column prop="zoneName" label="区域" width="180" />
      <el-table-column prop="floor" label="楼层" width="80" />
      <el-table-column label="设施" width="160">
        <template #default="{row}">
          <span v-if="row.hasPower">电源 </span><span v-if="row.hasLamp">台灯 </span><span v-if="row.isWindow">靠窗</span>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="120">
        <template #default="{row}">
          <el-button size="small" type="danger" @click="remove(row.id)">取消收藏</el-button>
        </template>
      </el-table-column>
    </el-table>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { favoriteApi } from '../../api'
import { ElMessage } from 'element-plus'

const list = ref([])
const loading = ref(false)

async function load() { loading.value = true; try { const r = await favoriteApi.my(); list.value = r.data || [] } finally { loading.value = false } }

async function remove(id) { try { await favoriteApi.remove(id); ElMessage.success('已取消'); load() } catch {} }

onMounted(load)
</script>
