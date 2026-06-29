import { defineStore } from 'pinia'
import { ref } from 'vue'

export const useUserStore = defineStore('user', () => {
  const token = ref(localStorage.getItem('token') || '')
  const role = ref(localStorage.getItem('role') || '')
  const name = ref(localStorage.getItem('name') || '')
  const id = ref(localStorage.getItem('userId') || '')

  function setLogin(data) {
    token.value = data.token
    role.value = data.role || 'student'
    name.value = data.name
    id.value = String(data.id)
    localStorage.setItem('token', data.token)
    localStorage.setItem('role', data.role || 'student')
    localStorage.setItem('name', data.name || '')
    localStorage.setItem('userId', String(data.id))
  }

  function logout() {
    token.value = ''
    role.value = ''
    name.value = ''
    id.value = ''
    localStorage.clear()
  }

  function isAdmin() { return role.value === 'super' || role.value === 'normal' }
  function isSuper() { return role.value === 'super' }

  return { token, role, name, id, setLogin, logout, isAdmin, isSuper }
})
