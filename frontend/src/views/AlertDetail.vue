<template>
  <div class="alert-detail">
    <RouterLink to="/" class="back-link">← Back to Feed</RouterLink>

    <div v-if="store.loading" class="loading">Loading alert...</div>
    <div v-else-if="store.error" class="error">Error: {{ store.error }}</div>
    <div v-else-if="store.currentAlert" class="alert-content">
      <h1>Alert Details</h1>

      <div class="detail-grid">
        <div class="detail-row">
          <span class="label">VIN:</span>
          <span class="value">{{ store.currentAlert.claim.vin }}</span>
        </div>
        <div class="detail-row">
          <span class="label">Severity:</span>
          <span :class="`badge badge-${store.currentAlert.severity}`">{{ store.currentAlert.severity }}</span>
        </div>
        <div class="detail-row">
          <span class="label">Composite Score:</span>
          <span class="value">{{ store.currentAlert.compositeScore }}</span>
        </div>
        <div class="detail-row">
          <span class="label">Status:</span>
          <span class="value">{{ store.currentAlert.status }}</span>
        </div>
        <div class="detail-row">
          <span class="label">Created At:</span>
          <span class="value">{{ new Date(store.currentAlert.createdAt).toLocaleString() }}</span>
        </div>
        <div v-if="store.currentAlert.resolvedAt" class="detail-row">
          <span class="label">Resolved At:</span>
          <span class="value">{{ new Date(store.currentAlert.resolvedAt).toLocaleString() }}</span>
        </div>
      </div>

      <div class="actions">
        <button
          v-if="store.currentAlert.status === 'OPEN'"
          data-testid="resolve-btn"
          @click="handleResolve"
          class="resolve-btn"
        >
          Resolve Alert
        </button>
        <span v-else class="resolved-badge">Resolved</span>
      </div>

      <ScoreBreakdown :alert="store.currentAlert" />
    </div>
    <div v-else class="not-found">Alert not found.</div>
  </div>
</template>

<script setup>
import { onMounted } from 'vue'
import { RouterLink } from 'vue-router'
import { useAlertsStore } from '../stores/alerts.js'
import ScoreBreakdown from '../components/ScoreBreakdown.vue'

const props = defineProps({ id: String })
const store = useAlertsStore()

onMounted(() => store.fetchAlertById(props.id))

async function handleResolve() {
  await store.resolveAlert(props.id)
}
</script>

<style scoped>
.alert-detail {
  padding: 1rem;
  max-width: 800px;
  margin: 0 auto;
}

.back-link {
  display: inline-block;
  margin-bottom: 1rem;
  color: #0066cc;
  text-decoration: none;
}

.back-link:hover {
  text-decoration: underline;
}

.loading, .error, .not-found {
  padding: 1rem;
  text-align: center;
}

.error {
  color: #721c24;
}

.alert-content h1 {
  margin-bottom: 1rem;
}

.detail-grid {
  display: grid;
  gap: 0.5rem;
  margin-bottom: 1.5rem;
}

.detail-row {
  display: flex;
  gap: 1rem;
  align-items: center;
}

.label {
  font-weight: bold;
  min-width: 130px;
}

.badge {
  padding: 0.2rem 0.5rem;
  border-radius: 4px;
  font-size: 0.85rem;
  font-weight: bold;
}

.badge-LOW { background-color: #d4edda; color: #155724; }
.badge-MEDIUM { background-color: #fff3cd; color: #856404; }
.badge-HIGH { background-color: #f8d7da; color: #721c24; }

.actions {
  margin-bottom: 1.5rem;
}

.resolve-btn {
  padding: 0.5rem 1rem;
  background-color: #28a745;
  color: white;
  border: none;
  border-radius: 4px;
  cursor: pointer;
  font-size: 1rem;
}

.resolve-btn:hover {
  background-color: #218838;
}

.resolved-badge {
  color: #28a745;
  font-weight: bold;
}
</style>
