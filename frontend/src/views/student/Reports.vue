<template>
  <div>
    <div style="display:flex;gap:16px;margin-bottom:16px">
      <h3>举报管理</h3>
      <el-button type="primary" @click="dialog.visible=true">提交举报</el-button>
    </div>
    <el-table :data="list" stripe v-loading="loading">
      <el-table-column prop="id" label="ID" width="70" />
      <el-table-column prop="targetResId" label="目标预约" width="100" />
      <el-table-column prop="reason" label="原因" width="140" />
      <el-table-column prop="status" label="状态" width="100">
        <template #default="{row}"><el-tag :type="row.status==='pending'?'warning':row.status==='approved'?'success':'danger'" size="small">{{ row.status==='pending'?'待处理':row.status==='approved'?'已通过':'已驳回' }}</el-tag></template>
      </el-table-column>
      <el-table-column prop="handleNote" label="处理备注" />
    </el-table>
    <el-dialog v-model="dialog.visible" title="提交举报" width="420px">
      <el-form>
        <el-form-item label="目标预约ID"><el-input v-model.number="dialog.targetResId" /></el-form-item>
        <el-form-item label="举报原因">
          <el-select v-model="dialog.reason" placeholder="选择原因" style="width:100%" filterable allow-create>
            <el-option label="恶意占座" value="恶意占座" />
            <el-option label="超时滞留" value="超时滞留" />
            <el-option label="虚假预约" value="虚假预约" />
            <el-option label="物品占座" value="物品占座" />
            <el-option label="大声喧哗" value="大声喧哗" />
            <el-option label="损坏设施" value="损坏设施" />
            <el-option label="其他违规行为" value="其他违规行为" />
          </el-select>
        </el-form-item>
        <el-form-item label="详细描述"><el-input v-model="dialog.description" type="textarea" rows="3" placeholder="请描述具体情况..." /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialog.visible=false">取消</el-button>
        <el-button type="primary" @click="submitReport">提交</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { reportApi } from '../../api'
import { ElMessage } from 'element-plus'

const list = ref([])
const loading = ref(false)
const dialog = reactive({ visible: false, targetResId: null, reason: '', description: '' })

async function load() { loading.value = true; try { const r = await reportApi.my(); list.value = r.data || [] } finally { loading.value = false } }

async function submitReport() {
  if (!dialog.reason) { ElMessage.warning('请选择或输入举报原因'); return }
  try {
    await reportApi.create({ targetResId: dialog.targetResId, reason: dialog.reason, description: dialog.description, idempotencyKey: `rpt_${Date.now()}` })
    ElMessage.success('提交成功')
    dialog.visible = false
    dialog.reason = ''
    dialog.description = ''
    load()
  } catch {}
}

onMounted(load)
</script>
