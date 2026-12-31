# 家记 "去 EAV 化" 重构规格（方案 B）— 实施契约

> 本文件是后端/前端两个实施任务的唯一契约。两边必须严格按此 API/数据形状实现，不得自行偏离。
> 目标：删除自定义模块/字段（元数据驱动）体系，5 个内置模块（drug/todo/note/idoc/sidejob）改为独立实体表 + 强类型 CRUD。
> 当前分支 main（0703773）。表前缀 `homelog_`，数据库名 `homelog`，Java 8 + Spring Boot 2.7 + MyBatis-Plus。

## 0. 总原则

- 保持现有 REST 约定：只用 GET/POST；GET 参数走 query，POST 参数走 body（删除也用 POST + body）。
- 保持现有权限模型（`com.homelog.security.Role`）：
  - 查看：管理员可见全部；非管理员看不到 `is_private=1` 的记录，但可见自己创建的（即使私密？——否：现行 `canViewRecord` 中非管理员对私密记录一律不可见，保持）。
  - 创建/更新：`Role.canWrite`（owner/admin/edit）；`Role.ownContentOnly`（edit 角色）只能改自己创建的。
  - 删除：仅 `Role.canDelete`（owner/admin）。
- 记录级 `is_private`（0/1）保留。字段级私密只剩一处：idoc 的 `docNumber` —— 非管理员的 VO 中必须剔除（null），与旧 `removePrivateFieldsForViewer` 行为一致。
- 日期 JSON 格式 `yyyy-MM-dd`；时间戳 ISO local date-time。
- 模块名硬编码：drug=药品档案, todo=家庭待办, note=生活记事相册, idoc=证件档案, sidejob=副业。
- 不再有任何 per-space 模块配置（启用/排序/别名/showInHome 全部移除，5 个模块固定启用、固定排序 drug→todo→note→idoc→sidejob）。

## 1. 数据库迁移

### V8__dedicated_module_tables.sql（新建）

公共列（5 张表都有）：

```sql
`id`          BIGINT       NOT NULL AUTO_INCREMENT,
`space_id`    BIGINT       NOT NULL,
`title`       VARCHAR(128) DEFAULT NULL,
`creator_id`  BIGINT       NOT NULL,
`is_private`  TINYINT      NOT NULL DEFAULT 0,
`tags`        VARCHAR(255) DEFAULT NULL,
`remind_date` DATE         DEFAULT NULL,
`created_at`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
`updated_at`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
PRIMARY KEY (`id`),
KEY `idx_space` (`space_id`),
KEY `idx_space_remind` (`space_id`, `remind_date`),
KEY `idx_creator` (`creator_id`),
KEY `idx_created` (`created_at`)
```

模块特有列：

- `homelog_drug`：
  - `drug_name` VARCHAR(128) NOT NULL（药品名，必填）
  - `expire_date` DATE NOT NULL（有效期，必填）
  - `location` VARCHAR(128)、`usage_dosage` VARCHAR(255)、`indications` VARCHAR(255)
  - `contraindication` TEXT
  - `purchase_date` DATE、`quantity` INT、`unit` VARCHAR(16)、`min_stock` INT、`member_id` BIGINT NULL
- `homelog_todo`：
  - `due_date` DATE、`assignee_id` BIGINT NULL、`priority` VARCHAR(16)（high/medium/low）
  - `repeat_rule` VARCHAR(128)、`remark` TEXT、`checked` TINYINT NOT NULL DEFAULT 0
- `homelog_note`：
  - `content` TEXT、`images` JSON NULL（相对路径数组）、`shoot_date` DATE、`location` VARCHAR(128)
- `homelog_idoc`：
  - `doc_type` VARCHAR(32) NOT NULL（id_card/passport/driver_license/medical_insurance/policy/other）
  - `doc_number` VARCHAR(128)（必填、私密）
  - `holder_id` BIGINT NOT NULL（member）
  - `issue_date` DATE、`expire_date` DATE、`issue_authority` VARCHAR(128)、`remark` TEXT
  - `images` JSON NULL（扫描件，相对路径数组）
- `homelog_sidejob`：
  - `category` VARCHAR(32)（writing/design/ecommerce/media/translation/coding/live/other）
  - `status` VARCHAR(32)（active/paused/done）
  - `start_date` DATE、`income` DECIMAL(12,2)、`cost` DECIMAL(12,2)
  - `settle_cycle` VARCHAR(16)（one_time/daily/weekly/monthly）
  - `client` VARCHAR(128)、`owner_id` BIGINT NULL、`remark` TEXT、`images` JSON NULL

