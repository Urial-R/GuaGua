<template>
  <div>
    <div style="display:flex;gap:16px;margin-bottom:16px">
      <h3>区域座位管理</h3>
      <el-button type="primary" @click="openZoneDialog()">新增区域</el-button>
    </div>

    <el-tabs v-model="floorTab" @tab-change="loadZones">
      <el-tab-pane v-for="f in [1,2,3,4]" :key="f" :label="f+'F'" :name="String(f)" />
    </el-tabs>

    <div v-for="z in zones" :key="z.id" style="margin-bottom:20px;border:1px solid #ebeef5;border-radius:4px;overflow:hidden">
      <div style="display:flex;align-items:center;gap:12px;padding:12px 16px;background:#fafafa;border-bottom:1px solid #ebeef5">
        <strong>{{ z.name }}</strong>
        <el-tag size="small" :type="z.type==='study_room'?'warning':''">{{ z.type==='study_room'?'研讨室':'普通区' }}</el-tag>
        <el-tag size="small" :type="z.status?'success':'danger'">{{ z.status?'启用':'禁用' }}</el-tag>
        <span style="font-size:12px;color:#909399" v-if="z.type==='study_room'">最低{{ z.minPeople }}人</span>
        <span style="font-size:12px;color:#909399" v-if="seatCounts[z.id] !== undefined">{{ seatCounts[z.id] }}个座位</span>
        <div style="margin-left:auto;display:flex;gap:8px">
          <el-button size="small" @click="loadSeats(z)">{{ expandedZones.has(z.id) ? '收起座位' : '展开座位' }}</el-button>
          <el-button size="small" @click="openZoneDialog(z)">编辑</el-button>
          <el-button size="small" @click="toggleZone(z)">{{ z.status?'禁用':'启用' }}</el-button>
          <el-button size="small" type="danger" @click="removeZone(z.id)">删除</el-button>
        </div>
      </div>

      <!-- Seat grid -->
      <div v-if="expandedZones.has(z.id)" style="padding:12px 16px">
        <div v-if="zoneSeats[z.id]?.length" style="margin-bottom:10px;display:flex;gap:8px;align-items:center">
          <el-checkbox v-model="selectAll[z.id]" @change="toggleSelectAll(z.id)" :indeterminate="isIndeterminate(z.id)">全选</el-checkbox>
          <span style="font-size:12px;color:#909399">已选 {{ selectedIds[z.id]?.length || 0 }} 个</span>
          <el-button size="small" :disabled="!selectedIds[z.id]?.length" @click="batchSetStatus(z.id, 'active')">批量启用</el-button>
          <el-button size="small" :disabled="!selectedIds[z.id]?.length" @click="batchSetStatus(z.id, 'maint')">批量维护</el-button>
          <el-button size="small" :disabled="!selectedIds[z.id]?.length" @click="batchSetStatus(z.id, 'disabled')">批量禁用</el-button>
        </div>
        <div v-if="zoneSeats[z.id]?.length" :style="{ display:'grid', gridTemplateColumns:'repeat('+getCols(zoneSeats[z.id])+', 1fr)', gap:'3px', maxWidth:(getCols(zoneSeats[z.id])*55)+'px' }">
          <div v-for="s in zoneSeats[z.id]" :key="s.id"
            :class="['admin-seat-cell', seatStatusClass(s)]"
            @click="cycleSeatStatus(s)"
            :title="`${s.seatNumber} — ${seatStatusLabel(s)} (点击切换状态)`"
            style="cursor:pointer;height:28px;display:flex;align-items:center;justify-content:center;font-size:10px;border-radius:3px;color:#fff;position:relative">
            <el-checkbox
              v-model="selectedIds[z.id]"
              :value="s.id"
              @click.stop
              style="position:absolute;top:1px;left:2px;--el-checkbox-bg-color:transparent;--el-checkbox-input-width:10px;--el-checkbox-input-height:10px"
            />
            {{ s.seatNumber?.slice(-4) }}
          </div>
        </div>
        <div v-if="zoneSeats[z.id] && !zoneSeats[z.id].length" style="color:#909399;font-size:13px;padding:16px 0">该区域暂无座位</div>
      </div>
    </div>

    <!-- Zone dialog -->
    <el-dialog v-model="zoneDialog.visible" :title="zoneDialog.isEdit?'编辑区域':'新增区域'" width="400px">
      <el-form>
        <el-form-item label="名称"><el-input v-model="zoneDialog.form.name" /></el-form-item>
        <el-form-item label="楼层"><el-input-number v-model="zoneDialog.form.floor" :min="1" :max="4" /></el-form-item>
        <el-form-item label="类型"><el-select v-model="zoneDialog.form.type"><el-option label="普通区" value="normal" /><el-option label="研讨室" value="study_room" /></el-select></el-form-item>
        <el-form-item label="最低人数" v-if="zoneDialog.form.type==='study_room'"><el-input-number v-model="zoneDialog.form.minPeople" :min="2" /></el-form-item>
        <el-form-item label="描述"><el-input v-model="zoneDialog.form.description" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="zoneDialog.visible=false">取消</el-button>
        <el-button type="primary" @click="saveZone">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive } from 'vue'
