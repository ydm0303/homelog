-- ============================================================================
-- 家记 V10：全库表/字段注释补全（中文业务含义）
--   目标：11 张业务表的每一个字段都带清晰的中文业务含义；
--   枚举字段在注释中给出"英文值=中文含义"；技术字段补充业务用途说明。
--   仅更新 COMMENT，不改变列类型、默认值、约束与索引。
--   （V8/V9 已执行，checksum 固化，故以 V10 增量方式补全注释。）
-- ============================================================================

USE `homelog`;

SET NAMES utf8mb4;

-- ----------------------------------------------------------------------------
-- 1. 用户表
-- ----------------------------------------------------------------------------
ALTER TABLE `homelog_user`
    MODIFY COLUMN `id`         BIGINT       NOT NULL AUTO_INCREMENT COMMENT '用户主键ID',
    MODIFY COLUMN `username`   VARCHAR(64)  NOT NULL COMMENT '登录用户名（系统内唯一，用于登录）',
    MODIFY COLUMN `password`   VARCHAR(128) NOT NULL COMMENT '登录密码（BCrypt 加密后的密文）',
    MODIFY COLUMN `email`      VARCHAR(128) DEFAULT NULL COMMENT '接收提醒的邮箱地址',
    MODIFY COLUMN `nick_name`  VARCHAR(64)  DEFAULT NULL COMMENT '用户昵称（页面展示用的显示名）',
    MODIFY COLUMN `avatar`     VARCHAR(255) DEFAULT NULL COMMENT '头像图片的相对路径',
    MODIFY COLUMN `created_at` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '账号创建时间',
    MODIFY COLUMN `updated_at` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '账号信息最后更新时间';

-- ----------------------------------------------------------------------------
-- 2. 家庭空间表
-- ----------------------------------------------------------------------------
ALTER TABLE `homelog_space`
    MODIFY COLUMN `id`         BIGINT      NOT NULL AUTO_INCREMENT COMMENT '家庭空间主键ID',
    MODIFY COLUMN `name`       VARCHAR(64) NOT NULL COMMENT '家庭空间名称',
    MODIFY COLUMN `owner_id`   BIGINT      NOT NULL COMMENT '空间所有者（owner）的用户ID',
    MODIFY COLUMN `status`     TINYINT     NOT NULL DEFAULT 1 COMMENT '空间状态：1=正常 2=已解散',
    MODIFY COLUMN `created_at` DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '空间创建时间',
    MODIFY COLUMN `updated_at` DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '空间信息最后更新时间';

-- ----------------------------------------------------------------------------
-- 3. 空间成员表
-- ----------------------------------------------------------------------------
ALTER TABLE `homelog_space_member`
    MODIFY COLUMN `id`           BIGINT      NOT NULL AUTO_INCREMENT COMMENT '空间成员关系主键ID',
    MODIFY COLUMN `space_id`     BIGINT      NOT NULL COMMENT '所属家庭空间ID',
    MODIFY COLUMN `user_id`      BIGINT      NOT NULL COMMENT '成员用户ID',
    MODIFY COLUMN `role`         TINYINT     NOT NULL COMMENT '成员角色：1=所有者(owner) 2=管理员(admin) 3=普通成员(member) 4=只读成员(readonly)',
    MODIFY COLUMN `status`       TINYINT     NOT NULL DEFAULT 1 COMMENT '成员状态：1=在籍(active) 2=已退出(left) 3=已移除(removed)',
    MODIFY COLUMN `nickname`     VARCHAR(32) DEFAULT NULL COMMENT '该成员在此空间内的显示名（留空则使用用户昵称）',
    MODIFY COLUMN `receive_mail` TINYINT     NOT NULL DEFAULT 1 COMMENT '是否接收邮件提醒：1=接收 0=不接收',
    MODIFY COLUMN `created_at`   DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '加入空间的时间',
    MODIFY COLUMN `updated_at`   DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '成员关系最后更新时间';