表注释/列注释按中文写，风格与 V1 一致（utf8mb4 / utf8mb4_0900_ai_ci / InnoDB，不建外键）。

数据迁移（同文件内，V1 的 `homelog_record` JOIN `homelog_module` 按 module_key 分发）：

- 公共列直接取自 record：space_id/title/creator_id/is_private/tags/remind_date/created_at/updated_at。
- 特有列用 `JSON_UNQUOTE(JSON_EXTRACT(r.data_json, '$.field_key'))`；数字列（quantity/min_stock/income/cost/member_id/assignee_id/holder_id/owner_id）用 `CAST(... AS SIGNED)`（注意 JSON null → SQL NULL：`NULLIF(JSON_UNQUOTE(...),'null')` 处理）；checked 用 `JSON_EXTRACT(...,'$.checked')` 转 0/1（true→1）。
- 图片：note/sidejob 的 `images` ← `r.images_json`；idoc 的 `images` ← `r.images_json`（旧 scan_image 字段实际存的就是 images_json）。drug/todo 无图片。
- idoc 的 title 保留 record.title（可能为 NULL，允许）。
- 只迁移 space 内所有 record；自定义模块（module_type=2）的记录不迁移（直接丢弃，属预期）。

消息表回填（同文件）：

```sql
ALTER TABLE `homelog_message` ADD COLUMN `module_key` VARCHAR(32) DEFAULT NULL COMMENT '关联记录所属模块' AFTER `record_id`;
UPDATE `homelog_message` msg
  JOIN `homelog_record` r ON r.id = msg.record_id
  JOIN `homelog_module` m ON m.id = r.module_id
  SET msg.module_key = m.module_key;
```

### V9__drop_eav_tables.sql（新建）

```sql
DROP TABLE IF EXISTS `homelog_record`;
DROP TABLE IF EXISTS `homelog_module`;
DROP TABLE IF EXISTS `homelog_field`;
DROP TABLE IF EXISTS `homelog_module_template`;
DROP TABLE IF EXISTS `homelog_field_template`;
```

注意：V1~V7 历史迁移文件不要改（Flyway checksum）。V8/V9 是新增文件。
若本地 MySQL 可用（application-local.yml 的配置），实施后应实际跑一次 `mvn spring-boot:run` 或 Flyway 验证迁移；不可用则至少人工核对 SQL 语法。

## 2. 后端 API 契约（前后端共同遵守）

模块 M ∈ drug/todo/note/idoc/sidejob，路径前缀 `/api/{M}`：

| 接口 | 方法 | 参数 | 返回 |
|---|---|---|---|
| `/api/{M}/list` | GET | page(默认1) size(默认20) keyword tag startDate endDate creator privateOnly(可选bool) | `PageResult<XxxVO>` = `{data, total, page, size}` |
| `/api/{M}/detail` | GET | recordId | `XxxVO`，无权限/不存在 → 404 |
| `/api/{M}/tags` | GET | 无 | `["tag1", ...]`（去重排序，逗号/中文逗号拆分） |
| `/api/{M}/create` | POST | 扁平字段 body | `XxxVO` |
| `/api/{M}/update` | POST | `{id, ...扁平字段}` | `XxxVO` |
| `/api/{M}/delete` | POST | `{id}` | 200 空 |

list 过滤语义（与旧 RecordService 一致）：
- keyword：title/tags/模块主要文本列 LIKE 包含（各模块文本列见 §4）。
- tag：tags LIKE 包含。
- startDate/endDate：按 **created_at** 日期范围（旧 list 行为）。
- creator：按创建人昵称/用户名模糊。
- privateOnly=true：非管理员返回空页；管理员只返回 is_private=1。
- 排序：created_at DESC。内存过滤+分页即可（数据量小，与旧实现一致），也可 SQL 过滤，自行决定但行为一致。

**统一 VO 公共字段**（所有模块 VO 都有，JSON 驼峰）：
`id, spaceId, moduleKey, moduleName, title, creatorId, creatorName, isPrivate(0/1), tags(string|null), remindDate("yyyy-MM-dd"|null), createdAt, updatedAt`

