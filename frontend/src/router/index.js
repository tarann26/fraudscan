import { createRouter, createWebHashHistory } from 'vue-router'
import AlertFeed from '../views/AlertFeed.vue'
import AlertDetail from '../views/AlertDetail.vue'

const routes = [
  { path: '/', component: AlertFeed },
  { path: '/alerts/:id', component: AlertDetail, props: true }
]

export default createRouter({
  history: createWebHashHistory(),
  routes
})
