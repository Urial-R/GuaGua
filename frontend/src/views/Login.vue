<template>
  <div class="login-page">
    <div class="login-card">
      <h1>图书馆座位预约系统</h1>
      <el-radio-group v-model="loginType" style="margin-bottom:24px">
        <el-radio-button value="student">学生登录</el-radio-button>
        <el-radio-button value="admin">管理员登录</el-radio-button>
        <el-radio-button value="register">学生注册</el-radio-button>
      </el-radio-group>

      <el-form v-if="loginType === 'student'" @submit.prevent="handleStudentLogin">
        <el-form-item><el-input v-model="form.studentNo" placeholder="学号" /></el-form-item>
        <el-form-item><el-input v-model="form.password" type="password" placeholder="密码" show-password /></el-form-item>
        <el-form-item><el-button type="primary" @click="handleStudentLogin" :loading="loading" style="width:100%">登 录</el-button></el-form-item>
      </el-form>

      <el-form v-else-if="loginType === 'admin'" @submit.prevent="handleAdminLogin">
        <el-form-item><el-input v-model="form.username" placeholder="用户名" /></el-form-item>
        <el-form-item><el-input v-model="form.password" type="password" placeholder="密码" show-password /></el-form-item>
        <el-form-item><el-button type="primary" @click="handleAdminLogin" :loading="loading" style="width:100%">登 录</el-button></el-form-item>
      </el-form>

      <el-form v-else @submit.prevent="handleRegister">
        <el-form-item><el-input v-model="form.studentNo" placeholder="学号" /></el-form-item>
        <el-form-item><el-input v-model="form.name" placeholder="姓名" /></el-form-item>
        <el-form-item><el-input v-model="form.password" type="password" placeholder="密码" show-password /></el-form-item>
        <el-form-item><el-input v-model="form.phone" placeholder="手机号（选填）" /></el-form-item>
        <el-form-item><el-input v-model="form.email" placeholder="邮箱（选填）" /></el-form-item>
        <el-form-item><el-button type="success" @click="handleRegister" :loading="loading" style="width:100%">注 册</el-button></el-form-item>
      </el-form>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive } from 'vue'
import { useRouter } from 'vue-router'
import { useUserStore } from '../stores/user'
import { authApi } from '../api'
import { ElMessage } from 'element-plus'

const loginType = ref('student')
const loading = ref(false)
const form = reactive({ username: '', studentNo: '', name: '', password: '', phone: '', email: '' })
const router = useRouter()
const userStore = useUserStore()

async function handleStudentLogin() {
  loading.value = true
  try {
    const res = await authApi.studentLogin(form.studentNo, form.password)
    userStore.setLogin({ ...res.data, role: 'student' })
    ElMessage.success('登录成功')
    router.push('/student/map')
  } finally { loading.value = false }
}

async function handleAdminLogin() {
  loading.value = true
  try {
    const res = await authApi.adminLogin(form.username, form.password)
    userStore.setLogin({ ...res.data })
    ElMessage.success('登录成功')
    router.push('/admin/zones')
  } finally { loading.value = false }
}

async function handleRegister() {
  loading.value = true
  try {
    const res = await authApi.studentRegister({ studentNo: form.studentNo, name: form.name, password: form.password, phone: form.phone, email: form.email })
    userStore.setLogin({ ...res.data, role: 'student' })
    ElMessage.success('注册成功')
    router.push('/student/map')
  } finally { loading.value = false }
}
</script>

<style scoped>
.login-page { min-height: 100vh; display: flex; align-items: center; justify-content: center; background: linear-gradient(135deg, #667eea 0%, #764ba2 100%); }
.login-card { background: #fff; padding: 48px 40px; border-radius: 8px; width: 400px; box-shadow: 0 8px 32px rgba(0,0,0,.15); }
.login-card h1 { text-align: center; font-size: 22px; font-weight: 600; margin-bottom: 32px; color: #303133; }
</style>
