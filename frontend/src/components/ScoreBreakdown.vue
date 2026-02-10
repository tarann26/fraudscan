<template>
  <div class="score-breakdown">
    <h2>Score Breakdown</h2>
    <div class="total-score">
      <strong>Composite Score:</strong> {{ alert.compositeScore }}
    </div>

    <div v-if="alert.scoreBreakdowns && alert.scoreBreakdowns.length > 0">
      <table class="breakdown-table">
        <thead>
          <tr>
            <th>Rule Name</th>
            <th>Partial Score</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="breakdown in alert.scoreBreakdowns" :key="breakdown.ruleName">
            <td>{{ breakdown.ruleName }}</td>
            <td>{{ breakdown.partialScore }}</td>
          </tr>
        </tbody>
      </table>
    </div>
    <div v-else class="no-breakdowns">No score breakdowns available.</div>
  </div>
</template>

<script setup>
defineProps({
  alert: {
    type: Object,
    required: true
  }
})
</script>

<style scoped>
.score-breakdown {
  margin-top: 1.5rem;
}

.total-score {
  margin-bottom: 1rem;
  font-size: 1.1rem;
}

.breakdown-table {
  width: 100%;
  border-collapse: collapse;
}

.breakdown-table th,
.breakdown-table td {
  border: 1px solid #ddd;
  padding: 0.5rem 1rem;
  text-align: left;
}

.breakdown-table th {
  background-color: #f5f5f5;
  font-weight: bold;
}

.no-breakdowns {
  color: #666;
  font-style: italic;
}
</style>