**模块 VO 特有字段**（扁平，不再有 dataJson/imagesJson）：
- DrugVO：`drugName, expireDate, location, usageDosage, indications, contraindication, purchaseDate, quantity, unit, minStock, memberId`
- TodoVO：`dueDate, assigneeId, priority, repeatRule, remark, checked(boolean)`
- NoteVO：`content, images(string[]), shootDate, location`
- IdocVO：`docType, docNumber(非管理员为null), holderId, issueDate, expireDate, issueAuthority, remark, images(string[])`
- SidejobVO：`category, status, startDate, income, cost, settleCycle, client, ownerId, remark, images(string[])`

create/update 请求体 = 同名驼峰扁平字段 + 可选 `tags`、`isPrivate`(0/1)、`remindDate`。
- drug：title 自动取 drugName（用户不用传）；remindDate 未显式传时取 expireDate。
- idoc：title 可选（一般不传）；docNumber/docType/holderId 必填校验（中文错误信息，同旧风格 "必填字段缺失: 证件号"）。
- todo：title 必填。note：title 必填。sidejob：title 必填。
- 图片字段（note/idoc/sidejob images）：仅当请求显式携带时才更新（旧 update 语义：null 不覆盖）。

**其他接口**：
- `GET /api/dashboard/summary` → `{ modules: [{moduleKey, name, count}], todos: [TodoVO], expiring: [任意VO], overdue: [任意VO], recent: [任意VO] }`
  - todos：未勾选待办按 created_at DESC 前 5；expiring：remind_date ∈ [today, today+30] 按 remind_date ASC 前 5；overdue：remind_date < today 前 5；recent：全部可见记录 created_at DESC 前 8。expiring/overdue/recent 条目为各模块 VO（含 moduleKey 供前端跳转）。
- `GET /api/search/list`、`GET /api/search/count`（沿用 SearchController 现有路径与参数）→ SearchResultVO：`{id, moduleKey, moduleName, title, creatorId, creatorName, isPrivate, tags, remindDate, highlightSnippet, createdAt}`（去掉 spaceId/moduleId/dataJson/imagesJson/updatedAt）。highlightSnippet：模块主要文本字段拼接前 200 字符。跨 5 表 UNION ALL 查询 + 总数。
- 导入：`ImportController` 现有路径不变，仅内部改为直接写 `homelog_drug`（CSV 列头不变：药品名,有效期,存放位置,用法用量,适用症状,禁忌,购买日期,剩余数量,绑定成员邮箱；成员邮箱→member_id 映射保留）。
- 导出：`ExportRequest.moduleId` 改为 `moduleKey`（string）；scope=module|all 不变；Excel 列头按 §4 各模块硬编码（含中文表头）；ZIP 全量导出保留图片文件打包逻辑（图片来自 note/idoc/sidejob 的 images 列，文件在 uploads/ 下）。
- `MessageVO` 增加 `moduleKey`；`Message` 实体加 `moduleKey` 字段。消息不再反查 record（MessageService 去掉 RecordMapper/ModuleMapper 依赖）。
- 文件上传/下载（FileController/FileStorageService）、认证、空间、成员、邀请：不变。

## 3. 后端文件操作清单

### 删除
- controller: `MetaController.java`, `RecordController.java`
- service: `RecordService.java`（能力拆入新的 per-module service + `DashboardService`）
- entity: `Record.java`, `Module.java`, `Field.java`, `ModuleTemplate.java`, `FieldTemplate.java`
- mapper: `RecordMapper.java`, `ModuleMapper.java`, `FieldMapper.java`, `ModuleTemplateMapper.java`, `FieldTemplateMapper.java`
- vo: `RecordVO.java`, `ModuleMetaVO.java`, `FieldVO.java`（如存在引用一并清理）
- dto: `RecordCreateRequest`, `RecordUpdateRequest`, `RecordDetailRequest`, `RecordDeleteRequest`, `ModuleCreateRequest`, `ModuleUpdateRequest`
- `Role.canManageModule()` 方法删除（MetaController 删后无引用）；CurrentUserService 中对其的 javadoc 引用同步修改。

