<template>
  <div>
    <div style="display:flex;gap:16px;margin-bottom:16px"><h3>管理员管理</h3><el-button type="primary" @click="dialog.visible=true">新增管理员</el-button></div>
    <el-table :data="list" stripe v-loading="loading">
      <el-table-column prop="id" label="ID" width="70" />
      <el-table-column prop="username" label="用户名" width="140" />
      <el-table-column prop="name" label="姓名" width="100" />
      <el-table-column prop="role" label="角色" width="100"><template #default="{row}"><el-tag size="small">{{ row.role==='super'?'超级管理员':'馆管员' }}</el-tag></template></el-table-column>
      <el-table-column label="操作" width="100"><template #default="{row}"><el-button size="small" type="danger" @click="remove(row.id)">删除</el-button></template></el-table-column>
    </el-table>
    <el-dialog v-model="dialog.visible" title="新增管理员" width="380px">
      <el-form>
        <el-form-item label="用户名"><el-input v-model="dialog.form.username" /></el-form-item>
        <el-form-item label="姓名"><el-input v-model="dialog.form.name" /></el-form-item>
        <el-form-item label="密码"><el-input v-model="dialog.form.password" type="password" /></el-form-item>
        <el-form-item label="角色"><el-select v-model="dialog.form.role"><el-option label="超级管理员" value="super" /><el-option label="馆管员" value="normal" /></el-select></el-form-item>
      </el-form>
      <template #footer><el-button @click="dialog.visible=false">取消</el-button><el-button type="primary" @click="add">确认</el-button></template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { adminApi } from '../../api'
import { ElMessage } from 'element-plus'

const list = ref([]); const loading = ref(false)
const dialog = reactive({ visible: false, form: { username:'', name:'', password:'', role:'normal' } })

async function load() { loading.value = true; try { const r = await adminApi.admins(); list.value = r.data||[] } finally { loading.value = false } }

async function add() {
  try { await adminApi.addAdmin(dialog.form); ElMessage.success('添加成功'); dialog.visible=false; load() } catch {}
}

async function remove(id) { try { await adminApi.deleteAdmin(id); load() } catch {} }

onMounted(load)
</script>
