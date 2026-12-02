import { apiClient } from '../../shared/api/client'

/** Calls of the identity API (ADR 0005). `status` answers 404 when the backend has no identity module. */
export const authApi = {
  status: () => apiClient.get('/api/auth/status'),
  me: () => apiClient.get('/api/me'),
  login: (email, password) => apiClient.post('/api/auth/login', { email, password }),
  logout: () => apiClient.post('/api/auth/logout'),
  changePassword: (currentPassword, newPassword) => apiClient.post('/api/auth/password', { currentPassword, newPassword }),
  acceptInvitation: (token, password) => apiClient.post('/api/auth/invitations/accept', { token, password }),
  requestPasswordReset: (email) => apiClient.post('/api/auth/password-reset', { email }),
  confirmPasswordReset: (token, password) => apiClient.post('/api/auth/password-reset/confirm', { token, password }),

  // Platform admin: accounts and module roles, from the Administration screen.
  catalogs: () => apiClient.get('/api/identity/module-roles'),
  people: () => apiClient.get('/api/identity/people'),
  personAccess: (personId) => apiClient.get(`/api/identity/people/${personId}`),
  createUser: (user) => apiClient.post('/api/identity/users', user),
  invite: (personId, globalRole) => apiClient.post('/api/identity/accounts/invitations', { personId, globalRole }),
  changeAccount: (accountId, change) => apiClient.patch(`/api/identity/accounts/${accountId}`, change),
  resetLink: (accountId) => apiClient.post(`/api/identity/accounts/${accountId}/password-reset-link`),
  setModuleRole: (personId, module, role) =>
    apiClient.put(`/api/identity/people/${personId}/module-roles/${module}`, { role }),
}

/** Query keys of the identity data. */
export const AUTH_KEYS = {
  status: ['auth', 'status'],
  me: ['auth', 'me'],
  catalogs: ['identity', 'catalogs'],
  people: ['identity', 'people'],
  person: (personId) => ['identity', 'person', personId],
}
