# Task 5: Vue.js Analyst Dashboard

## System Overview

Task 5 builds the single-page analyst dashboard using Vue 3. The app uses Pinia for alert state management, Vue Router for navigation between the live feed and detail views, and Axios for REST API communication with the Spring Boot backend. The dashboard allows analysts to view paginated alerts, inspect per-claim score breakdowns, and resolve open alerts. This task depends only on Task 1 (frontend scaffold) and consumes the REST API contract defined in Task 4.

## Files to Implement

### frontend/src/main.js

**Responsibilities:**
- Bootstrap Vue 3 application
- Install router (Vue Router), store (Pinia), and mount to `#app`

**Public Interface:**
```js
import { createApp } from 'vue'
import { createPinia } from 'pinia'
import App from './App.vue'
import router from './router/index.js'

const app = createApp(App)
app.use(createPinia())
app.use(router)
app.mount('#app')
```

**Dependencies:**
- `router/index.js`
- `stores/alerts.js` (used by views, not directly imported in main.js)

---

### frontend/src/router/index.js

**Responsibilities:**
- Define two routes: `/` → `AlertFeed.vue`, `/alerts/:id` → `AlertDetail.vue`
- Use `createRouter` with `createWebHashHistory` (hash mode for simpler Docker serving)

**Public Interface:**
```js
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
```

**Dependencies:**
- `views/AlertFeed.vue`
- `views/AlertDetail.vue`

---

### frontend/src/stores/alerts.js

**Responsibilities:**
- Pinia store managing alert state: list of alerts, current alert detail, loading flag, error message
- Actions: `fetchAlerts(severity, page)`, `fetchAlertById(id)`, `resolveAlert(id)`
- All Axios calls target `/api/alerts` and `/api/claims`

**Public Interface:**
```js
import { defineStore } from 'pinia'
import axios from 'axios'

export const useAlertsStore = defineStore('alerts', {
  state: () => ({
    alerts: [],           // Array of AlertEvent objects
    currentAlert: null,   // Single AlertEvent for detail view
    loading: false,
    error: null,
    totalPages: 0,
    currentPage: 0,
  }),

  actions: {
    /**
     * Fetch paginated alerts, optionally filtered by severity ('LOW'|'MEDIUM'|'HIGH'|null).
     * Updates this.alerts, this.totalPages, this.currentPage.
     */
    async fetchAlerts(severity = null, page = 0) { ... },

    /**
     * Fetch a single alert by UUID. Updates this.currentAlert.
     */
    async fetchAlertById(id) { ... },

    /**
     * PATCH /api/alerts/{id}/resolve. Updates the alert in this.alerts and this.currentAlert.
     */
    async resolveAlert(id) { ... },
  }
})
```

**Dependencies:**
- `axios` (npm package)
- REST API: `GET /api/alerts?severity=&page=`, `GET /api/alerts/{id}` (if implemented), `PATCH /api/alerts/{id}/resolve`

---

### frontend/src/views/AlertFeed.vue

**Responsibilities:**
- Display paginated list of alerts, each showing VIN, severity badge, composite score, status, and createdAt
- Severity filter dropdown (ALL / LOW / MEDIUM / HIGH)
- Pagination controls (previous/next page)
- Each alert row links to `/alerts/:id`
- On mount, calls `alertsStore.fetchAlerts()`

**Public Interface:**
```vue
<script setup>
import { ref, onMounted } from 'vue'
import { useAlertsStore } from '../stores/alerts.js'

const store = useAlertsStore()
const severityFilter = ref(null)

onMounted(() => store.fetchAlerts())

function applyFilter() { store.fetchAlerts(severityFilter.value, 0) }
function nextPage() { store.fetchAlerts(severityFilter.value, store.currentPage + 1) }
function prevPage() { store.fetchAlerts(severityFilter.value, store.currentPage - 1) }
</script>
```

**Dependencies:**
- `stores/alerts.js`
- Vue Router `<RouterLink>`

---

### frontend/src/views/AlertDetail.vue

**Responsibilities:**
- Display full details for a single alert: VIN, severity, composite score, status, createdAt, resolvedAt
- Render `ScoreBreakdown` component with breakdown data
- "Resolve" button that calls `resolveAlert(id)` and updates UI on success
- Back link to `/`

