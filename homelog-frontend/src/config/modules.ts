// ============================================================================
// 模块硬编码配置（去 EAV 化）
//
// 5 个内置模块（drug/todo/note/idoc/sidejob）的列表列 / 表单字段 / 详情字段
// 全部在此单点定义，不再请求后端元数据接口。字段名与后端 PLAN-B-SPEC §2
// 各模块 VO 的驼峰字段一一对应；select options 抄自后端迁移 V1/V2/V6/V7
// 的字段种子定义；label/required 与旧 jj_field 种子保持一致。
// ============================================================================

export interface ModuleOption {
  label: string
  value: string
}

export type ModuleFieldType =
  | 'text'
  | 'textarea'
  | 'number'
  | 'date'
  | 'select'
  | 'member'
  | 'boolean'
  | 'image'
  | 'tag'

export interface ModuleFieldDef {
  key: string
  label: string
  type: ModuleFieldType
  required?: boolean
  options?: ModuleOption[]
  /** 栅格跨度（详情/表单布局可选用），默认 1 */
  span?: number
}

export interface ListColumnDef {
  prop: string
  label: string
  width?: number
  type?: 'date' | 'tag' | 'boolean' | 'select' | 'images'
  options?: ModuleOption[]
}

export interface ModuleDef {
  key: string
  name: string
  sortOrder: number
  listColumns: ListColumnDef[]
  formFields: ModuleFieldDef[]
  detailFields: ModuleFieldDef[]
}

/** 固定模块顺序（与后端约定一致：drug → todo → note → idoc → sidejob） */
export const MODULE_ORDER = ['drug', 'todo', 'note', 'idoc', 'sidejob'] as const

export type ModuleKey = (typeof MODULE_ORDER)[number]

// ---------------------------------------------------------------------------
// select options（抄自 V1/V2/V6/V7 迁移种子）
// ---------------------------------------------------------------------------

const UNIT_OPTIONS: ModuleOption[] = [
  { label: '盒', value: '盒' },
  { label: '瓶', value: '瓶' },
  { label: '袋', value: '袋' },
  { label: '支', value: '支' },
  { label: '粒', value: '粒' },
  { label: '贴', value: '贴' }
]

const PRIORITY_OPTIONS: ModuleOption[] = [
  { label: '高', value: 'high' },
  { label: '中', value: 'medium' },
  { label: '低', value: 'low' }
]

const DOC_TYPE_OPTIONS: ModuleOption[] = [
  { label: '身份证', value: 'id_card' },
  { label: '护照', value: 'passport' },
  { label: '驾驶证', value: 'driver_license' },
  { label: '医保卡', value: 'medical_insurance' },
  { label: '保单', value: 'policy' },
  { label: '其他', value: 'other' }
]

const SIDEJOB_CATEGORY_OPTIONS: ModuleOption[] = [
  { label: '写作', value: 'writing' },
  { label: '设计', value: 'design' },
  { label: '电商', value: 'ecommerce' },
  { label: '自媒体', value: 'media' },
  { label: '翻译', value: 'translation' },
  { label: '编程', value: 'coding' },
  { label: '直播', value: 'live' },
  { label: '其他', value: 'other' }
]

const SIDEJOB_STATUS_OPTIONS: ModuleOption[] = [
  { label: '进行中', value: 'active' },
  { label: '暂停', value: 'paused' },
  { label: '已完成', value: 'done' }
]

const SETTLE_CYCLE_OPTIONS: ModuleOption[] = [
  { label: '单次', value: 'one_time' },
  { label: '日结', value: 'daily' },
  { label: '周结', value: 'weekly' },
  { label: '月结', value: 'monthly' }
]

// ---------------------------------------------------------------------------
// 各模块定义
// ---------------------------------------------------------------------------

