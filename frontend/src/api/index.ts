import request from './request'
import type {
  ActivityVO,
  AdminDashboardVO,
  AdminUserVO,
  ConversationVO,
  Department,
  DocDetailVO,
  DocVersionVO,
  DocVO,
  DirectoryVO,
  FavoriteVO,
  LoginVO,
  PageResult,
  ProfileStatsVO,
  RagAskVO,
  RagMessageVO,
  SearchHitVO,
  SpaceVO,
  TrendPointVO,
  UserVO
} from './types'

export const authApi = {
  login: (data: { username: string; password: string }) =>
    request.post<any, LoginVO>('/auth/login', data),
  register: (data: { username: string; password: string; realName: string; email?: string }) =>
    request.post<any, LoginVO>('/auth/register', data),
  me: () => request.get<any, UserVO>('/auth/me')
}

export const userApi = {
  search: (keyword?: string, deptId?: number) =>
    request.get<any, UserVO[]>('/users', { params: { keyword, deptId } })
}

export const spaceApi = {
  list: () => request.get<any, SpaceVO[]>('/spaces'),
  detail: (id: number) => request.get<any, SpaceVO>(`/spaces/${id}`),
  create: (data: { name: string; description?: string; visibility: number; deptId?: number }) =>
    request.post<any, SpaceVO>('/spaces', data),
  update: (id: number, data: { name?: string; description?: string; visibility?: number }) =>
    request.put<any, SpaceVO>(`/spaces/${id}`, data),
  remove: (id: number) => request.delete(`/spaces/${id}`),
  members: (id: number) => request.get<any, UserVO[]>(`/spaces/${id}/members`),
  addMember: (id: number, userId: number) =>
    request.post(`/spaces/${id}/members`, { userId }),
  removeMember: (id: number, userId: number) =>
    request.delete(`/spaces/${id}/members/${userId}`)
}

export const directoryApi = {
  tree: (spaceId: number) =>
    request.get<any, DirectoryVO[]>('/directories', { params: { spaceId } }),
  create: (data: { spaceId: number; parentId: number; name: string; sortOrder?: number }) =>
    request.post<any, DirectoryVO>('/directories', data),
  rename: (id: number, name: string) =>
    request.put<any, DirectoryVO>(`/directories/${id}/rename`, { name }),
  remove: (id: number) => request.delete(`/directories/${id}`)
}

export const documentApi = {
  list: (spaceId: number, directoryId: number, page = 1, size = 20) =>
    request.get<any, PageResult<DocVO>>('/documents', { params: { spaceId, directoryId, page, size } }),
  recent: () => request.get<any, DocVO[]>('/documents/recent'),
  hot: (limit = 6) => request.get<any, DocVO[]>('/documents/hot', { params: { limit } }),
  detail: (id: number) => request.get<any, DocDetailVO>(`/documents/${id}`),
  create: (data: { spaceId: number; directoryId: number; title: string; content?: string; tags?: string[] }) =>
    request.post<any, DocDetailVO>('/documents', data),
  upload: (spaceId: number, directoryId: number, title: string | undefined, file: File) => {
    const form = new FormData()
    form.append('spaceId', String(spaceId))
    form.append('directoryId', String(directoryId))
    if (title) form.append('title', title)
    form.append('file', file)
    return request.post<any, DocDetailVO>('/documents/upload', form, {
      headers: { 'Content-Type': 'multipart/form-data' }
    })
  },
  update: (id: number, data: { title?: string; content?: string; tags?: string[] }) =>
    request.put<any, DocDetailVO>(`/documents/${id}`, data),
  remove: (id: number) => request.delete(`/documents/${id}`),
  reindex: (id: number) => request.post(`/documents/${id}/reindex`),
  versions: (id: number) => request.get<any, DocVersionVO[]>(`/documents/${id}/versions`),
  downloadUrl: (id: number) => `/api/documents/${id}/download`
}

export const searchApi = {
  search: (data: { keyword: string; spaceId?: number; page?: number; size?: number }) =>
    request.post<any, PageResult<SearchHitVO>>('/search', data)
}

