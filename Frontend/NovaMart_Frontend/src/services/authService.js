import { apiRequest } from './apiClient'

export const registerAccount = (payload) => apiRequest('/auth/register', {
  method: 'POST',
  body: JSON.stringify(payload),
})

export const loginAccount = (payload) => apiRequest('/auth/login', {
  method: 'POST',
  body: JSON.stringify(payload),
})

export const getCurrentAccount = (signal) => apiRequest('/auth/me', { authenticated: true, signal })
