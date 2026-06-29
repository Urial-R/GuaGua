<template>
  <div class="seat-map-page">
    <!-- Header Card -->
    <div class="header-card">
      <div class="header-left">
        <div class="floor-selector">
          <span class="label">楼层</span>
          <div class="floor-chips">
            <button v-for="f in [1,2,3,4]" :key="f"
              :class="['floor-chip', { active: currentFloor === f }]"
              @click="currentFloor = f; loadMap()">
              第{{ f }}层
            </button>
          </div>
        </div>
        <el-divider direction="vertical" />
        <div class="filter-group">
          <span class="label">设施筛选</span>
          <el-checkbox v-model="filter.power" @change="loadMap" :true-value="1" :false-value="0">⚡ 电源</el-checkbox>
          <el-checkbox v-model="filter.lamp" @change="loadMap" :true-value="1" :false-value="0">💡 台灯</el-checkbox>
          <el-checkbox v-model="filter.window" @change="loadMap" :true-value="1" :false-value="0">🪟 靠窗</el-checkbox>
        </div>
      </div>
      <div class="header-right">
        <div class="legend">
          <div class="legend-item"><span class="dot free"></span>空闲</div>
          <div class="legend-item"><span class="dot reserved"></span>已约</div>
          <div class="legend-item"><span class="dot favorited"></span>已收藏</div>
          <div class="legend-item"><span class="dot maint"></span>维护</div>
          <div class="legend-item"><span class="dot disabled"></span>禁用</div>
        </div>
      </div>
    </div>

    <!-- Zone Navigation -->
    <div class="zone-nav" v-if="zoneList.length > 1">
      <button
        v-for="z in zoneList" :key="z.zoneId"
        :class="['zone-tab', { active: activeZone === z.zoneId }]"
        @click="activeZone = activeZone === z.zoneId ? null : z.zoneId">
        <span class="zone-icon">{{ z.type === 'study_room' ? '🏠' : '📚' }}</span>
        <span class="zone-name">{{ z.zoneName }}</span>
        <span class="zone-count">{{ z.seats?.length || 0 }}座</span>
      </button>
    </div>

    <!-- Zone Cards -->
    <div v-for="z in filteredZones" :key="z.zoneId" class="zone-card">
      <div class="zone-card-header">
        <div class="zone-card-title">
          <span class="zone-card-icon">{{ z.type === 'study_room' ? '🏠' : '📚' }}</span>
          <span class="zone-card-name">{{ z.zoneName }}</span>
          <el-tag size="small" effect="plain" :type="z.type === 'study_room' ? 'warning' : ''">
            {{ z.type === 'study_room' ? '研讨室' : '自习区' }}
          </el-tag>
          <span class="zone-card-meta" v-if="z.type === 'study_room'">最低 {{ z.minPeople }} 人</span>
        </div>
        <div class="zone-card-stats">
          <span class="stat"><span class="stat-dot" style="background:#67c23a"></span>{{ freeCount(z) }} 空闲</span>
          <span class="stat"><span class="stat-dot" style="background:#409EFF"></span>{{ occupiedCount(z) }} 占用</span>
        </div>
      </div>

      <!-- Normal Zone Grid -->
      <div v-if="z.type !== 'study_room'" class="seat-grid" :style="{ gridTemplateColumns: 'repeat('+getCols(z.seats)+', 1fr)', maxWidth: (getCols(z.seats)*52)+'px' }">
        <div v-for="s in z.seats" :key="s.id"
          :class="['seat-cell', statusClass(s)]"
          @mouseenter="showTooltip($event, s)"
          @mouseleave="hideTooltip"
          @click="openReserve(s)">
          <span class="seat-num">{{ s.seatNumber?.slice(-4) }}</span>
          <span v-if="s.status === 'active' && s.reserveStatus !== 'reserved'"
            class="cell-star"
            :class="{ filled: favoritedSeatIds.has(s.id) }"
            @click.stop="toggleFavorite(s)">
            {{ favoritedSeatIds.has(s.id) ? '★' : '☆' }}
          </span>
        </div>
      </div>

      <!-- Study Room Grid -->
      <div v-else class="study-rooms">
        <div v-for="(room, ri) in studyRoomGroups(z.seats)" :key="ri" class="study-room-card">
          <div class="room-label">
            <span>🚪 研讨室 {{ ri + 1 }}</span>
            <span class="room-seats">{{ room.filter(s => s.status === 'active' && s.reserveStatus !== 'reserved').length }} / {{ room.length }} 可用</span>
          </div>
          <div class="room-grid" :style="{ gridTemplateColumns: 'repeat(4, 36px)' }">
            <div v-for="s in room" :key="s.id"
              :class="['seat-cell', statusClass(s)]"
              @mouseenter="showTooltip($event, s)"
              @mouseleave="hideTooltip"
              @click="openReserve(s)">
              {{ s.rowNum }}-{{ s.colNum }}
            </div>
          </div>
        </div>
      </div>
    </div>

    <!-- Empty State -->
    <div v-if="!filteredZones.length && zoneList.length" class="empty-state">
      <span class="empty-icon">🔍</span>
      <p>该楼层暂无匹配的区域</p>
    </div>

    <!-- Tooltip -->
    <Teleport to="body">
      <div v-if="tooltip.visible" class="seat-tooltip" :style="{ left: tooltip.x+'px', top: tooltip.y+'px' }"
        @mouseenter="tooltip.visible=true" @mouseleave="hideTooltip">
        <div class="tooltip-header">
          <strong class="tooltip-seat-num">{{ tooltip.data?.seatNumber }}</strong>
          <span class="tooltip-seat-type">{{ typeLabel(tooltip.data) }}</span>
        </div>
        <div class="tooltip-features" v-if="tooltip.data?.hasPower || tooltip.data?.hasLamp || tooltip.data?.isWindow">
          <span v-if="tooltip.data?.hasPower" class="feature-tag">⚡ 电源</span>
          <span v-if="tooltip.data?.hasLamp" class="feature-tag">💡 台灯</span>
          <span v-if="tooltip.data?.isWindow" class="feature-tag">🪟 靠窗</span>
        </div>
        <div class="tooltip-status">
          <span :class="'status-badge badge-' + (tooltip.data?.status === 'active' ? (tooltip.data?.reserveStatus === 'reserved' ? 'reserved' : 'free') : tooltip.data?.status)">
            {{ statusText(tooltip.data) }}
          </span>
        </div>
        <div class="tooltip-actions" v-if="tooltip.data?.status === 'active' && tooltip.data?.reserveStatus === 'free'">
          <button class="tooltip-fav-btn" @click.stop="toggleFavorite(tooltip.data)">
            {{ favoritedSeatIds.has(tooltip.data?.id) ? '★ 取消收藏' : '☆ 收藏座位' }}
          </button>
        </div>
      </div>
    </Teleport>

    <!-- Reserve Dialog -->
    <el-dialog v-model="reserveDialog.visible" title="预约座位" width="460px" :close-on-click-modal="false" class="reserve-dialog">
      <div class="dialog-seat-preview">
        <div class="preview-badge" :style="{ background: seatColor(reserveDialog.seat) }">
          {{ reserveDialog.seat?.seatNumber }}
        </div>
        <div class="preview-info">
          <div>{{ reserveDialog.seat?.seatNumber }}</div>
          <div class="preview-type">{{ typeLabel(reserveDialog.seat) }}</div>
          <div class="preview-features">
            <span v-if="reserveDialog.seat?.hasPower">⚡电源</span>
            <span v-if="reserveDialog.seat?.hasLamp">💡台灯</span>
            <span v-if="reserveDialog.seat?.isWindow">🪟靠窗</span>
          </div>
        </div>
      </div>

      <el-form label-width="70px" class="reserve-form">
        <el-form-item label="日期">
          <el-date-picker v-model="reserveDialog.date" type="date" placeholder="选择日期" style="width:100%"
            :disabled-date="d => d.getTime() < Date.now() - 86400000 || d.getTime() > Date.now() + 7 * 86400000" />
        </el-form-item>
        <el-form-item label="时间段">
          <div class="time-range">
            <el-time-select v-model="reserveDialog.startTime" :max-time="reserveDialog.endTime" placeholder="开始"
              start="08:00" end="22:00" step="00:30" />
            <span class="time-sep">—</span>
            <el-time-select v-model="reserveDialog.endTime" :min-time="reserveDialog.startTime" placeholder="结束"
              start="08:00" end="22:00" step="00:30" />
          </div>
        </el-form-item>
        <el-form-item v-if="reserveDialog.seat" label=" ">
          <el-button size="small" plain @click="toggleFavorite(reserveDialog.seat); reserveDialog.visible=false">
            {{ favoritedSeatIds.has(reserveDialog.seat.id) ? '★ 取消收藏' : '☆ 收藏此座位' }}
          </el-button>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="reserveDialog.visible=false">取消</el-button>
        <el-button type="primary" @click="doReserve" :loading="reserving">确认预约</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { seatApi, reservationApi, favoriteApi } from '../../api'
