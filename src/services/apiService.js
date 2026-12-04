
import axios from 'axios'

const API_BASE_URL =
    import.meta.env.VITE_API_URL || 'http://localhost:8080'

const api = axios.create({
  baseURL: API_BASE_URL,
  headers: {
    'Content-Type': 'application/json',
  },
})

// =========================
// REQUEST INTERCEPTOR (JWT)
// =========================

api.interceptors.request.use(
    (config) => {
      const token = localStorage.getItem('token')

      if (token) {
        config.headers.Authorization = `Bearer ${token}`
      }

      return config
    },
    (error) => Promise.reject(error)
)

// =========================
// AUTH
// =========================

export const authService = {
  register: (data) =>
      api.post('/api/auth/register', data),

  login: (data) =>
      api.post('/api/auth/login', data),

  logout: () => {
    localStorage.removeItem('token')
    localStorage.removeItem('user')
  },
}

// =========================
// BLOOD REQUEST
// =========================

export const bloodRequestService = {
  createRequest: (data) =>
      api.post('/api/blood-request', data),

  getRequest: (id) =>
      api.get(`/api/blood-request/${id}`),

  getPendingRequests: () =>
      api.get('/api/blood-request/pending'),

  getHospitalRequests: () =>
      api.get('/api/blood-request/hospital'),

  cancelRequest: (id) =>
      api.delete(`/api/blood-request/${id}`),
}

// =========================
// DONOR APPLICATION
// =========================

export const donorApplicationService = {
  applyToRequest: (requestId, data) =>
      api.post(`/api/notifications/apply/${requestId}`, data),
}

// =========================
// BLOOD ALLOCATION
// =========================

export const bloodAllocationService = {
  createAllocation: (donationId, data) =>
      api.post(`/blood-allocation/${donationId}`, data),

  getAllAllocations: () =>
      api.get('/blood-allocation'),

  getAllocation: (id) =>
      api.get(`/blood-allocation/${id}`),
}

// =========================
// DONOR
// =========================

export const donorService = {
  createProfile: (userId, data) =>
      api.post(`/api/donors/${userId}`, data),

  getProfile: (userId) =>
      api.get(`/api/donors/${userId}`),

  updateProfile: (userId, data) =>
      api.put(`/api/donors/${userId}`, data),
}

// =========================
// PATIENT
// =========================

export const patientService = {
  createProfile: (data) =>
      api.post('/api/patient/profile', data),

  getProfile: () =>
      api.get('/api/patient/profile'),

  updateProfile: (data) =>
      api.put('/api/patient/profile', data),
}

// =========================
// HOSPITAL
// =========================

export const hospitalService = {
  createProfile: (userId, data) =>
      api.post(`/api/hospital/${userId}`, data),

  getProfile: (userId) =>
      api.get(`/api/hospital/${userId}`),

  updateProfile: (userId, data) =>
      api.put(`/api/hospital/${userId}`, data),

  getAllHospitals: () =>
      api.get('/api/hospital/all'),
}

// =========================
// MATCHING
// =========================

export const matchingService = {
  // Find eligible donors
  findEligibleDonors: (requestId) =>
      api.get(`/api/matching/eligible/${requestId}`),

  // Rank donors by matching score
  rankDonors: (requestId) =>
      api.post(`/api/matching/rank/${requestId}`),

  // Notify only the donor selected by patient/hospital
  notifySelectedDonor: (matchId) =>
      api.post(`/api/matching/notify/${matchId}`),
}

// =========================
// NOTIFICATION
// =========================

export const notificationService = {
  // Get actual donor applications for a request
  getApplicationsForRequest: (requestId) =>
      api.get(`/api/notifications/applications/${requestId}`),

  // Hospital selects an accepted donor
  selectDonorByHospital: (matchId) =>
      api.put(`/api/notifications/hospital/select/${matchId}`),

  // Donor confirms or declines hospital selection
  confirmHospitalSelection: (notificationId) =>
      api.put(`/api/notifications/${notificationId}/confirm-selection`),

  declineHospitalSelection: (notificationId) =>
      api.put(`/api/notifications/${notificationId}/decline-selection`),

  // Notifications
  getAllNotifications: () =>
      api.get('/api/notifications'),

  getNotification: (id) =>
      api.get(`/api/notifications/${id}`),

  markAsRead: (id) =>
      api.put(`/api/notifications/${id}/read`),

  // Accept or reject donor applications
  acceptRequest: (notificationId) =>
      api.put(`/api/notifications/${notificationId}/accept`),

  rejectRequest: (notificationId) =>
      api.put(`/api/notifications/${notificationId}/reject`),

  // Patient final confirmation
  finalConfirmApplication: (matchId) =>
      api.put(`/api/notifications/final-confirm/${matchId}`),

  shareContactDetails: (notificationId) =>
      api.put(`/api/notifications/${notificationId}/share-contact`),
  // Patient-Donor confirmation
  confirmPatientDonation: (notificationId) =>
      api.put(`/api/notifications/${notificationId}/confirm-patient-donation`),

  declinePatientDonation: (notificationId) =>
      api.put(`/api/notifications/${notificationId}/decline-patient-donation`),
}

// =========================
// DONATION HISTORY
// =========================

export const donationHistoryService = {
  donate: (notificationId, data) =>
      api.post(`/donations/${notificationId}`, data),

  getAllDonations: () =>
      api.get('/donations'),

  getDonation: (id) =>
      api.get(`/donations/${id}`),
}

// ==========================================
// PRIVATE CHAT
// ==========================================

export const chatService = {
  getMessages: (matchId) =>
      api.get(`/api/chat/${matchId}/messages`),

  sendMessage: (matchId, content) =>
      api.post(`/api/chat/${matchId}/messages`, { content }),

  giveDonorConsent: (matchId) =>
      api.post(`/api/chat/${matchId}/consent/donor`),

  giveRequesterConsent: (matchId) =>
      api.post(`/api/chat/${matchId}/consent/requester`),

  getContactSharingStatus: (matchId) =>
      api.get(`/api/chat/${matchId}/consent`),
}

// =========================
// DEFAULT EXPORT
// =========================

export default api