-- ----------------------------------------------------------------------------
-- 4. 家庭空间邀请表
-- ----------------------------------------------------------------------------
ALTER TABLE `homelog_invitation`
    MODIFY COLUMN `id`           BIGINT   NOT NULL AUTO_INCREMENT COMMENT '邀请记录主键ID',
    MODIFY COLUMN `space_id`     BIGINT   NOT NULL COMMENT '目标家庭空间ID（被邀请加入的空间）',
    MODIFY COLUMN `inviter_id`   BIGINT   NOT NULL COMMENT '邀请人（发起邀请的用户）用户ID',
    MODIFY COLUMN `invitee_id`   BIGINT   NOT NULL COMMENT '被邀请人用户ID（须为系统内已存在的账号）',
    MODIFY COLUMN `role`         TINYINT  NOT NULL COMMENT '授予角色：2=管理员(admin) 3=普通成员(member) 4=只读成员(readonly)；所有者不可被邀请授予',
    MODIFY COLUMN `status`       TINYINT  NOT NULL DEFAULT 1 COMMENT '邀请状态：1=待处理(pending) 2=已接受(accepted) 3=已拒绝(rejected) 4=已撤销(cancelled)',
    MODIFY COLUMN `created_at`   DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '邀请发起时间',
    MODIFY COLUMN `responded_at` DATETIME DEFAULT NULL COMMENT '被邀请人应答时间（接受或拒绝时写入）';

-- ----------------------------------------------------------------------------
-- 5. 消息中心表
-- ----------------------------------------------------------------------------
ALTER TABLE `homelog_message`
    MODIFY COLUMN `id`         BIGINT       NOT NULL AUTO_INCREMENT COMMENT '消息主键ID',
    MODIFY COLUMN `space_id`   BIGINT       NOT NULL COMMENT '所属家庭空间ID',
    MODIFY COLUMN `user_id`    BIGINT       NOT NULL COMMENT '接收人用户ID',
    MODIFY COLUMN `type`       VARCHAR(32)  NOT NULL DEFAULT 'record' COMMENT '消息类型：record=记录相关 remind=到期提醒 mention=@提及 family_invitation=入家邀请 family_result=邀请回执 family_member_leave=成员退出家庭',
    MODIFY COLUMN `record_id`  BIGINT       DEFAULT NULL COMMENT '关联记录ID（配合 module_key 定位所在模块表）',
    MODIFY COLUMN `module_key` VARCHAR(32)  DEFAULT NULL COMMENT '关联记录所属模块标识：drug=药品档案 todo=家庭待办 note=生活记事相册 idoc=证件档案 sidejob=副业',
    MODIFY COLUMN `ref_id`     BIGINT       DEFAULT NULL COMMENT '业务引用ID：入家邀请/邀请回执类消息指向 homelog_invitation.id',
    MODIFY COLUMN `content`    VARCHAR(255) NOT NULL COMMENT '消息内容（展示在消息中心的文案）',
    MODIFY COLUMN `is_read`    TINYINT      NOT NULL DEFAULT 0 COMMENT '是否已读：1=已读 0=未读',
    MODIFY COLUMN `created_at` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '消息创建时间';

-- ----------------------------------------------------------------------------
-- 6. 浏览器 Web Push 订阅表
-- ----------------------------------------------------------------------------
ALTER TABLE `homelog_push_subscription`
    MODIFY COLUMN `id`         BIGINT       NOT NULL AUTO_INCREMENT COMMENT '推送订阅主键ID',
    MODIFY COLUMN `user_id`    BIGINT       NOT NULL COMMENT '订阅所属用户ID',
    MODIFY COLUMN `endpoint`   VARCHAR(512) NOT NULL COMMENT '推送服务端签发的订阅地址（Web Push endpoint，全局唯一标识一条订阅）',
    MODIFY COLUMN `p256dh`     VARCHAR(255) NOT NULL COMMENT '订阅端 ECDH 公钥（浏览器生成的 P-256 公钥，base64url 编码，用于 Web Push 加密）',
    MODIFY COLUMN `auth`       VARCHAR(255) NOT NULL COMMENT '订阅端鉴权密钥（浏览器生成的认证密钥，base64url 编码，用于 Web Push 加密）',
    MODIFY COLUMN `platform`   VARCHAR(20)  DEFAULT NULL COMMENT '订阅来源平台：ios=iOS 端 android=安卓端 desktop=桌面端，仅用于展示与排查',
    MODIFY COLUMN `created_at` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '订阅创建时间';

