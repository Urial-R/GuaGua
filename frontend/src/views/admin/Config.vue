<template>
  <div>
    <h3 style="margin-bottom:16px">系统配置</h3>
    <el-table :data="list" stripe v-loading="loading">
      <el-table-column prop="configKey" label="配置键" width="200" />
      <el-table-column prop="configValue" label="配置值" width="120" />
      <el-table-column prop="valueType" label="类型" width="80" />
      <el-table-column prop="description" label="说明" />
      <el-table-column label="操作" width="120"><template #default="{row}"><el-button size="small" @click="edit(row)">修改</el-button></template></el-table-column>
    </el-table>
    <el-dialog v-model="editDialog.visible" title="修改配置" width="300px">
      <el-input v-model="editDialog.value" />
      <template #footer><el-button @click="editDialog.visible=false">取消</el-button><el-button type="primary" @click="save">保存</el-button></template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { adminApi } from '../../api'
import { ElMessage } from 'element-plus'

const list = ref([]); const loading = ref(false)
const editDialog = reactive({ visible: false, key: '', value: '' })

async function load() { loading.value = true; try { const r = await adminApi.config(); list.value = r.data||[] } finally { loading.value = false } }

function edit(row) { editDialog.visible = true; editDialog.key = row.configKey; editDialog.value = row.configValue }

async function save() {
  try { await adminApi.updateConfig(editDialog.key, editDialog.value); ElMessage.success('已保存'); editDialog.visible=false; load() } catch {}
}

onMounted(load)
</script>
