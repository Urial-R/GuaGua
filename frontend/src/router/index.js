import { createRouter, createWebHistory } from 'vue-router'

const routes = [
  { path: '/login', name: 'Login', component: () => import('../views/Login.vue') },
  {
    path: '/student',
    component: () => import('../views/layout/StudentLayout.vue'),
    meta: { role: 'student' },
    children: [
      { path: 'map', name: 'SeatMap', component: () => import('../views/student/SeatMap.vue') },
      { path: 'my', name: 'MyReservations', component: () => import('../views/student/MyReservations.vue') },
      { path: 'favorites', name: 'Favorites', component: () => import('../views/student/Favorites.vue') },
      { path: 'announcements', name: 'Announcements', component: () => import('../views/student/Announcements.vue') },
      { path: 'messages', name: 'Messages', component: () => import('../views/student/Messages.vue') },
      { path: 'feedback', name: 'Feedback', component: () => import('../views/student/Feedback.vue') },
      { path: 'reports', name: 'Reports', component: () => import('../views/student/Reports.vue') },
      { path: 'violations', name: 'Violations', component: () => import('../views/student/Violations.vue') },
      { path: 'exchanges', name: 'Exchanges', component: () => import('../views/student/Exchanges.vue') }
    ]
  },
  {
    path: '/admin',
    component: () => import('../views/layout/AdminLayout.vue'),
    meta: { role: 'admin' },
    children: [
      { path: 'zones', name: 'AdminZones', component: () => import('../views/admin/Zones.vue') },
      { path: 'reservations', name: 'AdminReservations', component: () => import('../views/admin/Reservations.vue') },
      { path: 'announcements', name: 'AdminAnnouncements', component: () => import('../views/admin/Announcements.vue') },
      { path: 'reports', name: 'AdminReports', component: () => import('../views/admin/Reports.vue') },
      { path: 'feedback', name: 'AdminFeedback', component: () => import('../views/admin/FeedbackAdmin.vue') },
      { path: 'exchanges', name: 'AdminExchanges', component: () => import('../views/admin/Exchanges.vue') },
      { path: 'violations', name: 'AdminViolations', component: () => import('../views/admin/Violations.vue') },
      { path: 'students', name: 'AdminStudents', component: () => import('../views/admin/Students.vue') },
      { path: 'stats', name: 'AdminStats', component: () => import('../views/admin/Stats.vue') },
      { path: 'logs', name: 'AdminLogs', component: () => import('../views/admin/Logs.vue') },
      { path: 'admins', name: 'AdminList', component: () => import('../views/admin/AdminList.vue') },
      { path: 'config', name: 'AdminConfig', component: () => import('../views/admin/Config.vue') }
    ]
  },
  { path: '/:pathMatch(.*)*', redirect: '/login' }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

router.beforeEach((to, from, next) => {
  const token = localStorage.getItem('token')
  const role = localStorage.getItem('role')
  if (to.path === '/login') {
    if (token) {
      return next(role === 'student' ? '/student/map' : '/admin/zones')
    }
    return next()
  }
  if (!token) return next('/login')
  if (to.meta.role === 'admin' && role === 'student') return next('/student/map')
  if (to.meta.role === 'student' && role !== 'student') return next('/admin/zones')
  next()
})

export default router
