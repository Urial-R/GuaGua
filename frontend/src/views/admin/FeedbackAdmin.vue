<template>
  <div>
    <h3 style="margin-bottom:16px">反馈管理</h3>
    <el-table :data="list" stripe v-loading="loading">
      <el-table-column prop="id" label="ID" width="70" />
      <el-table-column prop="studentName" label="学生" width="100" />
      <el-table-column prop="studentNo" label="学号" width="120" />
      <el-table-column prop="title" label="标题" width="180" show-overflow-tooltip />
      <el-table-column prop="content" label="内容" show-overflow-tooltip />
      <el-table-column prop="status" label="状态" width="80">
        <template #default="{row}"><el-tag :type="row.status==='pending'?'info':row.status==='replied'?'success':'warning'" size="small">{{ row.status==='pending'?'待处理':row.status==='replied'?'已回复':'已归档' }}</el-tag></template>
      </el-table-column>
      <el-table-column label="操作" width="160">
        <template #default="{row}">
          <el-button v-if="row.status==='pending'" size="small" type="primary" @click="openReply(row)">回复</el-button>
          <el-button v-if="row.status==='replied'" size="small" @click="archive(row.id)">归档</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog v-model="replyDialog.visible" title="回复反馈" width="420px">
      <p style="margin-bottom:12px;color:#909399">学生: {{ replyDialog.studentName }} | {{ replyDialog.title }}</p>
      <el-input v-model="replyDialog.reply" type="textarea" rows="4" placeholder="输入回复内容..." />
      <template #footer>
        <el-button @click="replyDialog.visible=false">取消</el-button>
        <el-button type="primary" @click="doReply">回复</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import request from '../../api'
import { ElMessage } from 'element-plus'

const list = ref([])
const loading = ref(false)
const replyDialog = reactive({ visible: false, id: null, studentName: '', title: '', reply: '' })

async function load() { loading.value = true; try { const r = await request.get('/feedback/all'); list.value = r.data||[] } finally { loading.value = false } }

function openReply(row) { replyDialog.visible = true; replyDialog.id = row.id; replyDialog.studentName = row.studentName; replyDialog.title = row.title; replyDialog.reply = '' }

async function doReply() {
  try { await request.put(`/feedback/${replyDialog.id}/reply`, { reply: replyDialog.reply }); ElMessage.success('已回复'); replyDialog.visible = false; load() } catch {}
}

async function archive(id) { try { await request.put(`/feedback/${id}/archive`); ElMessage.success('已归档'); load() } catch {} }

onMounted(load)
</script>