**Public Interface:**
```vue
<script setup>
import { onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { useAlertsStore } from '../stores/alerts.js'
import ScoreBreakdown from '../components/ScoreBreakdown.vue'

const props = defineProps({ id: String })
const store = useAlertsStore()

onMounted(() => store.fetchAlertById(props.id))
</script>
```

**Dependencies:**
- `stores/alerts.js`
- `components/ScoreBreakdown.vue`
- Vue Router `useRoute`

---

### frontend/src/components/ScoreBreakdown.vue

**Responsibilities:**
- Accept `alert` prop (AlertEvent object with optional `scoreBreakdowns` array)
- Render a table or list showing each rule name and its partial score
- Show composite score total

**Public Interface:**
```vue
<script setup>
defineProps({
  alert: {
    type: Object,  // { compositeScore: Number, severity: String, scoreBreakdowns: [{ ruleName, partialScore }] }
    required: true
  }
})
</script>
```

**Dependencies:**
- No store dependencies — pure presentational component

## Dependency Contracts (Read-Only)

### From task-4: REST API contract

```
POST   /api/claims
  Body: { vin: string, repairCost: number, daysSinceLoss: number }
  Response 201: AlertEvent

GET    /api/alerts?severity=HIGH&page=0
  Response 200: Page<AlertEvent>
  Page shape: { content: AlertEvent[], totalPages: number, number: number }

PATCH  /api/alerts/{id}/resolve
  Response 200: AlertEvent (with status="RESOLVED", resolvedAt set)
  Response 404: not found

AlertEvent shape:
{
  id: string (UUID),
  claim: { id: string, vin: string, repairCost: number, daysSinceLoss: number },
  severity: "LOW" | "MEDIUM" | "HIGH",
  compositeScore: number,
  status: "OPEN" | "RESOLVED",
  createdAt: string (ISO-8601),
  resolvedAt: string | null
}
```

## Test Expectations

### Unit Tests

- [ ] `test_alerts_store_fetch_alerts_populates_state`: Mock `axios.get` to return `{ data: { content: [mockAlert], totalPages: 2, number: 0 } }`; call `fetchAlerts()`; assert `store.alerts` has 1 item and `store.totalPages === 2`
- [ ] `test_alerts_store_fetch_alerts_with_severity`: Call `fetchAlerts('HIGH', 0)`; assert axios was called with URL containing `severity=HIGH&page=0`
- [ ] `test_alerts_store_fetch_alerts_sets_loading_false_on_success`: After `fetchAlerts()` resolves, assert `store.loading === false`
- [ ] `test_alerts_store_fetch_alerts_sets_error_on_failure`: Mock axios to reject; after `fetchAlerts()`, assert `store.error` is non-null
- [ ] `test_alerts_store_resolve_alert_updates_status`: Mock `axios.patch` to return `{ data: { ...mockAlert, status: 'RESOLVED' } }`; call `resolveAlert(mockAlert.id)`; assert alert in `store.alerts` has `status === 'RESOLVED'`
- [ ] `test_alerts_store_fetch_by_id_sets_current_alert`: Mock `axios.get` for `/api/alerts/uuid`; call `fetchAlertById('uuid')`; assert `store.currentAlert.id === 'uuid'`
- [ ] `test_alert_feed_renders_alert_rows`: Mount `AlertFeed.vue` with Pinia store pre-populated with one alert; assert rendered HTML contains the VIN text
- [ ] `test_alert_feed_severity_badge_color`: Alert with severity=HIGH renders badge with class or text containing "HIGH"
- [ ] `test_alert_detail_resolve_button_calls_store`: Mount `AlertDetail.vue`; click resolve button; assert `resolveAlert` action was dispatched
- [ ] `test_score_breakdown_renders_rules`: Pass `alert` prop with `scoreBreakdowns: [{ ruleName: 'DUPLICATE_VIN', partialScore: 40 }]`; assert text "DUPLICATE_VIN" and "40" appear in rendered output

### Test Data Requirements
- Mock AlertEvent: `{ id: "uuid-1", claim: { vin: "1HGBH41JXMN109186", repairCost: 12000, daysSinceLoss: 1 }, severity: "HIGH", compositeScore: 100, status: "OPEN", createdAt: "2024-01-01T00:00:00Z", resolvedAt: null }`
- Mock Page response: `{ content: [mockAlert], totalPages: 3, number: 0 }`

### Mocking Requirements
- Mock `axios` module in all store tests (jest/vi mock)
- Use `@pinia/testing` `createTestingPinia` for component tests to pre-populate store state
- No real network calls in any test
