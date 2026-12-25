-- 企业智能知识库系统 MVP 建表脚本（10 张表）
-- 由 Spring Boot sql.init 自动执行，CREATE TABLE IF NOT EXISTS 保证可重复执行

CREATE TABLE IF NOT EXISTS sys_user (
    id            BIGINT AUTO_INCREMENT PRIMARY KEY,
    username      VARCHAR(50)  NOT NULL UNIQUE,
    password      VARCHAR(100) NOT NULL,
    real_name     VARCHAR(50)  NOT NULL,
    email         VARCHAR(100),
    avatar        VARCHAR(255),
    role          VARCHAR(20)  NOT NULL DEFAULT 'MEMBER',
    dept_id       BIGINT       DEFAULT NULL COMMENT '所属部门',
    status        TINYINT      NOT NULL DEFAULT 1,
    create_time   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    is_deleted    TINYINT      NOT NULL DEFAULT 0
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户表';

-- 兼容老库：如果 sys_user 已存在但没有 dept_id 列，补上（列已存在时会报错，靠 continue-on-error 跳过）
ALTER TABLE sys_user ADD COLUMN dept_id BIGINT DEFAULT NULL COMMENT '所属部门';

CREATE TABLE IF NOT EXISTS kb_department (
    id            BIGINT AUTO_INCREMENT PRIMARY KEY,
    name          VARCHAR(64)  NOT NULL UNIQUE COMMENT '部门名',
    code          VARCHAR(32)  UNIQUE COMMENT '部门编码',
    leader_id     BIGINT       DEFAULT NULL COMMENT '部门负责人 user_id',
    create_time   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='部门表';

-- 初始部门数据（重复执行靠 name/code 唯一键跳过）
INSERT INTO kb_department(name, code) VALUES
  ('产品部', 'PRODUCT'),
  ('技术部', 'TECH'),
  ('设计部', 'DESIGN'),
  ('运营部', 'OPERATION');

CREATE TABLE IF NOT EXISTS kb_space (
    id            BIGINT AUTO_INCREMENT PRIMARY KEY,
    name          VARCHAR(200) NOT NULL,
    description   TEXT,
    visibility    TINYINT      NOT NULL DEFAULT 1 COMMENT '1私有 2部门内 3公开',
    dept_id       BIGINT       DEFAULT NULL COMMENT 'DEPT 类型空间绑定的部门',
    owner_id      BIGINT       NOT NULL,
    create_time   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    is_deleted    TINYINT      NOT NULL DEFAULT 0,
    INDEX idx_owner (owner_id),
    INDEX idx_visibility (visibility)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='知识空间';

-- 兼容老库：给 kb_space 补 dept_id 列（已存在时靠 continue-on-error 跳过）
ALTER TABLE kb_space ADD COLUMN dept_id BIGINT DEFAULT NULL COMMENT 'DEPT 类型空间绑定的部门';

CREATE TABLE IF NOT EXISTS kb_space_member (
    id            BIGINT AUTO_INCREMENT PRIMARY KEY,
    space_id      BIGINT NOT NULL,
    user_id       BIGINT NOT NULL,
    create_time   DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_space_user (space_id, user_id),
    INDEX idx_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='空间成员';

CREATE TABLE IF NOT EXISTS kb_directory (
    id            BIGINT AUTO_INCREMENT PRIMARY KEY,
    space_id      BIGINT      NOT NULL,
    parent_id     BIGINT      NOT NULL DEFAULT 0,
    name          VARCHAR(200) NOT NULL,
    sort_order    INT         NOT NULL DEFAULT 0,
    create_time   DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time   DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    is_deleted    TINYINT     NOT NULL DEFAULT 0,
    INDEX idx_space_parent (space_id, parent_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='目录';

CREATE TABLE IF NOT EXISTS kb_document (
    id               BIGINT AUTO_INCREMENT PRIMARY KEY,
    space_id         BIGINT      NOT NULL,
    directory_id     BIGINT      NOT NULL,
    title            VARCHAR(300) NOT NULL,
    file_name        VARCHAR(300),
    file_type        VARCHAR(20),
    storage_key      VARCHAR(500),
    content_type     VARCHAR(20) NOT NULL DEFAULT 'ONLINE_MD' COMMENT 'UPLOADED / ONLINE_MD',
    content          MEDIUMTEXT,
    chunk_count      INT     NOT NULL DEFAULT 0,
    es_indexed       TINYINT NOT NULL DEFAULT 0 COMMENT '0未索引 1已索引 2失败',
    browse_count     INT     NOT NULL DEFAULT 0,
    creator_id       BIGINT  NOT NULL,
    create_time      DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time      DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    is_deleted       TINYINT NOT NULL DEFAULT 0,
    INDEX idx_space_dir (space_id, directory_id),
    INDEX idx_creator (creator_id),
    INDEX idx_update_time (update_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='文档';

CREATE TABLE IF NOT EXISTS kb_doc_version (
    id               BIGINT AUTO_INCREMENT PRIMARY KEY,
    doc_id           BIGINT       NOT NULL,
    version_no       INT          NOT NULL,
    title_snapshot   VARCHAR(300) NOT NULL,
    content_snapshot MEDIUMTEXT,
    editor_id        BIGINT,
    create_time      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_doc (doc_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='文档版本';

CREATE TABLE IF NOT EXISTS kb_tag (
    id         BIGINT AUTO_INCREMENT PRIMARY KEY,
    name       VARCHAR(50) NOT NULL UNIQUE,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='标签';

CREATE TABLE IF NOT EXISTS kb_doc_tag (
    id         BIGINT AUTO_INCREMENT PRIMARY KEY,
    doc_id     BIGINT NOT NULL,
    tag_id     BIGINT NOT NULL,
    UNIQUE KEY uk_doc_tag (doc_id, tag_id),
    INDEX idx_tag (tag_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='文档标签关联';

CREATE TABLE IF NOT EXISTS kb_rag_conversation (
    id            BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id       BIGINT       NOT NULL,
    title         VARCHAR(200),
    create_time   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='RAG会话';

CREATE TABLE IF NOT EXISTS kb_rag_message (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    conversation_id BIGINT        NOT NULL,
    role            VARCHAR(10)   NOT NULL,
    content         MEDIUMTEXT    NOT NULL,
    citations       JSON,
    confidence      DECIMAL(3,2),
    create_time     DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_conv (conversation_id, create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='RAG消息';

CREATE TABLE IF NOT EXISTS kb_user_favorite (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id     BIGINT      NOT NULL,
    doc_id      BIGINT      NOT NULL,
    create_time DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_user_doc (user_id, doc_id),
    INDEX idx_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户文档收藏';

CREATE TABLE IF NOT EXISTS kb_user_footprint (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id         BIGINT   NOT NULL,
    doc_id          BIGINT   NOT NULL,
    visit_count     INT      NOT NULL DEFAULT 1,
    last_visit_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_user_doc (user_id, doc_id),
    INDEX idx_user_time (user_id, last_visit_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户文档阅读足迹';