### 新建（建议结构，可微调但命名风格一致）
- `entity/BaseRecord.java`（抽象基类：公共 9 列，MyBatis-Plus 注解）+ 5 个子类实体（`@TableName("homelog_drug")` 等；images 列用 `List<String>` + `JacksonTypeHandler`，`@TableName(autoResultMap = true)` + `@TableField(typeHandler = ...)`）。
- `mapper/`：DrugMapper、TodoMapper、NoteMapper、IdocMapper、SidejobMapper（BaseMapper + 少量 @Select：按 space+remind_date 扫描、按 creator 清理、全局搜索 UNION 可放 SearchMapper 或各 mapper）。
- `service/`：抽象 `BaseModuleService<E extends BaseRecord>`（封装：list 过滤/分页/隐私、tags 聚合、权限检查、creatorName 解析）+ DrugService/TodoService/NoteService/IdocService/SidejobService + `DashboardService` + 重写 `SearchService`。
- `controller/`：DrugController/TodoController/NoteController/IdocController/SidejobController。
- `dto/`：每模块 Create/Update 请求（扁平字段 + javax.validation 必填校验）。
- `vo/`：每模块 VO（公共字段可用基类 `BaseRecordVO`）。
- 迁移：`db/migration/V8__dedicated_module_tables.sql`、`V9__drop_eav_tables.sql`。

### 修改
- `service/SearchService.java`（重写为跨 5 表）、`vo/SearchResultVO.java`（新形状）
- `service/ImportService.java`、`service/ExportService.java`、`dto/ExportRequest.java`
- `service/MessageService.java`（module_key 富化，去 record/module mapper）
- `entity/Message.java`（+moduleKey）
- `service/SpaceService.java`：成员移除时的记录清理改为遍历 5 张表按 creator_id 删除（原 selectBySpaceAndCreator 逻辑）；去掉 ModuleMapper 依赖
- `service/SpaceCreationService.java`：删除模块/字段模板种子逻辑（新空间不再建 module/field 行）；去掉相关 mapper 依赖
- `task/RemindTask.java`：到期扫描改为逐表 `remind_date = today`；邮件内容保持原格式（标题/模块名从实体取）；写消息时带 moduleKey + recordId（新表 id）；私密过滤逻辑保持
- `controller/DashboardController.java`：改用 DashboardService
- `controller/SearchController.java`：适配新 VO（路径/参数尽量不变）

### 验证
```
cd homelog-backend && mvn -q -DskipTests compile   # 必须通过
mvn -q -DskipTests package                          # 必须通过
```
（mvn 3.6.1 + JDK 8 已在 PATH。）

## 4. 各模块搜索/导出文本列（硬编码）

- drug：title, drug_name, location, indications, usage_dosage
- todo：title, remark
- note：title, content, location
- idoc：doc_number, issue_authority, remark, title
- sidejob：title, client, remark

导出 Excel 列头（中文，顺序即列序）：
- drug：药品名,有效期,存放位置,用法用量,适用症状,禁忌,购买日期,剩余数量,单位,最低库存,绑定成员,创建人,标签,是否私密,创建时间
- todo：标题,截止日期,分配给,优先级,循环规则,备注,已完成,标签,是否私密,创建时间
- note：标题,内容,拍摄日期,地点,图片数,标签,是否私密,创建时间
- idoc：证件类型,证件号,持有人,签发日期,有效期,发证机关,备注,扫描件数,标签,是否私密,创建时间
- sidejob：副业名称,副业类型,状态,开始日期,收入(元),支出(元),结算周期,客户/平台,负责人,备注,凭证截图数,标签,是否私密,创建时间
- select 值导出时翻译为中文 label（同字段定义 options）。

## 5. 前端规格（homelog-frontend，Vue3 + Element Plus + Pinia）

路由不变（已是 `module/:moduleKey`）。核心思想：**模块定义全部硬编码在前端，不再请求元数据接口**。

### 新建 `src/config/modules.ts`
```ts
export interface ModuleFieldDef {
  key: string; label: string;
  type: 'text'|'textarea'|'number'|'date'|'select'|'member'|'boolean'|'image'|'tag';
  required?: boolean; options?: {label:string; value:string}[]; span?: number;
}
export interface ModuleDef {
  key: string; name: string; sortOrder: number;
  listColumns: { prop: string; label: string; width?: number; type?: 'date'|'tag'|'boolean'|'select'|'images'; options?: {label:string;value:string}[] }[];
  formFields: ModuleFieldDef[];
  detailFields: ModuleFieldDef[];
}
export const MODULE_DEFS: Record<string, ModuleDef>  // drug/todo/note/idoc/sidejob，字段与 §2 VO 一致
export const MODULE_ORDER = ['drug','todo','note','idoc','sidejob']
```
select options 从旧字段定义抄（见 V1/V2/V7 迁移文件）。member 类型的选项由页面动态取空间成员（沿用现有 DynamicFieldRenderer 里 member 字段的取数方式）。

