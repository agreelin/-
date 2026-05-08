import { createRouter, createWebHistory } from 'vue-router'
import LoginView from '@/views/auth/LoginView.vue'
import RegisterView from '@/views/auth/RegisterView.vue'
import HomeView from '@/views/home/HomeView.vue'
import NoteListView from '@/views/notes/NoteListView.vue'
import NoteEditView from '@/views/notes/NoteEditView.vue'
import NoteDetailView from '@/views/notes/NoteDetailView.vue'
import TrashView from '@/views/notes/TrashView.vue'
import GraphView from '@/views/graph/GraphView.vue'
import SearchView from '@/views/search/SearchView.vue'
import WebSearchView from '@/views/search/WebSearchView.vue'
import SettingsView from '@/views/settings/SettingsView.vue'
import ProfileSettings from '@/views/settings/ProfileSettings.vue'
import AppearanceSettings from '@/views/settings/AppearanceSettings.vue'
import AiSettings from '@/views/settings/AiSettings.vue'
import BackupSettings from '@/views/settings/BackupSettings.vue'
import AdminLoginView from '@/views/admin/AdminLoginView.vue'
import AdminDashboardView from '@/views/admin/AdminDashboardView.vue'
import AdminUsersView from '@/views/admin/AdminUsersView.vue'
import AdminLogsView from '@/views/admin/AdminLogsView.vue'
import AdminBackupsView from '@/views/admin/AdminBackupsView.vue'

const routes = [
  { path: '/login', component: LoginView, meta: { layout: 'auth', title: '登录' } },
  { path: '/register', component: RegisterView, meta: { layout: 'auth', title: '注册' } },
  { path: '/admin/login', component: AdminLoginView, meta: { layout: 'blank', title: '管理员登录' } },
  {
    path: '/admin',
    meta: { requiresAdminAuth: true, layout: 'admin' },
    children: [
      { path: '', redirect: '/admin/dashboard' },
      { path: 'dashboard', component: AdminDashboardView, meta: { title: '管理概览' } },
      { path: 'users', component: AdminUsersView, meta: { title: '用户管理' } },
      { path: 'logs', component: AdminLogsView, meta: { title: '操作日志' } },
      { path: 'backups', component: AdminBackupsView, meta: { title: '日志备份' } },
    ],
  },
  {
    path: '/',
    meta: { requiresAuth: true, layout: 'app' },
    children: [
      { path: '', redirect: '/home' },
      { path: 'home', component: HomeView, meta: { title: '首页' } },
      { path: 'notes', component: NoteListView, meta: { title: '笔记' } },
      { path: 'favorites', component: NoteListView, meta: { title: '收藏笔记', favoritesOnly: true } },
      { path: 'notes/new', component: NoteEditView, meta: { title: '新建笔记' } },
      { path: 'notes/:id', component: NoteDetailView, meta: { title: '笔记详情' } },
      { path: 'notes/:id/edit', component: NoteEditView, meta: { title: '编辑笔记' } },
      { path: 'trash', component: TrashView, meta: { title: '回收站' } },
      { path: 'graph', component: GraphView, meta: { title: '知识图谱', layout: 'blank' } },
      { path: 'search', component: SearchView, meta: { title: '搜索笔记' } },
      { path: 'web-search', component: WebSearchView, meta: { title: '网页搜索' } },
      {
        path: 'settings',
        component: SettingsView,
        meta: { title: '设置' },
        children: [
          { path: '', redirect: '/settings/profile' },
          { path: 'profile', component: ProfileSettings },
          { path: 'appearance', component: AppearanceSettings },
          { path: 'ai', component: AiSettings },
          { path: 'backup', component: BackupSettings },
        ],
      },
    ],
  },
  { path: '/:pathMatch(.*)*', redirect: '/home' },
]

const router = createRouter({
  history: createWebHistory(),
  routes,
})

router.beforeEach((to, from, next) => {
  const token = localStorage.getItem('xueji_token')
  const adminToken = localStorage.getItem('xueji_admin_token')
  if (to.meta.requiresAdminAuth && !adminToken) {
    next('/admin/login')
    return
  }
  if (to.path === '/admin/login' && adminToken) {
    next('/admin/dashboard')
    return
  }
  if (to.meta.requiresAuth && !token) {
    next('/login')
    return
  }
  if ((to.path === '/login' || to.path === '/register') && token) {
    next('/home')
    return
  }
  next()
})

router.afterEach((to) => {
  const title = to.meta.title ? `${to.meta.title} - 学迹` : '学迹'
  document.title = title
})

export default router