import { ElMessage } from 'element-plus'
import dayjs from 'dayjs'

const currentFloor = ref(1)
const filter = ref({ power: 0, lamp: 0, window: 0 })
const zoneList = ref([])
const activeZone = ref(null)
const tooltip = ref({ visible: false, x: 0, y: 0, data: null })
const favoritedSeatIds = ref(new Set())

const reserveDialog = ref({ visible: false, seat: null, date: '', startTime: '', endTime: '' })
const reserving = ref(false)

const filteredZones = computed(() => {
  if (!activeZone.value) return zoneList.value
  return zoneList.value.filter(z => z.zoneId === activeZone.value)
})

function freeCount(z) { return (z.seats || []).filter(s => s.status === 'active' && s.reserveStatus !== 'reserved').length }
function occupiedCount(z) { return (z.seats || []).filter(s => s.reserveStatus === 'reserved').length }

function statusClass(s) {
  if (s.status === 'maint') return 's-maint'
  if (s.status === 'disabled') return 's-disabled'
  if (s.reserveStatus === 'reserved') return 's-reserved'
  if (favoritedSeatIds.value.has(s.id)) return 's-favorited'
  return 's-free'
}

function seatColor(s) {
  if (!s) return '#909399'
  if (s.status === 'maint') return '#e6a23c'
  if (s.status === 'disabled') return '#909399'
  if (s.reserveStatus === 'reserved') return '#409EFF'
  if (favoritedSeatIds.value.has(s.id)) return '#F472B6'
  return '#67c23a'
}