### API（`src/api/index.ts`）
- 删除 `recordApi`、`metaApi`。
- 新建工厂 `createModuleApi(moduleKey)` → `{ list(params), detail(recordId), tags(), create(data), update(data), remove(id) }`，导出 `drugApi, todoApi, noteApi, idocApi, sidejobApi` 及 `getModuleApi(key)`。
- `dashboardApi.summary()`、`searchApi`（SearchResultVO 新形状）、`exportApi`（moduleKey）、`importApi` 不变、`messageApi`（MessageVO +moduleKey）、`spaceApi`/`authApi`/文件接口不变。

### 类型（`src/types/index.ts`）
- 删除 ModuleMetaVO/FieldVO/RecordVO 旧类型；新增 BaseRecordVO + 5 个模块 VO + 各 create/update payload 类型；SearchResultVO 新形状；MessageVO +moduleKey。

### Store（`src/stores/module.ts`）
- 重写为**纯静态**：不再发请求。导出 `modules`（由 MODULE_DEFS 生成的固定数组：{moduleKey, name, sortOrder}）、`getModuleByKey`。保留 `useModuleStore` 名字与 `enabledModules/homeModules` 兼容属性（全部模块恒启用），删除 fetch*/createModule/deleteModule/updateModule/getFields 等。DefaultLayout 菜单、Dashboard 等引用处随之简化。

### 视图
- `views/ModuleList.vue`：保留通用列表壳；列/筛选/新增按钮由 MODULE_DEFS[moduleKey] 驱动；数据走 getModuleApi(key)。删除 moduleId 概念。todo 模块可保留"已完成"筛选列展示。
- `views/RecordEdit.vue`：改为壳 + 按 moduleKey 渲染 `src/components/forms/{Drug,Todo,Note,Idoc,Sidejob}Form.vue`。每个 Form 组件硬编码 el-form 字段（label/type/required/options 与 config 一致），props: `initial?: 模块VO`，emits: `submit(payload)`、`cancel`。校验必填（与后端一致）。图片上传（note/idoc/sidejob）抽成 `src/components/ui/ImageUploader.vue`（从 DynamicFieldRenderer 的图片逻辑迁移：el-upload + 相机拍照 + FileController 上传）。member 字段用空间成员下拉。
- `views/RecordDetail.vue`：按模块渲染 el-descriptions（detailFields 驱动）+ 图片画廊（images 字段）；删除 dataJson 渲染分支。idoc 的 docNumber 后端已做私密剔除，前端直接渲染非空值。
- 删除 `src/components/DynamicFieldRenderer.vue`（components.d.ts 会自动再生成，勿手改）。
- `views/Dashboard.vue`：适配新 summary 形状（modules 计数 + 4 个记录列表，条目含 moduleKey 用于跳转 `/module/{key}/{id}`）。
- `views/GlobalSearch.vue`：适配新 SearchResultVO（用 title + highlightSnippet 展示，跳转同上）。
- `views/MessageCenter.vue`：消息跳转用 `moduleKey + recordId`。
- `views/Settings.vue`：删除"模块管理" tab 及相关代码（fetchAllModules/updateModule/goToModuleFields）；导出表单的模块选择改用 MODULE_DEFS（值为 moduleKey）。
- `utils/module.ts` 视觉映射保留（删掉"自定义模块默认视觉"注释即可）；`utils/__tests__/module.spec.ts` 若测 store 行为则同步更新。

### 验证
```
cd homelog-frontend
npm run type-check && npm run lint && npm test   # 全部必须通过（node_modules 已存在）
```

## 6. 分工与边界

- 后端代理：只改 `homelog-backend/**`（含迁移 SQL）。
- 前端代理：只改 `homelog-frontend/**`。
- 双方都不得修改根目录文档/脚本。CLAUDE.md/README 的架构描述更新由 lead 在集成阶段完成。
- 完成后各自报告：改动文件清单、验证命令输出摘要、遗留风险。
