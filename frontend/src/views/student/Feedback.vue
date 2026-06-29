<template>
  <div>
    <div style="display:flex;gap:16px;margin-bottom:16px">
      <h3>意见反馈</h3>
      <el-button type="primary" @click="dialog.visible=true">提交反馈</el-button>
    </div>
    <el-table :data="list" stripe v-loading="loading">
      <el-table-column prop="title" label="标题" width="200" />
      <el-table-column prop="content" label="内容" show-overflow-tooltip />
      <el-table-column prop="reply" label="回复" show-overflow-tooltip>
        <template #default="{row}"><span v-if="row.reply" style="color:#67c23a">{{ row.reply }}</span><span v-else style="color:#c0c4cc">待回复</span></template>
      </el-table-column>
      <el-table-column prop="status" label="状态" width="100">
        <template #default="{row}"><el-tag :type="row.status==='pending'?'info':row.status==='replied'?'success':'warning'" size="small">{{ row.status==='pending'?'待处理':row.status==='replied'?'已回复':'已归档' }}</el-tag></template>
      </el-table-column>
    </el-table>
    <el-dialog v-model="dialog.visible" title="提交反馈" width="420px">
      <el-form>
        <el-form-item label="标题"><el-input v-model="dialog.title" placeholder="简要说一下你想反馈什么" /></el-form-item>
        <el-form-item label="内容"><el-input v-model="dialog.content" type="textarea" rows="4" placeholder="请详细描述..." /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialog.visible=false">取消</el-button>
        <el-button type="primary" @click="submit">提交</el-button>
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
const dialog = reactive({ visible: false, title: '', content: '' })

async function load() { loading.value = true; try { const r = await request.get('/feedback/my'); list.value = r.data || [] } finally { loading.value = false } }

async function submit() {
  try {
    await request.post('/feedback', { title: dialog.title, content: dialog.content })
    ElMessage.success('提交成功')
    dialog.visible = false
    dialog.title = ''
    dialog.content = ''
    load()
  } catch {}
}

onMounted(load)
</script>
