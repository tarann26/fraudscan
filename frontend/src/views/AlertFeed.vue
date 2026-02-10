<template>
  <div class="alert-feed">
    <h1>FraudScan Alert Feed</h1>

    <div class="filter-bar">
      <label for="severity-filter">Filter by Severity:</label>
      <select id="severity-filter" v-model="severityFilter" @change="applyFilter">
        <option :value="null">ALL</option>
        <option value="LOW">LOW</option>
        <option value="MEDIUM">MEDIUM</option>
        <option value="HIGH">HIGH</option>
      </select>
    </div>

    <div v-if="store.loading" class="loading">Loading alerts...</div>
    <div v-else-if="store.error" class="error">Error: {{ store.error }}</div>
    <div v-else>
      <table class="alerts-table">
        <thead>
          <tr>
            <th>VIN</th>
            <th>Severity</th>
            <th>Score</th>
            <th>Status</th>
            <th>Created At</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="alert in store.alerts" :key="alert.id">
            <td>
              <RouterLink :to="`/alerts/${alert.id}`">{{ alert.claim.vin }}</RouterLink>
            </td>
            <td>
              <span :class="`badge badge-${alert.severity}`">{{ alert.severity }}</span>
            </td>
            <td>{{ alert.compositeScore }}</td>
            <td>{{ alert.status }}</td>
            <td>{{ new Date(alert.createdAt).toLocaleString() }}</td>
          </tr>
        </tbody>
      </table>

      <div class="pagination">
        <button :disabled="store.currentPage === 0" @click="prevPage">Previous</button>
        <span>Page {{ store.currentPage + 1 }} of {{ store.totalPages }}</span>
        <button :disabled="store.currentPage >= store.totalPages - 1" @click="nextPage">Next</button>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { RouterLink } from 'vue-router'
import { useAlertsStore } from '../stores/alerts.js'

const store = useAlertsStore()
const severityFilter = ref(null)

onMounted(() => store.fetchAlerts())

function applyFilter() { store.fetchAlerts(severityFilter.value, 0) }
function nextPage() { store.fetchAlerts(severityFilter.value, store.currentPage + 1) }
function prevPage() { store.fetchAlerts(severityFilter.value, store.currentPage - 1) }
</script>

<style scoped>
.alert-feed {
  padding: 1rem;
  max-width: 1200px;
  margin: 0 auto;
}

.filter-bar {
  margin-bottom: 1rem;
  display: flex;
  align-items: center;
  gap: 0.5rem;
}

.alerts-table {
  width: 100%;
  border-collapse: collapse;
}

.alerts-table th,
.alerts-table td {
  border: 1px solid #ddd;
  padding: 0.5rem 1rem;
  text-align: left;
}

.alerts-table th {
  background-color: #f5f5f5;
  font-weight: bold;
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

.pagination {
  margin-top: 1rem;
  display: flex;
  align-items: center;
  gap: 1rem;
}

.pagination button {
  padding: 0.4rem 0.8rem;
  cursor: pointer;
}

.pagination button:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

.loading, .error {
  padding: 1rem;
  text-align: center;
}

.error {
  color: #721c24;
}
</style>
