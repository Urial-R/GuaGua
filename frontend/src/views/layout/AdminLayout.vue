<template>
  <el-container style="min-height:100vh">
    <el-aside width="220px" style="background:#304156">
      <div style="height:56px;display:flex;align-items:center;justify-content:center;color:#fff;font-size:18px;font-weight:600;border-bottom:1px solid rgba(255,255,255,.1)">管理后台</div>
      <el-menu :default-active="$route.path" router background-color="#304156" text-color="#bfcbd9" active-text-color="#409EFF" style="border:none">
        <el-menu-item index="/admin/zones">区域座位管理</el-menu-item>
        <el-menu-item index="/admin/reservations">预约管理</el-menu-item>
        <el-menu-item index="/admin/announcements">公告管理</el-menu-item>
        <el-menu-item index="/admin/reports">举报审核</el-menu-item>
        <el-menu-item index="/admin/feedback">反馈处理</el-menu-item>
        <el-menu-item index="/admin/exchanges">换座审核</el-menu-item>
        <el-menu-item index="/admin/violations">违规管理</el-menu-item>
        <el-menu-item index="/admin/students">学生管理</el-menu-item>
        <el-menu-item index="/admin/stats">数据统计</el-menu-item>
        <el-menu-item index="/admin/logs">操作日志</el-menu-item>
        <el-menu-item v-if="userStore.isSuper()" index="/admin/admins">管理员管理</el-menu-item>
        <el-menu-item v-if="userStore.isSuper()" index="/admin/config">系统配置</el-menu-item>
      </el-menu>
    </el-aside>
    <el-container>
      <el-header style="background:#fff;border-bottom:1px solid #e4e7ed;display:flex;align-items:center;justify-content:flex-end;padding:0 24px;height:56px">
        <span style="color:#909399;margin-right:12px">{{ userStore.name }} ({{ userStore.role === 'super' ? '超级管理员' : '馆管员' }})</span>
        <el-button text @click="handleLogout">退出</el-button>
      </el-header>
      <el-main style="padding:24px;background:#f5f7fa">
        <router-view />
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup>
import { useRouter } from 'vue-router'
import { useUserStore } from '../../stores/user'

const userStore = useUserStore()
const router = useRouter()

function handleLogout() {
  userStore.logout()
  router.push('/login')
}
</script>