const DRUG: ModuleDef = {
  key: 'drug',
  name: '药品档案',
  sortOrder: 10,
  listColumns: [
    { prop: 'drugName', label: '药品名', width: 260 },
    { prop: 'expireDate', label: '有效期', width: 150, type: 'date' },
    { prop: 'quantity', label: '库存', width: 120 },
    { prop: 'location', label: '存放位置', width: 120 }
  ],
  // title 由后端自动取 drugName；remindDate 未显式传时取 expireDate，表单均不展示
  formFields: [
    { key: 'drugName', label: '药品名', type: 'text', required: true },
    { key: 'expireDate', label: '有效期', type: 'date', required: true },
    { key: 'location', label: '存放位置', type: 'text' },
    { key: 'usageDosage', label: '用法用量', type: 'text' },
    { key: 'indications', label: '适用症状', type: 'text' },
    { key: 'contraindication', label: '禁忌', type: 'textarea' },
    { key: 'purchaseDate', label: '购买日期', type: 'date' },
    { key: 'quantity', label: '剩余数量', type: 'number' },
    { key: 'unit', label: '单位', type: 'select', options: UNIT_OPTIONS },
    { key: 'minStock', label: '最低库存', type: 'number' },
    { key: 'memberId', label: '绑定成员', type: 'member' }
  ],
  detailFields: [
    { key: 'drugName', label: '药品名', type: 'text' },
    { key: 'expireDate', label: '有效期', type: 'date' },
    { key: 'location', label: '存放位置', type: 'text' },
    { key: 'usageDosage', label: '用法用量', type: 'text' },
    { key: 'indications', label: '适用症状', type: 'text' },
    { key: 'contraindication', label: '禁忌', type: 'textarea' },
    { key: 'purchaseDate', label: '购买日期', type: 'date' },
    { key: 'quantity', label: '剩余数量', type: 'number' },
    { key: 'unit', label: '单位', type: 'select', options: UNIT_OPTIONS },
    { key: 'minStock', label: '最低库存', type: 'number' },
    { key: 'memberId', label: '绑定成员', type: 'member' }
  ]
}

const TODO: ModuleDef = {
  key: 'todo',
  name: '家庭待办',
  sortOrder: 20,
  listColumns: [
    { prop: 'title', label: '记录', width: 260 },
    { prop: 'tags', label: '标签', width: 180, type: 'tag' },
    { prop: 'remindDate', label: '提醒', width: 120, type: 'date' },
    { prop: 'creatorName', label: '创建人', width: 100 },
    { prop: 'createdAt', label: '创建时间', width: 150, type: 'date' }
  ],
  // checked 由列表复选框 / 详情页按钮控制，不在表单中展示
  formFields: [
    { key: 'title', label: '标题', type: 'text', required: true },
    { key: 'dueDate', label: '截止日期', type: 'date' },
    { key: 'assigneeId', label: '分配给', type: 'member' },
    { key: 'priority', label: '优先级', type: 'select', options: PRIORITY_OPTIONS },
    { key: 'repeatRule', label: '循环规则', type: 'text' },
    { key: 'remark', label: '备注', type: 'textarea' }
  ],
  detailFields: [
    { key: 'dueDate', label: '截止日期', type: 'date' },
    { key: 'assigneeId', label: '分配给', type: 'member' },
    { key: 'priority', label: '优先级', type: 'select', options: PRIORITY_OPTIONS },
    { key: 'repeatRule', label: '循环规则', type: 'text' },
    { key: 'remark', label: '备注', type: 'textarea' }
  ]
}

const NOTE: ModuleDef = {
  key: 'note',
  name: '生活记事相册',
  sortOrder: 30,
  listColumns: [
    { prop: 'title', label: '记录', width: 260 },
    { prop: 'tags', label: '标签', width: 180, type: 'tag' },
    { prop: 'remindDate', label: '提醒', width: 120, type: 'date' },
    { prop: 'creatorName', label: '创建人', width: 100 },
    { prop: 'createdAt', label: '创建时间', width: 150, type: 'date' }
  ],
  formFields: [
    { key: 'title', label: '标题', type: 'text', required: true },
    { key: 'content', label: '内容', type: 'textarea' },
    { key: 'images', label: '图片', type: 'image' },
    { key: 'shootDate', label: '拍摄日期', type: 'date' },
    { key: 'location', label: '地点', type: 'text' }
  ],
  // images 由详情页图片画廊单独渲染，不进字段网格
  detailFields: [
    { key: 'content', label: '内容', type: 'textarea' },
    { key: 'shootDate', label: '拍摄日期', type: 'date' },
    { key: 'location', label: '地点', type: 'text' }
  ]
}

