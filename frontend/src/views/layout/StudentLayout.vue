<template>
  <el-container style="min-height:100vh">
    <el-header style="background:#fff;border-bottom:1px solid #e4e7ed;display:flex;align-items:center;justify-content:space-between;padding:0 24px;height:56px">
      <div style="display:flex;align-items:center;gap:16px">
        <h2 style="font-size:18px;font-weight:600;color:#303133">图书馆座位预约</h2>
        <el-menu mode="horizontal" :default-active="$route.path" router style="border:none">
          <el-menu-item index="/student/map">座位地图</el-menu-item>
          <el-menu-item index="/student/my">我的预约</el-menu-item>
          <el-menu-item index="/student/favorites">收藏</el-menu-item>
          <el-menu-item index="/student/announcements">公告</el-menu-item>
          <el-menu-item index="/student/messages">消息<el-badge :value="unreadCount" v-if="unreadCount" style="margin-left:4px" /></el-menu-item>
          <el-menu-item index="/student/feedback">反馈</el-menu-item>
          <el-menu-item index="/student/reports">举报</el-menu-item>
          <el-menu-item index="/student/violations">违规</el-menu-item>
          <el-menu-item index="/student/exchanges">换座</el-menu-item>
        </el-menu>
      </div>
      <div style="display:flex;align-items:center;gap:12px">
        <span style="color:#909399">{{ userStore.name }}</span>
        <el-button text @click="handleLogout">退出</el-button>
      </div>
    </el-header>
    <el-main style="padding:24px">
      <router-view />
    </el-main>
  </el-container>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { useUserStore } from '../../stores/user'
import { messageApi } from '../../api'

const userStore = useUserStore()
const router = useRouter()
const unreadCount = ref(0)

onMounted(async () => {
  try { const res = await messageApi.unreadCount(); unreadCount.value = res.data?.count || 0 } catch {}
})

function handleLogout() {
  userStore.logout()
  router.push('/login')
}
</script>
