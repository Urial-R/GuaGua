<template>
  <div>
    <div style="display:flex;gap:16px;margin-bottom:16px">
      <h3>消息中心</h3>
      <el-button @click="readAll">全部已读</el-button>
    </div>
    <el-table :data="list" stripe v-loading="loading" row-class-name="msg-row">
      <el-table-column prop="title" label="标题" width="200">
        <template #default="{row}"><span :style="{ fontWeight: row.isRead ? 'normal' : 'bold' }">{{ row.title }}</span></template>
      </el-table-column>
      <el-table-column prop="content" label="内容" show-overflow-tooltip />
      <el-table-column prop="type" label="类型" width="100">
        <template #default="{row}"><el-tag size="small">{{ row.type }}</el-tag></template>
      </el-table-column>
      <el-table-column prop="createTime" label="时间" width="180" />
      <el-table-column label="操作" width="80">
        <template #default="{row}">
          <el-button v-if="!row.isRead" size="small" text @click="read(row.id)">已读</el-button>
        </template>
      </el-table-column>
    </el-table>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { messageApi } from '../../api'
import { ElMessage } from 'element-plus'

const list = ref([])
const loading = ref(false)

async function load() { loading.value = true; try { const r = await messageApi.list(); list.value = r.data || [] } finally { loading.value = false } }
async function read(id) { try { await messageApi.read(id); load() } catch {} }
async function readAll() { try { await messageApi.readAll(); ElMessage.success('已全部标记已读'); load() } catch {} }
onMounted(load)
</script>