-- ----------------------------------------------------------------------------
-- 7. 药品档案表
-- ----------------------------------------------------------------------------
ALTER TABLE `homelog_drug`
    MODIFY COLUMN `id`               BIGINT       NOT NULL AUTO_INCREMENT COMMENT '药品档案主键ID',
    MODIFY COLUMN `space_id`         BIGINT       NOT NULL COMMENT '所属家庭空间ID',
    MODIFY COLUMN `title`            VARCHAR(128) DEFAULT NULL COMMENT '记录标题（默认取药品名）',
    MODIFY COLUMN `creator_id`       BIGINT       NOT NULL COMMENT '创建者用户ID',
    MODIFY COLUMN `is_private`       TINYINT      NOT NULL DEFAULT 0 COMMENT '记录级私密：1=仅管理员可见 0=按权限可见',
    MODIFY COLUMN `tags`             VARCHAR(255) DEFAULT NULL COMMENT '标签（逗号分隔）',
    MODIFY COLUMN `remind_date`      DATE         DEFAULT NULL COMMENT '提醒日期（默认取有效期，用于到期提醒扫描）',
    MODIFY COLUMN `drug_name`        VARCHAR(128) NOT NULL COMMENT '药品名称',
    MODIFY COLUMN `expire_date`      DATE         NOT NULL COMMENT '有效期（药品到期日）',
    MODIFY COLUMN `location`         VARCHAR(128) DEFAULT NULL COMMENT '药品存放位置',
    MODIFY COLUMN `usage_dosage`     VARCHAR(255) DEFAULT NULL COMMENT '用法用量',
    MODIFY COLUMN `indications`      VARCHAR(255) DEFAULT NULL COMMENT '适用症状',
    MODIFY COLUMN `contraindication` TEXT         COMMENT '禁忌症/注意事项',
    MODIFY COLUMN `purchase_date`    DATE         DEFAULT NULL COMMENT '购买日期',
    MODIFY COLUMN `quantity`         INT          DEFAULT NULL COMMENT '剩余数量',
    MODIFY COLUMN `unit`             VARCHAR(16)  DEFAULT NULL COMMENT '数量单位：盒/瓶/袋/支/粒/贴',
    MODIFY COLUMN `min_stock`        INT          DEFAULT NULL COMMENT '最低库存（低于该值提示库存不足）',
    MODIFY COLUMN `member_id`        BIGINT       DEFAULT NULL COMMENT '绑定成员（用药人）用户ID',
    MODIFY COLUMN `created_at`       DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    MODIFY COLUMN `updated_at`       DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '最后更新时间';