function statusText(s) {
  if (!s) return ''
  if (s.status === 'maint') return '维护中'
  if (s.status === 'disabled') return '已禁用'
  if (s.reserveStatus === 'reserved') return '已被预约'
  return '空闲'
}

function typeLabel(s) {
  if (!s) return ''
  return s.seatType === 'carrel' ? '独立卡座' : s.seatType === 'double' ? '双人座' : '单人座'
}

function getCols(seats) { return seats && seats.length ? Math.max(...seats.map(s => s.colNum)) : 10 }

function studyRoomGroups(seats) {
  const groups = []
  for (let i = 0; i < seats.length; i += 8) groups.push(seats.slice(i, i + 8))
  return groups
}

let tooltipTimer = null
function showTooltip(e, s) {
  clearTimeout(tooltipTimer)
  tooltip.value = { visible: true, x: Math.min(e.clientX + 14, window.innerWidth - 200), y: Math.min(e.clientY + 14, window.innerHeight - 160), data: s }
}
function hideTooltip() {
  tooltipTimer = setTimeout(() => { tooltip.value.visible = false }, 150)
}

function openReserve(s) {
  if (s.status !== 'active' || s.reserveStatus === 'reserved') { ElMessage.warning(statusText(s)); return }
  reserveDialog.value = { visible: true, seat: s, date: dayjs().format('YYYY-MM-DD'), startTime: '', endTime: '' }
}

async function doReserve() {
  const d = reserveDialog.value
  if (!d.startTime || !d.endTime) { ElMessage.warning('请选择时间'); return }
  reserving.value = true
  try {
    await reservationApi.create({
      seatId: d.seat.id,
      startTime: `${d.date} ${d.startTime}:00`,
      endTime: `${d.date} ${d.endTime}:00`,
      idempotencyKey: `${d.seat.id}_${Date.now()}`
    })
    ElMessage.success('预约成功')
    d.visible = false
    loadMap()
  } finally { reserving.value = false }
}

async function toggleFavorite(s) {
  if (!s) return
  if (favoritedSeatIds.value.has(s.id)) {
    try {
      const res = await favoriteApi.my()
      const found = (res.data || []).find(f => f.seatId === s.id)
      if (found) { await favoriteApi.remove(found.id); favoritedSeatIds.value.delete(s.id); ElMessage.success('已取消收藏') }
    } catch {}
  } else {
    try { await favoriteApi.add(s.id); favoritedSeatIds.value.add(s.id); ElMessage.success('已收藏') } catch {}
  }
}

async function loadFavorites() {
  try { const res = await favoriteApi.my(); favoritedSeatIds.value = new Set((res.data || []).map(f => f.seatId)) } catch {}
}

async function loadMap() {
  const params = { floor: currentFloor.value }
  if (filter.value.power) params.hasPower = 1
  if (filter.value.lamp) params.hasLamp = 1
  if (filter.value.window) params.isWindow = 1
  const res = await seatApi.map(params)
  zoneList.value = res.data || []
  activeZone.value = null
}

