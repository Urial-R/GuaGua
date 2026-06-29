<template>
  <div>
    <div style="display:flex;gap:16px;margin-bottom:16px"><h3>公告管理</h3><el-button type="primary" @click="openDialog()">发布公告</el-button></div>
    <el-table :data="list" stripe v-loading="loading">
      <el-table-column prop="id" label="ID" width="70" />
      <el-table-column prop="title" label="标题" width="200" />
      <el-table-column prop="status" label="状态" width="100">
        <template #default="{row}">
          <el-tag :type="row.status==='published'?'success':row.status==='draft'?'info':'warning'" size="small">{{ row.status==='published'?'已发布':row.status==='draft'?'草稿':'已下架' }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="isPinned" label="置顶" width="70"><template #default="{row}"><el-tag v-if="row.isPinned" type="warning" size="small">是</el-tag><span v-else style="color:#c0c4cc">否</span></template></el-table-column>
      <el-table-column prop="createTime" label="发布" width="160" />
      <el-table-column label="操作" width="320">
        <template #default="{row}">
          <el-button size="small" @click="openDialog(row)">编辑</el-button>
          <el-button v-if="!row.isPinned" size="small" @click="togglePin(row, 1)">置顶</el-button>
          <el-button v-else size="small" @click="togglePin(row, 0)">取消置顶</el-button>
          <el-button size="small" @click="toggleStatus(row, row.status==='published'?'archived':'published')">{{ row.status==='published'?'下架':'发布' }}</el-button>
          <el-button size="small" type="danger" @click="remove(row.id)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog v-model="dialog.visible" :title="dialog.isEdit?'编辑公告':'发布公告'" width="520px">
      <el-form>
        <el-form-item label="标题"><el-input v-model="dialog.form.title" /></el-form-item>
        <el-form-item label="内容"><el-input v-model="dialog.form.content" type="textarea" rows="5" /></el-form-item>
        <el-form-item label="状态">
          <el-select v-model="dialog.form.status"><el-option label="发布" value="published" /><el-option label="草稿" value="draft" /></el-select>
        </el-form-item>
        <el-form-item label="有效期"><el-date-picker v-model="dialog.form.expireTime" type="datetime" placeholder="留空为永久" style="width:100%" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialog.visible=false">取消</el-button>
        <el-button type="primary" @click="save">保存</el-button>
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
const dialog = reactive({ visible: false, isEdit: false, editId: null, form: { title:'', content:'', status:'published', expireTime:null } })

async function load() { loading.value = true; try { const r = await request.get('/announcements/all'); list.value = r.data||[] } finally { loading.value = false } }

function openDialog(row) {
  dialog.isEdit = !!row
  dialog.editId = row?.id
  if (row) Object.assign(dialog.form, { title:row.title, content:row.content, status:row.status, expireTime:row.expireTime })
  else Object.assign(dialog.form, { title:'', content:'', status:'published', expireTime:null })
  dialog.visible = true
}

async function save() {
  try {
    if (dialog.isEdit) await request.put(`/announcements/${dialog.editId}`, dialog.form)
    else await request.post('/announcements', dialog.form)
    ElMessage.success('保存成功'); dialog.visible = false; load()
  } catch {}
}

async function togglePin(row, val) { try { await request.put(`/announcements/${row.id}/status`, { isPinned: val }); load() } catch {} }
async function toggleStatus(row, s) { try { await request.put(`/announcements/${row.id}/status`, { status: s }); load() } catch {} }
async function remove(id) { try { await request.delete(`/announcements/${id}`); load() } catch {} }

onMounted(load)
</script>