export const ragApi = {
  ask: (data: { conversationId?: number; question: string }) =>
    request.post<any, RagAskVO>('/rag/ask', data),
  conversations: () => request.get<any, ConversationVO[]>('/rag/conversations'),
  messages: (id: number) => request.get<any, RagMessageVO[]>(`/rag/conversations/${id}/messages`),
  removeConversation: (id: number) => request.delete(`/rag/conversations/${id}`)
}

export const tagApi = {
  all: () => request.get<any, string[]>('/tags'),
  search: (keyword?: string) => request.get<any, string[]>('/tags/search', { params: { keyword } })
}

export const profileApi = {
  stats: () => request.get<any, ProfileStatsVO>('/profile/stats'),
  activities: () => request.get<any, ActivityVO[]>('/profile/activities'),
  favorites: () => request.get<any, FavoriteVO[]>('/profile/favorites'),
  toggleFavorite: (docId: number) => request.post<any, boolean>(`/profile/favorites/${docId}/toggle`),
  favoriteStatus: (docId: number) => request.get<any, boolean>(`/profile/favorites/${docId}/status`),
  updateProfile: (data: { username?: string; realName?: string; email?: string }) =>
    request.post<any, UserVO>('/profile/update', data),
  changePassword: (data: { oldPassword: string; newPassword: string }) =>
    request.post<any, void>('/profile/change-password', data),
  uploadAvatar: (file: File) => {
    const form = new FormData()
    form.append('file', file)
    return request.post<any, string>('/profile/avatar', form, {
      headers: { 'Content-Type': 'multipart/form-data' }
    })
  },
  trend: (days = 7) => request.get<any, TrendPointVO[]>('/profile/contribution-trend', { params: { days } })
}

export const adminApi = {
  dashboard: () => request.get<any, AdminDashboardVO>('/admin/dashboard'),
  users: (page = 1, size = 10, keyword?: string) =>
    request.get<any, PageResult<AdminUserVO>>('/admin/users', { params: { page, size, keyword } }),
  toggleUserStatus: (id: number, status: number) =>
    request.post<any, void>(`/admin/users/${id}/status`, { status }),
  resetUserPassword: (id: number, newPassword: string) =>
    request.post<any, void>(`/admin/users/${id}/reset-password`, { newPassword }),
  updateUserRole: (id: number, role: string) =>
    request.post<any, void>(`/admin/users/${id}/role`, { role }),
  updateUserDept: (id: number, deptId: number | null) =>
    request.post<any, void>(`/admin/users/${id}/dept`, { deptId }),

  // 部门管理（管理员）
  listDepartments: () => request.get<any, Department[]>('/admin/departments'),
  createDepartment: (name: string, code?: string) =>
    request.post<any, Department>('/admin/departments', { name, code }),
  updateDepartment: (id: number, name?: string, code?: string) =>
    request.put<any, void>(`/admin/departments/${id}`, { name, code }),
  deleteDepartment: (id: number) => request.delete<any, void>(`/admin/departments/${id}`),

  // 登录日志
  loginLogs: (page = 1, size = 20, username?: string, status?: number) =>
    request.get<any, PageResult<any>>('/admin/login-logs', { params: { page, size, username, status } }),

  // 空间管理
  listSpaces: (page = 1, size = 10, keyword?: string) =>
    request.get<any, PageResult<any>>('/admin/spaces', { params: { page, size, keyword } }),
  deleteSpace: (id: number) => request.delete<any, void>(`/admin/spaces/${id}`),

  // 文章管理
  listDocuments: (page = 1, size = 10, keyword?: string, spaceId?: number, creatorId?: number) =>
    request.get<any, PageResult<any>>('/admin/documents', { params: { page, size, keyword, spaceId, creatorId } }),
  deleteDocument: (id: number) => request.delete<any, void>(`/admin/documents/${id}`)
}

// 普通登录用户拉部门列表（创建"部门内"空间时选部门用）
export const departmentApi = {
  list: () => request.get<any, Department[]>('/departments')
}