onMounted(async () => { await loadMap(); await loadFavorites() })
</script>

<style scoped>
/* ===== Page ===== */
.seat-map-page { padding: 4px 0; }

/* ===== Header Card ===== */
.header-card {
  display: flex; align-items: center; justify-content: space-between; flex-wrap: wrap; gap: 14px;
  padding: 16px 20px; margin-bottom: 16px;
  background: #fff; border-radius: 12px; box-shadow: 0 1px 4px rgba(0,0,0,.06);
  border: 1px solid #f0f0f0;
}
.header-left { display: flex; align-items: center; gap: 14px; flex-wrap: wrap; }
.header-right { display: flex; align-items: center; }
.label { font-size: 12px; color: #909399; margin-right: 6px; font-weight: 500; }

/* Floor chips */
.floor-chips { display: flex; gap: 6px; }
.floor-chip {
  padding: 4px 14px; border-radius: 20px; border: 1px solid #e4e7ed; background: #fff;
  font-size: 13px; color: #606266; cursor: pointer; transition: all .2s;
}
.floor-chip:hover { border-color: #409EFF; color: #409EFF; }
.floor-chip.active { background: #409EFF; color: #fff; border-color: #409EFF; }

/* Filter */
.filter-group { display: flex; align-items: center; gap: 6px; }

/* Legend */
.legend { display: flex; gap: 14px; flex-wrap: wrap; }
.legend-item { display: flex; align-items: center; gap: 5px; font-size: 12px; color: #606266; }
.dot { width: 10px; height: 10px; border-radius: 3px; flex-shrink: 0; }
.dot.free { background: #67c23a; }
.dot.reserved { background: #409EFF; }
.dot.favorited { background: #F472B6; }
.dot.maint { background: #e6a23c; }
.dot.disabled { background: #909399; }

/* ===== Zone Nav ===== */
.zone-nav { display: flex; gap: 8px; margin-bottom: 16px; flex-wrap: wrap; }
.zone-tab {
  display: flex; align-items: center; gap: 6px; padding: 7px 14px;
  border-radius: 8px; border: 1px solid #e4e7ed; background: #fff;
  font-size: 13px; color: #606266; cursor: pointer; transition: all .2s;
}
.zone-tab:hover { border-color: #409EFF; box-shadow: 0 2px 8px rgba(64,158,255,.12); }
.zone-tab.active { border-color: #409EFF; background: #ecf5ff; color: #409EFF; font-weight: 600; }
.zone-icon { font-size: 14px; }
.zone-count { font-size: 11px; color: #909399; }

/* ===== Zone Card ===== */
.zone-card {
  margin-bottom: 20px; background: #fff; border-radius: 12px;
  box-shadow: 0 1px 6px rgba(0,0,0,.05); border: 1px solid #f0f0f0; overflow: hidden;
}
.zone-card-header {
  display: flex; align-items: center; justify-content: space-between; flex-wrap: wrap; gap: 8px;
  padding: 14px 20px; background: #fafbfc; border-bottom: 1px solid #f0f0f0;
}
.zone-card-title { display: flex; align-items: center; gap: 8px; }
.zone-card-icon { font-size: 18px; }
.zone-card-name { font-size: 15px; font-weight: 600; color: #303133; }
.zone-card-meta { font-size: 12px; color: #909399; }
.zone-card-stats { display: flex; gap: 12px; }
.stat { display: flex; align-items: center; gap: 4px; font-size: 12px; color: #606266; }
.stat-dot { width: 8px; height: 8px; border-radius: 50%; }

/* ===== Seat Grid ===== */
.seat-grid {
  display: grid; gap: 4px; padding: 16px 20px;
  justify-content: center; margin: 0 auto;
}

/* ===== Seat Cell ===== */
.seat-cell {
  width: 100%; aspect-ratio: 1; min-height: 36px; display: flex; align-items: center; justify-content: center;
  gap: 1px; font-size: 10px; font-weight: 500; border-radius: 6px;
  cursor: pointer; transition: all .18s ease; position: relative;
  user-select: none; overflow: hidden;
}
.seat-cell::after {
  content: ''; position: absolute; inset: 0; border-radius: 6px;
  background: linear-gradient(135deg, rgba(255,255,255,.15) 0%, transparent 60%);
  pointer-events: none;
}
.seat-cell:hover { transform: scale(1.15); z-index: 10; box-shadow: 0 4px 16px rgba(0,0,0,.18); }
.seat-num { position: relative; z-index: 1; }
.s-free { background: linear-gradient(135deg, #67c23a, #85ce61); color: #fff; }
.s-reserved { background: linear-gradient(135deg, #409EFF, #66b1ff); color: #fff; }
.s-favorited { background: linear-gradient(135deg, #F472B6, #f9a8d4); color: #fff; }
.s-maint { background: linear-gradient(135deg, #e6a23c, #ebb563); color: #fff; pointer-events: none; opacity: .7; }
.s-disabled { background: linear-gradient(135deg, #909399, #b4b7bd); color: #fff; pointer-events: none; opacity: .6; }

/* Cell star */
.cell-star { font-size: 12px; line-height: 1; cursor: pointer; opacity: .4; transition: all .15s; position: relative; z-index: 2; }
.cell-star:hover { opacity: 1; transform: scale(1.3); }
.cell-star.filled { opacity: 1; text-shadow: 0 0 6px rgba(255,255,255,.6); }

/* ===== Study Rooms ===== */
.study-rooms { display: flex; gap: 16px; flex-wrap: wrap; padding: 16px 20px; }
.study-room-card {
  border: 1px solid #e4e7ed; border-radius: 10px; padding: 12px;
  background: #fafbfc; transition: box-shadow .2s;
}
.study-room-card:hover { box-shadow: 0 2px 10px rgba(0,0,0,.06); }
.room-label {
  display: flex; justify-content: space-between; align-items: center;
  font-size: 13px; font-weight: 600; color: #303133; margin-bottom: 10px;
}
.room-seats { font-size: 11px; font-weight: 400; color: #67c23a; }
.room-grid { display: grid; gap: 4px; }

/* ===== Empty State ===== */
.empty-state { text-align: center; padding: 60px 0; color: #c0c4cc; }
.empty-icon { font-size: 48px; display: block; margin-bottom: 12px; }

/* ===== Tooltip ===== */
.seat-tooltip {
  position: fixed; z-index: 10000;
  background: rgba(30,30,36,.94); backdrop-filter: blur(10px);
  color: #fff; padding: 14px 16px; border-radius: 10px;
  font-size: 13px; pointer-events: auto; box-shadow: 0 8px 30px rgba(0,0,0,.3);
  min-width: 160px; border: 1px solid rgba(255,255,255,.08);
}
.tooltip-header { display: flex; align-items: center; gap: 8px; margin-bottom: 8px; }
.tooltip-seat-num { font-size: 15px; }
.tooltip-seat-type { font-size: 11px; color: #b0b0b8; }
.tooltip-features { display: flex; gap: 6px; flex-wrap: wrap; margin-bottom: 8px; }
.feature-tag { font-size: 11px; padding: 2px 8px; border-radius: 10px; background: rgba(255,255,255,.1); color: #e0e0e0; }
.tooltip-status { margin-bottom: 10px; }
.status-badge { font-size: 11px; padding: 3px 10px; border-radius: 10px; }
.badge-free { background: rgba(103,194,58,.25); color: #85ce61; }
.badge-reserved { background: rgba(64,158,255,.25); color: #66b1ff; }
.badge-maint { background: rgba(230,162,60,.25); color: #ebb563; }
.badge-disabled { background: rgba(144,147,153,.25); color: #b4b7bd; }
.tooltip-actions { border-top: 1px solid rgba(255,255,255,.1); padding-top: 10px; }
.tooltip-fav-btn {
  background: none; border: 1px solid rgba(255,255,255,.2); color: #ffd04b;
  padding: 4px 12px; border-radius: 6px; font-size: 12px; cursor: pointer; transition: all .15s;
  width: 100%;
}
.tooltip-fav-btn:hover { background: rgba(255,208,75,.1); border-color: #ffd04b; }

/* ===== Dialog ===== */
.dialog-seat-preview { display: flex; gap: 14px; padding: 12px 14px; background: #fafbfc; border-radius: 10px; margin-bottom: 16px; align-items: center; }
.preview-badge {
  width: 52px; height: 52px; border-radius: 10px; display: flex; align-items: center; justify-content: center;
  color: #fff; font-size: 12px; font-weight: 600; flex-shrink: 0;
}
.preview-info { font-size: 14px; font-weight: 600; color: #303133; }
.preview-type { font-size: 12px; color: #909399; font-weight: 400; margin-top: 2px; }
.preview-features { font-size: 11px; color: #606266; margin-top: 6px; display: flex; gap: 8px; }
.time-range { display: flex; align-items: center; gap: 8px; }
.time-sep { color: #909399; }
</style>