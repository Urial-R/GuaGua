<template>
  <div>
    <h3 style="margin-bottom:16px">学生管理</h3>
    <el-table :data="list" stripe v-loading="loading">
      <el-table-column prop="id" label="ID" width="70" />
      <el-table-column prop="studentNo" label="学号" width="120" />
      <el-table-column prop="name" label="姓名" width="100" />
      <el-table-column prop="status" label="状态" width="80"><template #default="{row}"><el-tag :type="row.status==='normal'?'success':'danger'" size="small">{{ row.status }}</el-tag></template></el-table-column>
      <el-table-column prop="creditScore" label="信用分" width="80" />
      <el-table-column label="操作" width="240">
        <template #default="{row}">
          <el-button size="small" @click="toggleBan(row)">{{ row.status==='normal'?'封禁':'解封' }}</el-button>
          <el-button size="small" @click="editCredit(row)">调分</el-button>
        </template>
      </el-table-column>
    </el-table>
    <el-dialog v-model="creditDialog.visible" title="调整信用分" width="300px">
      <el-input-number v-model="creditDialog.score" :min="0" :max="200" />
      <template #footer><el-button @click="creditDialog.visible=false">取消</el-button><el-button type="primary" @click="saveCredit">保存</el-button></template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive } from 'vue'
import { adminApi } from '../../api'
import { ElMessage } from 'element-plus'
import request from '../../api'

const list = ref([]); const loading = ref(false)
const creditDialog = reactive({ visible: false, id: null, score: 100 })

async function load() {
  loading.value = true
  try { const r = await request.get('/admin/students/list'); list.value = r.data || [] } catch {}
  loading.value = false
}

async function toggleBan(row) { try { await adminApi.banStudent(row.id); load() } catch {} }
function editCredit(row) { creditDialog.visible = true; creditDialog.id = row.id; creditDialog.score = row.creditScore }
async function saveCredit() { try { await adminApi.updateCredit(creditDialog.id, creditDialog.score); ElMessage.success('已更新'); creditDialog.visible=false; load() } catch {} }

load()
</script>
