import { createRouter, createWebHashHistory } from 'vue-router'
import HomePage from '../views/HomePage.vue'
import BookList from '../views/BookList.vue'
import BookDetail from '../views/BookDetail.vue'
import CartPage from '../views/CartPage.vue'
import CheckoutPage from '../views/CheckoutPage.vue'
import OrderPage from '../views/OrderPage.vue'
import AccountView from '../components/AccountView.vue'
import AdminPage from '../views/AdminPage.vue'
import FavoritesPage from '../views/FavoritesPage.vue'
import NotFound from '../views/NotFound.vue'
import { state, openLogin, toast } from '../store.js'

const routes = [
  { path: '/', name: 'home', component: HomePage },
  { path: '/books', name: 'books', component: BookList },
  { path: '/books/:id', name: 'book-detail', component: BookDetail },
  { path: '/cart', name: 'cart', component: CartPage },
  { path: '/checkout', name: 'checkout', component: CheckoutPage, meta: { requiresAuth: true } },
  { path: '/orders', name: 'orders', component: OrderPage, meta: { requiresAuth: true } },
  { path: '/favorites', name: 'favorites', component: FavoritesPage, meta: { requiresAuth: true } },
  { path: '/account', name: 'account', component: AccountView },
  { path: '/admin', name: 'admin', component: AdminPage, meta: { requiresAdmin: true } },
  { path: '/:pathMatch(.*)*', name: 'not-found', component: NotFound },
]

const router = createRouter({
  history: createWebHashHistory(),
  routes,
  scrollBehavior() {
    return { top: 0 }
  },
})

// 全局前置守卫：登录鉴权 + 管理员权限
router.beforeEach((to) => {
  if (to.meta.requiresAuth && !state.loggedIn) {
    toast('请先登录后再继续操作')
    openLogin()
    return false
  }
  if (to.meta.requiresAdmin && !state.isAdmin) {
    toast('需要管理员权限，请先在登录弹窗开启管理员模式')
    return { path: '/' }
  }
  return true
})

export default router
