<template>
  <div>
    <h3 style="margin-bottom:16px">图书馆公告</h3>
    <el-timeline v-if="list.length" v-loading="loading">
      <el-timeline-item v-for="a in list" :key="a.id" :timestamp="a.createTime?.slice(0,16)" placement="top" :color="a.isPinned ? '#e6a23c' : '#409EFF'">
        <el-card shadow="hover">
          <div style="display:flex;align-items:center;gap:8px;margin-bottom:8px">
            <el-tag v-if="a.isPinned" type="warning" size="small">置顶</el-tag>
            <strong>{{ a.title }}</strong>
          </div>
          <div style="color:#606266;white-space:pre-wrap">{{ a.content }}</div>
          <div v-if="a.expireTime" style="font-size:12px;color:#c0c4cc;margin-top:8px">有效期至 {{ a.expireTime?.slice(0,16) }}</div>
        </el-card>
      </el-timeline-item>
    </el-timeline>
    <el-empty v-else description="暂无公告" />
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import request from '../../api'

const list = ref([])
const loading = ref(false)

onMounted(async () => {
  loading.value = true
  try { const r = await request.get('/announcements'); list.value = r.data || [] } catch {}
  loading.value = false
})
</script>
