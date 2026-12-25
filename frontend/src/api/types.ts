export interface Result<T> {
  code: number
  message: string
  data: T
}

export interface PageResult<T> {
  list: T[]
  total: number
  page: number
  size: number
  pages: number
}

export interface UserVO {
  id: number
  username: string
  realName: string
  email?: string
  avatar?: string
  role: string
  deptId?: number
  deptName?: string
}

export interface Department {
  id: number
  name: string
  code?: string
  leaderId?: number
  createTime?: string
}

export interface LoginVO {
  token: string
  user: UserVO
}

export interface SpaceVO {
  id: number
  name: string
  description?: string
  visibility: number
  deptId?: number
  deptName?: string
  ownerId: number
  ownerName?: string
  memberCount?: number
  docCount?: number
  createTime?: string
  updateTime?: string
}

export interface DirectoryVO {
  id: number
  spaceId: number
  parentId: number
  name: string
  sortOrder: number
  createTime?: string
  children: DirectoryVO[]
}

export interface DocVO {
  id: number
  spaceId: number
  spaceName?: string
  directoryId: number
  directoryName?: string
  title: string
  fileName?: string
  fileType?: string
  contentType: string
  chunkCount?: number
  esIndexed?: number
  browseCount?: number
  favoriteCount?: number
  creatorId?: number
  creatorName?: string
  tags?: string[]
  createTime?: string
  updateTime?: string
}

export interface DocDetailVO extends DocVO {
  content?: string
}

export interface DocVersionVO {
  id: number
  docId: number
  versionNo: number
  titleSnapshot: string
  contentSnapshot?: string
  editorId?: number
  editorName?: string
  createTime?: string
}

export interface AdminDashboardVO {
  userCount: number
  spaceCount: number
  docCount: number
  totalBrowseCount: number
  totalDownloadCount: number
  aiSearchCount: number
  newDocs7d: number
  failedIndexDocs: number
  storageUsedGB: number
  storageUsedBytes: number
  docTrend7d: { date: string; count: number }[]
  aiSearchTrend7d: { date: string; count: number }[]
  browseTrend7d: { date: string; count: number }[]
  downloadTrend7d: { date: string; count: number }[]
  hotWords: { name: string; value: number }[]
  deptDistribution: { name: string; value: number }[]
  contribRanking: { name: string; dept: string; count: number }[]
  esOk: boolean
  minioOk: boolean
}

export interface AdminUserVO {
  id: number
  username: string
  realName?: string
  email?: string
  avatar?: string
  role: string
  deptId?: number
  deptName?: string
  status: number
  createTime?: string
  updateTime?: string
}

export interface SearchHitVO {
  docId: number
  title: string
  spaceId: number
  snippet: string
  score: number
  updateTime?: string
}

export interface ChunkHitVO {
  chunkId: string
  docId: number
  docTitle: string
  spaceId: number
  chunkIndex: number
  chunkText: string
  score: number
}

export interface CitationVO {
  docId: number
  docTitle: string
  chunkIndex: number
  quote: string
}

export interface RagAskVO {
  conversationId: number
  answer: string
  citations: CitationVO[]
  confidence: number
}

export interface ConversationVO {
  id: number
  title: string
  createTime?: string
  updateTime?: string
}

export interface RagMessageVO {
  id: number
  conversationId: number
  role: string
  content: string
  citations?: CitationVO[]
  confidence?: number
  createTime?: string
}

export interface ProfileStatsVO {
  docCount: number
  favoriteCount: number
  footprintCount: number
  contributionCount: number
}

export interface ActivityVO {
  type: string
  text: string
  time: string
  docId?: number
  docTitle?: string
}

export interface FavoriteVO {
  docId: number
  docTitle: string
  createTime?: string
}

export interface TrendPointVO {
  date: string
  count: number
}