-- ----------------------------------------------------------------------------
-- 8. 家庭待办表
-- ----------------------------------------------------------------------------
ALTER TABLE `homelog_todo`
    MODIFY COLUMN `id`          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '待办主键ID',
    MODIFY COLUMN `space_id`    BIGINT       NOT NULL COMMENT '所属家庭空间ID',
    MODIFY COLUMN `title`       VARCHAR(128) DEFAULT NULL COMMENT '待办标题',
    MODIFY COLUMN `creator_id`  BIGINT       NOT NULL COMMENT '创建者用户ID',
    MODIFY COLUMN `is_private`  TINYINT      NOT NULL DEFAULT 0 COMMENT '记录级私密：1=仅管理员可见 0=按权限可见',
    MODIFY COLUMN `tags`        VARCHAR(255) DEFAULT NULL COMMENT '标签（逗号分隔）',
    MODIFY COLUMN `remind_date` DATE         DEFAULT NULL COMMENT '提醒日期（可选，用于到期提醒扫描）',
    MODIFY COLUMN `due_date`    DATE         DEFAULT NULL COMMENT '截止日期（待办应完成的日期）',
    MODIFY COLUMN `assignee_id` BIGINT       DEFAULT NULL COMMENT '分配给（负责人）成员用户ID',
    MODIFY COLUMN `priority`    VARCHAR(16)  DEFAULT NULL COMMENT '优先级：high=高 medium=中 low=低',
    MODIFY COLUMN `repeat_rule` VARCHAR(128) DEFAULT NULL COMMENT '循环规则（文本描述，如 每天/每周一/每月1号）',
    MODIFY COLUMN `remark`      TEXT         COMMENT '备注说明',
    MODIFY COLUMN `checked`     TINYINT      NOT NULL DEFAULT 0 COMMENT '是否已完成：1=已完成 0=未完成',
    MODIFY COLUMN `created_at`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    MODIFY COLUMN `updated_at`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '最后更新时间';

-- ----------------------------------------------------------------------------
-- 9. 生活记事相册表
-- ----------------------------------------------------------------------------
ALTER TABLE `homelog_note`
    MODIFY COLUMN `id`          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '记事主键ID',
    MODIFY COLUMN `space_id`    BIGINT       NOT NULL COMMENT '所属家庭空间ID',
    MODIFY COLUMN `title`       VARCHAR(128) DEFAULT NULL COMMENT '记事标题',
    MODIFY COLUMN `creator_id`  BIGINT       NOT NULL COMMENT '创建者用户ID',
    MODIFY COLUMN `is_private`  TINYINT      NOT NULL DEFAULT 0 COMMENT '记录级私密：1=仅管理员可见 0=按权限可见',
    MODIFY COLUMN `tags`        VARCHAR(255) DEFAULT NULL COMMENT '标签（逗号分隔）',
    MODIFY COLUMN `remind_date` DATE         DEFAULT NULL COMMENT '提醒日期（可选，用于到期提醒扫描）',
    MODIFY COLUMN `content`     TEXT         COMMENT '记事内容（正文）',
    MODIFY COLUMN `images`      JSON         DEFAULT NULL COMMENT '图片相对路径数组（如 /uploads/note/{记录ID}/xxx.jpg）',
    MODIFY COLUMN `shoot_date`  DATE         DEFAULT NULL COMMENT '拍摄日期',
    MODIFY COLUMN `location`    VARCHAR(128) DEFAULT NULL COMMENT '拍摄地点',
    MODIFY COLUMN `created_at`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    MODIFY COLUMN `updated_at`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '最后更新时间';