const IDOC: ModuleDef = {
  key: 'idoc',
  name: '证件档案',
  sortOrder: 40,
  listColumns: [
    { prop: 'title', label: '记录', width: 260 },
    { prop: 'tags', label: '标签', width: 180, type: 'tag' },
    { prop: 'remindDate', label: '提醒', width: 120, type: 'date' },
    { prop: 'creatorName', label: '创建人', width: 100 },
    { prop: 'createdAt', label: '创建时间', width: 150, type: 'date' }
  ],
  formFields: [
    // title 可选（后端一般不强制），保留旧 UI 的标题输入
    { key: 'title', label: '标题', type: 'text' },
    { key: 'docType', label: '证件类型', type: 'select', required: true, options: DOC_TYPE_OPTIONS },
    { key: 'docNumber', label: '证件号', type: 'text', required: true },
    { key: 'holderId', label: '持有人', type: 'member', required: true },
    { key: 'issueDate', label: '签发日期', type: 'date' },
    { key: 'expireDate', label: '有效期', type: 'date' },
    { key: 'issueAuthority', label: '发证机关', type: 'text' },
    { key: 'remark', label: '备注', type: 'textarea' },
    { key: 'images', label: '扫描件', type: 'image' }
  ],
  // docNumber 为字段级私密：非管理员的 VO 中后端已置 null，前端直接渲染非空值
  detailFields: [
    { key: 'docType', label: '证件类型', type: 'select', options: DOC_TYPE_OPTIONS },
    { key: 'docNumber', label: '证件号', type: 'text' },
    { key: 'holderId', label: '持有人', type: 'member' },
    { key: 'issueDate', label: '签发日期', type: 'date' },
    { key: 'expireDate', label: '有效期', type: 'date' },
    { key: 'issueAuthority', label: '发证机关', type: 'text' },
    { key: 'remark', label: '备注', type: 'textarea' }
  ]
}

const SIDEJOB: ModuleDef = {
  key: 'sidejob',
  name: '副业',
  sortOrder: 50,
  listColumns: [
    { prop: 'title', label: '记录', width: 260 },
    { prop: 'status', label: '进度 / 收支', width: 170, type: 'select', options: SIDEJOB_STATUS_OPTIONS },
    { prop: 'tags', label: '标签', width: 180, type: 'tag' },
    { prop: 'remindDate', label: '提醒', width: 120, type: 'date' },
    { prop: 'creatorName', label: '创建人', width: 100 },
    { prop: 'createdAt', label: '创建时间', width: 150, type: 'date' }
  ],
  formFields: [
    { key: 'title', label: '副业名称', type: 'text', required: true },
    { key: 'category', label: '副业类型', type: 'select', options: SIDEJOB_CATEGORY_OPTIONS },
    { key: 'status', label: '状态', type: 'select', options: SIDEJOB_STATUS_OPTIONS },
    { key: 'startDate', label: '开始日期', type: 'date' },
    { key: 'income', label: '收入(元)', type: 'number' },
    { key: 'cost', label: '支出(元)', type: 'number' },
    { key: 'settleCycle', label: '结算周期', type: 'select', options: SETTLE_CYCLE_OPTIONS },
    { key: 'client', label: '客户/平台', type: 'text' },
    { key: 'ownerId', label: '负责人', type: 'member' },
    { key: 'remark', label: '备注', type: 'textarea' },
    { key: 'images', label: '凭证截图', type: 'image' }
  ],
  detailFields: [
    { key: 'category', label: '副业类型', type: 'select', options: SIDEJOB_CATEGORY_OPTIONS },
    { key: 'status', label: '状态', type: 'select', options: SIDEJOB_STATUS_OPTIONS },
    { key: 'startDate', label: '开始日期', type: 'date' },
    { key: 'income', label: '收入(元)', type: 'number' },
    { key: 'cost', label: '支出(元)', type: 'number' },
    { key: 'settleCycle', label: '结算周期', type: 'select', options: SETTLE_CYCLE_OPTIONS },
    { key: 'client', label: '客户/平台', type: 'text' },
    { key: 'ownerId', label: '负责人', type: 'member' },
    { key: 'remark', label: '备注', type: 'textarea' }
  ]
}

export const MODULE_DEFS: Record<ModuleKey, ModuleDef> = {
  drug: DRUG,
  todo: TODO,
  note: NOTE,
  idoc: IDOC,
  sidejob: SIDEJOB
}

/** 按 moduleKey 取模块定义；未知 key 返回 undefined */
export function getModuleDef(moduleKey: string): ModuleDef | undefined {
  return (MODULE_DEFS as Record<string, ModuleDef>)[moduleKey]
}

/** 按 moduleKey 取模块显示名；未知 key 回退为 key 本身 */
export function getModuleName(moduleKey: string): string {
  return getModuleDef(moduleKey)?.name || moduleKey
}