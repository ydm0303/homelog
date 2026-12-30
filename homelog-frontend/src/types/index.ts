// 通用类型定义
export interface User {
  id: number
  username: string
  email: string
  nickName: string
  avatar: string
  role?: number
  spaceId?: number
  createdAt: string
  updatedAt: string
}

export interface Space {
  id: number
  name: string
  ownerId: number
  /** 本人在该空间的角色：1=owner 2=admin 3=member 4=readonly */
  role?: number
  /** 在籍成员数 */
  memberCount?: number
  createdAt: string
}

export interface SpaceMember {
  id: number
  spaceId: number
  userId: number
  /** 1=owner 2=admin 3=member 4=readonly（语义见 utils/role） */
  role: number
  /** 1=active 2=left 3=removed */
  status?: number
  nickname?: string
  receiveMail: number
  createdAt: string
  // 关联用户信息
  username?: string
  nickName?: string
  email?: string
}

// ============ 记录 VO（去 EAV 化：每模块独立实体表，扁平字段） ============

/** 所有模块 VO 的公共字段（PLAN-B-SPEC §2） */
export interface BaseRecordVO {
  id: number
  spaceId: number
  moduleKey: string
  moduleName: string
  title: string | null
  creatorId: number
  creatorName: string
  /** 0/1 */
  isPrivate: number
  /** 逗号分隔，可能为 null */
  tags: string | null
  /** yyyy-MM-dd 或 null */
  remindDate: string | null
  createdAt: string
  updatedAt: string
}

export interface DrugVO extends BaseRecordVO {
  drugName: string
  expireDate: string
  location: string | null
  usageDosage: string | null
  indications: string | null
  contraindication: string | null
  purchaseDate: string | null
  quantity: number | null
  unit: string | null
  minStock: number | null
  memberId: number | null
}

export interface TodoVO extends BaseRecordVO {
  dueDate: string | null
  assigneeId: number | null
  priority: string | null
  repeatRule: string | null
  remark: string | null
  checked: boolean
}

export interface NoteVO extends BaseRecordVO {
  content: string | null
  /** 相对路径数组，可能为 null */
  images: string[] | null
  shootDate: string | null
  location: string | null
}

export interface IdocVO extends BaseRecordVO {
  docType: string
  /** 字段级私密：非管理员的 VO 中后端置 null */
  docNumber: string | null
  holderId: number
  issueDate: string | null
  expireDate: string | null
  issueAuthority: string | null
  remark: string | null
  images: string[] | null
}

export interface SidejobVO extends BaseRecordVO {
  category: string | null
  status: string | null
  startDate: string | null
  income: number | null
  cost: number | null
  settleCycle: string | null
  client: string | null
  ownerId: number | null
  remark: string | null
  images: string[] | null
}

/** 任意模块 VO 联合类型（dashboard/search 等跨模块场景使用） */
export type ModuleVO = DrugVO | TodoVO | NoteVO | IdocVO | SidejobVO

// ============ create/update payload（扁平字段 + 可选 tags/isPrivate/remindDate） ============

export interface DrugPayload {
  drugName: string
  expireDate: string
  location?: string | null
  usageDosage?: string | null
  indications?: string | null
  contraindication?: string | null
  purchaseDate?: string | null
  quantity?: number | null
  unit?: string | null
  minStock?: number | null
  memberId?: number | null
  tags?: string
  isPrivate?: number
}
export type DrugUpdatePayload = DrugPayload & { id: number }

export interface TodoPayload {
  title: string
  dueDate?: string | null
  assigneeId?: number | null
  priority?: string | null
  repeatRule?: string | null
  remark?: string | null
  checked?: boolean
  tags?: string
  isPrivate?: number
  remindDate?: string | null
}
export type TodoUpdatePayload = TodoPayload & { id: number }

export interface NotePayload {
  title: string
  content?: string | null
  images?: string[]
  shootDate?: string | null
  location?: string | null
  tags?: string
  isPrivate?: number
  remindDate?: string | null
}
export type NoteUpdatePayload = NotePayload & { id: number }

export interface IdocPayload {
  title?: string | null
  docType: string
  docNumber: string
  holderId: number
  issueDate?: string | null
  expireDate?: string | null
  issueAuthority?: string | null
  remark?: string | null
  images?: string[]
  tags?: string
  isPrivate?: number
  remindDate?: string | null
}
export type IdocUpdatePayload = IdocPayload & { id: number }

export interface SidejobPayload {
  title: string
  category?: string | null
  status?: string | null
  startDate?: string | null
  income?: number | null
  cost?: number | null
  settleCycle?: string | null
  client?: string | null
  ownerId?: number | null
  remark?: string | null
  images?: string[]
  tags?: string
  isPrivate?: number
  remindDate?: string | null
}
export type SidejobUpdatePayload = SidejobPayload & { id: number }

export interface TokenResponse {
  accessToken: string
  refreshToken: string
  tokenType: string
  expiresIn: number
}

export interface MessageVO {
  id: number
  spaceId: number
  userId: number
  recordId: number
  /** 关联记录所属模块（drug/todo/note/idoc/sidejob），可能为 null */
  moduleKey: string | null
  content: string
  isRead: number
  createdAt: string
  /** 消息类型（record/remind/system/family_invitation 等） */
  type?: string
  /** 邀请等场景的关联业务 ID */
  refId?: number | null
  recordTitle?: string | null
}

export interface ApiResponse<T> {
  code: number
  message: string
  data: T
  timestamp: number
}

export interface PageResult<T> {
  data: T[]
  total: number
  page: number
  size: number
}

export interface DashboardModuleStat {
  moduleKey: string
  name: string
  count: number
}

export interface DashboardSummary {
  modules: DashboardModuleStat[]
  /** 未勾选待办按 created_at DESC 前 5 */
  todos: TodoVO[]
  /** remind_date ∈ [today, today+30] 前 5 */
  expiring: ModuleVO[]
  /** remind_date < today 前 5 */
  overdue: ModuleVO[]
  /** 全部可见记录 created_at DESC 前 8 */
  recent: ModuleVO[]
}

/** 全局搜索结果（PLAN-B-SPEC §2：去掉 spaceId/moduleId/dataJson/imagesJson/updatedAt） */
export interface SearchResultVO {
  id: number
  moduleKey: string
  moduleName: string
  title: string | null
  creatorId: number
  creatorName: string
  isPrivate: number
  tags: string | null
  remindDate: string | null
  /** 模块主要文本字段拼接前 200 字符 */
  highlightSnippet: string | null
  createdAt: string
}