-- ----------------------------------------------------------------------------
-- 10. 证件档案表
-- ----------------------------------------------------------------------------
ALTER TABLE `homelog_idoc`
    MODIFY COLUMN `id`              BIGINT       NOT NULL AUTO_INCREMENT COMMENT '证件档案主键ID',
    MODIFY COLUMN `space_id`        BIGINT       NOT NULL COMMENT '所属家庭空间ID',
    MODIFY COLUMN `title`           VARCHAR(128) DEFAULT NULL COMMENT '记录标题（可空）',
    MODIFY COLUMN `creator_id`      BIGINT       NOT NULL COMMENT '创建者用户ID',
    MODIFY COLUMN `is_private`      TINYINT      NOT NULL DEFAULT 0 COMMENT '记录级私密：1=仅管理员可见 0=按权限可见',
    MODIFY COLUMN `tags`            VARCHAR(255) DEFAULT NULL COMMENT '标签（逗号分隔）',
    MODIFY COLUMN `remind_date`     DATE         DEFAULT NULL COMMENT '提醒日期（可选，用于到期提醒扫描）',
    MODIFY COLUMN `doc_type`        VARCHAR(32)  NOT NULL COMMENT '证件类型：id_card=身份证 passport=护照 driver_license=驾驶证 medical_insurance=医保卡 policy=保单 other=其他',
    MODIFY COLUMN `doc_number`      VARCHAR(128) DEFAULT NULL COMMENT '证件号码（私密字段：非管理员不可见）',
    MODIFY COLUMN `holder_id`       BIGINT       NOT NULL COMMENT '持有人（成员用户ID）',
    MODIFY COLUMN `issue_date`      DATE         DEFAULT NULL COMMENT '签发日期',
    MODIFY COLUMN `expire_date`     DATE         DEFAULT NULL COMMENT '有效期（证件到期日）',
    MODIFY COLUMN `issue_authority` VARCHAR(128) DEFAULT NULL COMMENT '发证机关',
    MODIFY COLUMN `remark`          TEXT         COMMENT '备注说明',
    MODIFY COLUMN `images`          JSON         DEFAULT NULL COMMENT '扫描件相对路径数组（如 /uploads/idoc/{记录ID}/xxx.jpg）',
    MODIFY COLUMN `created_at`      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    MODIFY COLUMN `updated_at`      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '最后更新时间';

-- ----------------------------------------------------------------------------
-- 11. 副业表
-- ----------------------------------------------------------------------------
ALTER TABLE `homelog_sidejob`
    MODIFY COLUMN `id`           BIGINT        NOT NULL AUTO_INCREMENT COMMENT '副业主键ID',
    MODIFY COLUMN `space_id`     BIGINT        NOT NULL COMMENT '所属家庭空间ID',
    MODIFY COLUMN `title`        VARCHAR(128)  DEFAULT NULL COMMENT '副业名称',
    MODIFY COLUMN `creator_id`   BIGINT        NOT NULL COMMENT '创建者用户ID',
    MODIFY COLUMN `is_private`   TINYINT       NOT NULL DEFAULT 0 COMMENT '记录级私密：1=仅管理员可见 0=按权限可见',
    MODIFY COLUMN `tags`         VARCHAR(255)  DEFAULT NULL COMMENT '标签（逗号分隔）',
    MODIFY COLUMN `remind_date`  DATE          DEFAULT NULL COMMENT '提醒日期（可选，用于到期提醒扫描）',
    MODIFY COLUMN `category`     VARCHAR(32)   DEFAULT NULL COMMENT '副业类型：writing=写作 design=设计 ecommerce=电商 media=自媒体 translation=翻译 coding=编程 live=直播 other=其他',
    MODIFY COLUMN `status`       VARCHAR(32)   DEFAULT NULL COMMENT '副业状态：active=进行中 paused=暂停 done=已完成',
    MODIFY COLUMN `start_date`   DATE          DEFAULT NULL COMMENT '开始日期',
    MODIFY COLUMN `income`       DECIMAL(12,2) DEFAULT NULL COMMENT '收入金额（单位：元）',
    MODIFY COLUMN `cost`         DECIMAL(12,2) DEFAULT NULL COMMENT '支出金额（单位：元）',
    MODIFY COLUMN `settle_cycle` VARCHAR(16)   DEFAULT NULL COMMENT '结算周期：one_time=单次 daily=日结 weekly=周结 monthly=月结',
    MODIFY COLUMN `client`       VARCHAR(128)  DEFAULT NULL COMMENT '客户或平台名称',
    MODIFY COLUMN `owner_id`     BIGINT        DEFAULT NULL COMMENT '负责人（成员用户ID）',
    MODIFY COLUMN `remark`       TEXT          COMMENT '备注说明',
    MODIFY COLUMN `images`       JSON          DEFAULT NULL COMMENT '凭证截图相对路径数组（如 /uploads/sidejob/{记录ID}/xxx.jpg）',
    MODIFY COLUMN `created_at`   DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    MODIFY COLUMN `updated_at`   DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '最后更新时间';