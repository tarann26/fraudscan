import { defineStore } from 'pinia'
import axios from 'axios'

export const useAlertsStore = defineStore('alerts', {
  state: () => ({
    alerts: [],
    currentAlert: null,
    loading: false,
    error: null,
    totalPages: 0,
    currentPage: 0,
  }),

  actions: {
    async fetchAlerts(severity = null, page = 0) {
      this.loading = true
      this.error = null
      try {
        let url = `/api/alerts?page=${page}`
        if (severity) {
          url += `&severity=${severity}`
        }
        const response = await axios.get(url)
        this.alerts = response.data.content
        this.totalPages = response.data.totalPages
        this.currentPage = response.data.number
      } catch (err) {
        this.error = err.message || 'Failed to fetch alerts'
      } finally {
        this.loading = false
      }
    },

    async fetchAlertById(id) {
      this.loading = true
      this.error = null
      try {
        const response = await axios.get(`/api/alerts/${id}`)
        this.currentAlert = response.data
      } catch (err) {
        this.error = err.message || 'Failed to fetch alert'
      } finally {
        this.loading = false
      }
    },

    async resolveAlert(id) {
      this.error = null
      try {
        const response = await axios.patch(`/api/alerts/${id}/resolve`)
        const resolved = response.data
        const index = this.alerts.findIndex(a => a.id === id)
        if (index !== -1) {
          this.alerts[index] = resolved
        }
        if (this.currentAlert && this.currentAlert.id === id) {
          this.currentAlert = resolved
        }
      } catch (err) {
        this.error = err.message || 'Failed to resolve alert'
      }
    }
  }
})