import { zoneApi, seatApi } from '../../api'
import { ElMessage, ElMessageBox } from 'element-plus'

const zones = ref([])
const floorTab = ref('1')
const zoneDialog = reactive({ visible: false, isEdit: false, form: { name:'', floor:1, type:'normal', minPeople:2, description:'' }, editId: null })
const expandedZones = ref(new Set())
const zoneSeats = ref({})
const seatCounts = ref({})
const selectedIds = ref({})
const selectAll = ref({})

function getCols(seats) { return seats && seats.length ? Math.max(...seats.map(s => s.colNum)) : 10 }

function seatStatusClass(s) {
  if (s.status === 'active') return 'bg-active'
  if (s.status === 'maint') return 'bg-maint'
  return 'bg-disabled'
}

function seatStatusLabel(s) {
  if (s.status === 'active') return '可用'
  if (s.status === 'maint') return '维护中'
  return '已禁用'
}

function isIndeterminate(zoneId) {
  const sel = selectedIds.value[zoneId]
  const all = zoneSeats.value[zoneId]
  if (!sel || !all) return false
  return sel.length > 0 && sel.length < all.length
}

function toggleSelectAll(zoneId) {
  if (selectAll.value[zoneId]) {
    selectedIds.value[zoneId] = zoneSeats.value[zoneId].map(s => s.id)
  } else {
    selectedIds.value[zoneId] = []
  }
}

async function loadZones() {
  const r = await zoneApi.list(Number(floorTab.value))
  zones.value = r.data || []
  // Load seat counts for each zone
  for (const z of zones.value) {
    try {
      const seats = await seatApi.byZone(z.id)
      const seatData = seats.data || []
      seatCounts.value[z.id] = seatData.length
      zoneSeats.value[z.id] = seatData
      selectedIds.value[z.id] = []
      selectAll.value[z.id] = false
      expandedZones.value.add(z.id)
    } catch { seatCounts.value[z.id] = 0 }
  }
  expandedZones.value = new Set(expandedZones.value)
}

async function loadSeats(z) {
  if (expandedZones.value.has(z.id)) {
    expandedZones.value.delete(z.id)
    expandedZones.value = new Set(expandedZones.value)
    return
  }
  try {
    const r = await seatApi.byZone(z.id)
    zoneSeats.value[z.id] = r.data || []
    selectedIds.value[z.id] = []
    selectAll.value[z.id] = false
    expandedZones.value.add(z.id)
    expandedZones.value = new Set(expandedZones.value)
  } catch {}
}

async function cycleSeatStatus(s) {
  const next = { active: 'maint', maint: 'disabled', disabled: 'active' }
  const newStatus = next[s.status] || 'active'
  try {
    await seatApi.updateStatus(s.id, newStatus)
    s.status = newStatus
    ElMessage.success(`${s.seatNumber} → ${seatStatusLabel(s)}`)
  } catch {}
}

async function batchSetStatus(zoneId, status) {
  const ids = selectedIds.value[zoneId]
  if (!ids || !ids.length) return
  try {
    await seatApi.batchStatus(ids, status)
    const seats = zoneSeats.value[zoneId]
    if (seats) seats.forEach(s => { if (ids.includes(s.id)) s.status = status })
    selectedIds.value[zoneId] = []
    selectAll.value[zoneId] = false
    ElMessage.success(`已更新 ${ids.length} 个座位`)
  } catch {}
}

function openZoneDialog(row) {
  zoneDialog.isEdit = !!row
  zoneDialog.editId = row?.id
  if (row) Object.assign(zoneDialog.form, { name: row.name, floor: row.floor, type: row.type, minPeople: row.minPeople||2, description: row.description||'' })
  else Object.assign(zoneDialog.form, { name:'', floor:Number(floorTab.value), type:'normal', minPeople:2, description:'' })
  zoneDialog.visible = true
}

async function saveZone() {
  const f = zoneDialog.form
  try {
    if (zoneDialog.isEdit) await zoneApi.update(zoneDialog.editId, f)
    else await zoneApi.create(f)
    ElMessage.success('保存成功')
    zoneDialog.visible = false
    loadZones()
  } catch {}
}

async function toggleZone(row) { try { await zoneApi.updateStatus(row.id, row.status?0:1); loadZones() } catch {} }

async function removeZone(id) {
  try {
    await ElMessageBox.confirm('确定删除该区域及其所有座位？', '警告', { type: 'warning' })
    await zoneApi.remove(id)
    ElMessage.success('已删除')
    loadZones()
  } catch {}
}

loadZones()
</script>

<style scoped>
.bg-active { background: #67c23a; }
.bg-maint { background: #e6a23c; }
.bg-disabled { background: #f56c6c; }
</style>
