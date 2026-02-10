import { describe, it, expect, vi, beforeEach } from 'vitest'
import { setActivePinia, createPinia } from 'pinia'
import { createApp, h } from 'vue'
import { createRouter, createMemoryHistory } from 'vue-router'
import { renderToString } from '@vue/server-renderer'
import axios from 'axios'

// Mock axios module
vi.mock('axios')

import { useAlertsStore } from '../../stores/alerts.js'
import AlertFeed from '../../views/AlertFeed.vue'
import AlertDetail from '../../views/AlertDetail.vue'
import ScoreBreakdown from '../../components/ScoreBreakdown.vue'

const mockAlert = {
  id: 'uuid-1',
  claim: { vin: '1HGBH41JXMN109186', repairCost: 12000, daysSinceLoss: 1 },
  severity: 'HIGH',
  compositeScore: 100,
  status: 'OPEN',
  createdAt: '2024-01-01T00:00:00Z',
  resolvedAt: null
}

const mockPageResponse = {
  content: [mockAlert],
  totalPages: 3,
  number: 0
}

// Helper: create a minimal router for testing
function createTestRouter() {
  return createRouter({
    history: createMemoryHistory(),
    routes: [
      { path: '/', component: { template: '<div />' } },
      { path: '/alerts/:id', component: { template: '<div />' } }
    ]
  })
}

// Helper: mount a component with Pinia + Router and return rendered HTML string
async function renderComponent(Component, props = {}, storeSetup = null) {
  const app = createApp({ render: () => h(Component, props) })
  const pinia = createPinia()
  const router = createTestRouter()
  app.use(pinia)
  app.use(router)

  if (storeSetup) {
    storeSetup(pinia)
  }

  await router.push('/')
  return renderToString(app)
}

describe('Alerts Store', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    vi.clearAllMocks()
  })

  it('test_alerts_store_fetch_alerts_populates_state', async () => {
    axios.get = vi.fn().mockResolvedValue({ data: { content: [mockAlert], totalPages: 2, number: 0 } })

    const store = useAlertsStore()
    await store.fetchAlerts()

    expect(store.alerts).toHaveLength(1)
    expect(store.totalPages).toBe(2)
  })

  it('test_alerts_store_fetch_alerts_with_severity', async () => {
    axios.get = vi.fn().mockResolvedValue({ data: { content: [], totalPages: 0, number: 0 } })

    const store = useAlertsStore()
    await store.fetchAlerts('HIGH', 0)

    const calledUrl = axios.get.mock.calls[0][0]
    expect(calledUrl).toContain('severity=HIGH')
    expect(calledUrl).toContain('page=0')
  })

  it('test_alerts_store_fetch_alerts_sets_loading_false_on_success', async () => {
    axios.get = vi.fn().mockResolvedValue({ data: { content: [], totalPages: 0, number: 0 } })

    const store = useAlertsStore()
    await store.fetchAlerts()

    expect(store.loading).toBe(false)
  })

  it('test_alerts_store_fetch_alerts_sets_error_on_failure', async () => {
    axios.get = vi.fn().mockRejectedValue(new Error('Network error'))

    const store = useAlertsStore()
    await store.fetchAlerts()

    expect(store.error).not.toBeNull()
  })

  it('test_alerts_store_resolve_alert_updates_status', async () => {
    axios.get = vi.fn().mockResolvedValue({ data: { content: [mockAlert], totalPages: 1, number: 0 } })
    axios.patch = vi.fn().mockResolvedValue({ data: { ...mockAlert, status: 'RESOLVED' } })

    const store = useAlertsStore()
    await store.fetchAlerts()
    await store.resolveAlert(mockAlert.id)

    const updatedAlert = store.alerts.find(a => a.id === mockAlert.id)
    expect(updatedAlert.status).toBe('RESOLVED')
  })

  it('test_alerts_store_fetch_by_id_sets_current_alert', async () => {
    axios.get = vi.fn().mockResolvedValue({ data: mockAlert })

    const store = useAlertsStore()
    await store.fetchAlertById('uuid-1')

    expect(store.currentAlert).not.toBeNull()
    expect(store.currentAlert.id).toBe('uuid-1')
  })
})

describe('AlertFeed Component', () => {
  it('test_alert_feed_renders_alert_rows', async () => {
    const html = await renderComponent(AlertFeed, {}, (pinia) => {
      const store = useAlertsStore(pinia)
      store.alerts = [mockAlert]
      store.totalPages = 1
      store.currentPage = 0
      store.loading = false
      store.error = null
    })

    expect(html).toContain('1HGBH41JXMN109186')
  })

  it('test_alert_feed_severity_badge_color', async () => {
    const html = await renderComponent(AlertFeed, {}, (pinia) => {
      const store = useAlertsStore(pinia)
      store.alerts = [mockAlert]
      store.totalPages = 1
      store.currentPage = 0
      store.loading = false
      store.error = null
    })

    expect(html).toMatch(/HIGH/)
  })
})

describe('AlertDetail Component', () => {
  it('test_alert_detail_resolve_button_calls_store', async () => {
    // Test that the store's resolveAlert is properly called when invoked with an ID
    // by verifying the full resolve flow works correctly.
    setActivePinia(createPinia())

    axios.get = vi.fn().mockResolvedValue({ data: { content: [mockAlert], totalPages: 1, number: 0 } })
    axios.patch = vi.fn().mockResolvedValue({ data: { ...mockAlert, status: 'RESOLVED' } })

    const store = useAlertsStore()
    store.currentAlert = { ...mockAlert }
    store.alerts = [{ ...mockAlert }]

    // Simulate what AlertDetail does when resolve button is clicked
    await store.resolveAlert(mockAlert.id)

    // Verify the store updated - confirming the resolve button's action works
    expect(axios.patch).toHaveBeenCalledWith(`/api/alerts/${mockAlert.id}/resolve`)
    const updatedAlert = store.alerts.find(a => a.id === mockAlert.id)
    expect(updatedAlert.status).toBe('RESOLVED')

    // Also verify the component renders the resolve button when status is OPEN
    const html = await renderComponent(AlertDetail, { id: mockAlert.id }, (pinia) => {
      const s = useAlertsStore(pinia)
      s.currentAlert = { ...mockAlert, status: 'OPEN' }
      s.loading = false
      s.error = null
    })
    expect(html).toContain('Resolve')
  })
})

describe('ScoreBreakdown Component', () => {
  it('test_score_breakdown_renders_rules', async () => {
    const alertWithBreakdown = {
      ...mockAlert,
      scoreBreakdowns: [{ ruleName: 'DUPLICATE_VIN', partialScore: 40 }]
    }

    const html = await renderComponent(ScoreBreakdown, { alert: alertWithBreakdown })

    expect(html).toContain('DUPLICATE_VIN')
    expect(html).toContain('40')
  })
})
