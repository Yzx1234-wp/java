import { createRouter, createWebHistory } from 'vue-router'
import Login from '../views/Login.vue'
import Register from '../views/Register.vue'
import Home from '../views/Home.vue'
import Characters from '../views/Characters.vue'
// 全服排行榜 · 战力 / 积分 / 境界 / 天骄
import Leaderboard from '../views/Leaderboard.vue'
import Realms from '../views/Realms.vue'
import Quests from '../views/Quests.vue'
import Shop from '../views/Shop.vue'
import Auction from '../views/Auction.vue'
import Cultivation from '../views/Cultivation.vue'
import Friends from '../views/Friends.vue'
import Chat from '../views/Chat.vue'
import Battle from '../views/Battle.vue'
import Daily from '../views/Daily.vue'
import Profile from '../views/Profile.vue'
import AdminLogin from '../views/admin/AdminLogin.vue'
import AdminLayout from '../views/admin/AdminLayout.vue'
import AdminDashboard from '../views/admin/Dashboard.vue'
import AdminGongfa from '../views/admin/GongfaManage.vue'
import AdminCharacters from '../views/admin/CharacterManage.vue'
import AdminRealms from '../views/admin/RealmManage.vue'
import AdminQuests from '../views/admin/QuestManage.vue'
import AdminShop from '../views/admin/ShopManage.vue'
import AdminAuction from '../views/admin/AuctionManage.vue'
import AdminCultivations from '../views/admin/CultivationManage.vue'
import AdminUsers from '../views/admin/UserManage.vue'

const routes = [
  { path: '/', redirect: '/login' },
  { path: '/login', name: 'login', component: Login },
  { path: '/register', name: 'register', component: Register },
  { path: '/home', name: 'home', component: Home },
  // 大荒人物志 · 人物介绍页
  { path: '/characters', name: 'characters', component: Characters },
  // 全服排行榜 · 战力 / 积分 / 境界 / 天骄（天骄双栏含人物志实力榜）
  { path: '/leaderboard', name: 'leaderboard', component: Leaderboard },
  // 大荒秘境录 · 秘境首页
  { path: '/realms', name: 'realms', component: Realms },
  // 大荒悬赏榜 · 任务接取页
  { path: '/quests', name: 'quests', component: Quests },
  // 大荒宝库 · 商店兑换（积分换丹药/法宝/武器/高级功法）
  { path: '/shop', name: 'shop', component: Shop },
  // 万宝拍卖行 · 积分竞拍（倒计时竞价 / 冻结积分 / 截拍自动结算）
  { path: '/auction', name: 'auction', component: Auction },
  // 修炼境界 · 问道台（参悟 / 吐纳 / 渡劫破境）
  { path: '/cultivation', name: 'cultivation', component: Cultivation },
  // 大荒交友录 · 好友（添加好友 / 论道私聊页）
  { path: '/friends', name: 'friends', component: Friends },
  // 论道台 · 与好友私信聊天
  { path: '/friends/chat', name: 'chat', component: Chat },
  // 大荒斗法 · 回合制对战（功法技能 / 武器杀技 / 丹药助战）
  { path: '/battle', name: 'battle', component: Battle },
  // 每日签到 · 日常任务（签到发奖 / 任务引导玩遍模块）
  { path: '/daily', name: 'daily', component: Daily },
  // 我的主页 · 修士名帖（积分/任务/秘境/成就/动态）
  { path: '/profile', name: 'profile', component: Profile },
  // 后台管理：登录页 + 六模块控制台
  { path: '/admin/login', name: 'adminLogin', component: AdminLogin },
  {
    path: '/admin',
    component: AdminLayout,
    children: [
      { path: '', redirect: '/admin/dashboard' },
      { path: 'dashboard', name: 'adminDashboard', component: AdminDashboard, meta: { title: '数据概览' } },
      { path: 'gongfa', name: 'adminGongfa', component: AdminGongfa, meta: { title: '功法管理' } },
      { path: 'characters', name: 'adminCharacters', component: AdminCharacters, meta: { title: '人物管理' } },
      { path: 'realms', name: 'adminRealms', component: AdminRealms, meta: { title: '秘境管理' } },
      { path: 'quests', name: 'adminQuests', component: AdminQuests, meta: { title: '悬赏任务' } },
      { path: 'shop', name: 'adminShop', component: AdminShop, meta: { title: '兑换商店' } },
      { path: 'auction', name: 'adminAuction', component: AdminAuction, meta: { title: '拍卖专场' } },
      { path: 'cultivations', name: 'adminCultivations', component: AdminCultivations, meta: { title: '修炼境界' } },
      { path: 'users', name: 'adminUsers', component: AdminUsers, meta: { title: '修士账号' } }
    ]
  },
  // 兜底：未知路径回登录页
  { path: '/:pathMatch(.*)*', redirect: '/login' }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

// 未登录（无 token）访问前台页面跳回登录；后台页面需要独立的 admin token
const NEED_TOKEN = ['/home', '/characters', '/leaderboard', '/realms', '/quests', '/shop', '/auction', '/cultivation', '/friends', '/friends/chat', '/battle', '/daily', '/profile']
router.beforeEach((to) => {
  if (NEED_TOKEN.includes(to.path) && !localStorage.getItem('ss_token')) {
    return '/login'
  }
  if (to.path.startsWith('/admin') && to.name !== 'adminLogin' && !localStorage.getItem('ss_admin_token')) {
    return '/admin/login'
  }
})

export default router
