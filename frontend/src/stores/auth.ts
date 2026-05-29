import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import axios from 'axios'

export interface UserInfo {
  id: number
  username: string
  email: string | null
  role: string
  createdAt: string
  lastLoginAt: string | null
}

export interface AuthResponse {
  token: string
  tokenType: string
  expiresInSec: number
  user: UserInfo
}

const TOKEN_KEY = 'strawberry_token'
const USER_KEY = 'strawberry_user'

const client = axios.create({ baseURL: '/api', timeout: 30_000 })

export const useAuthStore = defineStore('auth', () => {
  const token = ref<string | null>(localStorage.getItem(TOKEN_KEY))
  const user = ref<UserInfo | null>(
    localStorage.getItem(USER_KEY) ? JSON.parse(localStorage.getItem(USER_KEY)!) : null
  )

  const isAuthenticated = computed(() => !!token.value)

  function persist(t: string, u: UserInfo) {
    token.value = t
    user.value = u
    localStorage.setItem(TOKEN_KEY, t)
    localStorage.setItem(USER_KEY, JSON.stringify(u))
  }

  function logout() {
    token.value = null
    user.value = null
    localStorage.removeItem(TOKEN_KEY)
    localStorage.removeItem(USER_KEY)
  }

  async function register(username: string, email: string, password: string) {
    const { data } = await client.post<AuthResponse>('/v1/auth/register', {
      username, email, password,
    })
    persist(data.token, data.user)
    return data.user
  }

  async function login(username: string, password: string) {
    const { data } = await client.post<AuthResponse>('/v1/auth/login', {
      username, password,
    })
    persist(data.token, data.user)
    return data.user
  }

  async function refreshMe() {
    if (!token.value) return null
    try {
      const { data } = await client.get<UserInfo>('/v1/auth/me', {
        headers: { Authorization: `Bearer ${token.value}` },
      })
      user.value = data
      localStorage.setItem(USER_KEY, JSON.stringify(data))
      return data
    } catch {
      logout()
      return null
    }
  }

  return { token, user, isAuthenticated, register, login, logout, refreshMe }
})
