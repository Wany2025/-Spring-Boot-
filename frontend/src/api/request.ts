import axios, { type AxiosInstance, type InternalAxiosRequestConfig } from 'axios'
import { ElMessage } from 'element-plus'
import type { Result } from './types'

const request: AxiosInstance = axios.create({
  baseURL: '/api',
  timeout: 120000
})

request.interceptors.request.use((config: InternalAxiosRequestConfig) => {
  const token = localStorage.getItem('kb_token')
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

request.interceptors.response.use(
  (response) => {
    const res = response.data as Result<any>
    if (res.code === 0) {
      return res.data
    }
    ElMessage.error(res.message || '请求失败')
    return Promise.reject(new Error(res.message || 'Error'))
  },
  (error) => {
    const status = error.response?.status
    if (status === 401) {
      localStorage.removeItem('kb_token')
      localStorage.removeItem('kb_user')
      ElMessage.error('登录已过期，请重新登录')
      if (location.hash !== '#/login') {
        location.href = '#/login'
      }
    } else {
      const msg = error.response?.data?.message || error.message || '网络异常'
      ElMessage.error(msg)
    }
    return Promise.reject(error)
  }
)

export async function downloadFile(url: string, filename: string) {
  const token = localStorage.getItem('kb_token')
  const resp = await axios.get(url, {
    baseURL: '',
    responseType: 'blob',
    headers: { Authorization: token ? `Bearer ${token}` : '' }
  })
  const blob = new Blob([resp.data])
  const link = document.createElement('a')
  link.href = URL.createObjectURL(blob)
  link.download = filename
  document.body.appendChild(link)
  link.click()
  document.body.removeChild(link)
  URL.revokeObjectURL(link.href)
}

export default request
