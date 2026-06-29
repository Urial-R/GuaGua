-- ============================================================
-- 图书馆座位预约系统 — 数据库初始化脚本
-- 15 表 + 索引 + 默认配置
-- ============================================================

CREATE DATABASE IF NOT EXISTS library_seat
  DEFAULT CHARACTER SET utf8mb4
  DEFAULT COLLATE utf8mb4_unicode_ci;

USE library_seat;

-- ============================================================
-- 1. admin
-- ============================================================
DROP TABLE IF EXISTS admin;
CREATE TABLE admin (
  id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT 'PK',
  username    VARCHAR(64)  NOT NULL COMMENT 'username',
  password    VARCHAR(255) NOT NULL COMMENT 'BCrypt password',
  name        VARCHAR(64)  NOT NULL COMMENT 'name',
  role        VARCHAR(20)  NOT NULL DEFAULT 'normal' COMMENT 'role: super/normal',
  phone       VARCHAR(20)  DEFAULT NULL COMMENT 'phone',
  status      TINYINT(1)   NOT NULL DEFAULT 1 COMMENT '1=enabled 0=disabled',
  create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  is_deleted  TINYINT(1)   NOT NULL DEFAULT 0 COMMENT '0=not deleted 1=deleted',
  PRIMARY KEY (id),
  UNIQUE KEY uk_username (username, is_deleted)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- ============================================================
-- 2. student
-- ============================================================
DROP TABLE IF EXISTS student;
CREATE TABLE student (
  id                 BIGINT       NOT NULL AUTO_INCREMENT COMMENT 'PK',
  student_no         VARCHAR(32)  NOT NULL COMMENT 'student number',
  name               VARCHAR(64)  NOT NULL COMMENT 'name',
  password           VARCHAR(255) NOT NULL COMMENT 'BCrypt password',
  phone              VARCHAR(20)  DEFAULT NULL COMMENT 'phone',
  email              VARCHAR(128) DEFAULT NULL COMMENT 'email',
  status             VARCHAR(20)  NOT NULL DEFAULT 'normal' COMMENT 'normal/banned',
  max_reserve_count  INT          NOT NULL DEFAULT 3,
  credit_score       INT          NOT NULL DEFAULT 100,
  create_time        DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time        DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  is_deleted         TINYINT(1)   NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE KEY uk_student_no (student_no, is_deleted)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- ============================================================
-- 3. zone
-- ============================================================
DROP TABLE IF EXISTS zone;
CREATE TABLE zone (
  id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT 'PK',
  name        VARCHAR(128) NOT NULL COMMENT 'zone name',
  floor       INT          NOT NULL COMMENT 'floor',
  type        VARCHAR(20)  NOT NULL DEFAULT 'normal' COMMENT 'normal/study_room',
  min_people  INT          NOT NULL DEFAULT 1 COMMENT 'min people for study room',
  description VARCHAR(512) DEFAULT NULL,
  status      TINYINT(1)   NOT NULL DEFAULT 1 COMMENT '1=enabled 0=disabled',
  create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  is_deleted  TINYINT(1)   NOT NULL DEFAULT 0,
  PRIMARY KEY (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- ============================================================
-- 4. seat
-- ============================================================
DROP TABLE IF EXISTS seat;
CREATE TABLE seat (
  id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT 'PK',
  zone_id     BIGINT       NOT NULL COMMENT 'FK zone',
  seat_number VARCHAR(16)  NOT NULL,
  row_num     INT          NOT NULL,
  col_num     INT          NOT NULL,
  has_power   TINYINT(1)   NOT NULL DEFAULT 0 COMMENT '0=no 1=yes',
  has_lamp    TINYINT(1)   NOT NULL DEFAULT 0 COMMENT '0=no 1=yes',
  is_window   TINYINT(1)   NOT NULL DEFAULT 0 COMMENT '0=no 1=yes',
  seat_type   VARCHAR(20)  NOT NULL DEFAULT 'single' COMMENT 'single/double/carrel',
  status      VARCHAR(20)  NOT NULL DEFAULT 'active' COMMENT 'active/maint/disabled',
  qr_code     VARCHAR(64)  DEFAULT NULL COMMENT 'equals seat_id',
  create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  is_deleted  TINYINT(1)   NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE KEY uk_zone_seat (zone_id, seat_number, is_deleted),
  KEY idx_zone_id (zone_id),
  KEY idx_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- ============================================================
-- 5. reservation
-- ============================================================
DROP TABLE IF EXISTS reservation;
CREATE TABLE reservation (
  id                BIGINT       NOT NULL AUTO_INCREMENT COMMENT 'PK',
  seat_id           BIGINT       NOT NULL COMMENT 'FK seat',
  student_id        BIGINT       NOT NULL COMMENT 'FK student',
  start_time        DATETIME     NOT NULL,
  end_time          DATETIME     NOT NULL,
  status            VARCHAR(30)  NOT NULL DEFAULT 'pending' COMMENT 'pending/checked_in/completed/cancelled/auto_cancelled',
  sign_in_time      DATETIME     DEFAULT NULL,
  auto_cancel_reason VARCHAR(256) DEFAULT NULL,
  rule_lock         TINYINT(1)   NOT NULL DEFAULT 0,
  idempotency_key   VARCHAR(64)  NOT NULL,
  create_time       DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time       DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  is_deleted        TINYINT(1)   NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE KEY uk_idempotency (idempotency_key),
  KEY idx_seat_id (seat_id),
  KEY idx_student_id (student_id),
  KEY idx_status (status),
  KEY idx_start_time (start_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- ============================================================
-- 6. reservation_member
-- ============================================================
DROP TABLE IF EXISTS reservation_member;
CREATE TABLE reservation_member (
  id             BIGINT      NOT NULL AUTO_INCREMENT COMMENT 'PK',
  reservation_id BIGINT      NOT NULL,
  student_id     BIGINT      NOT NULL,
  status         VARCHAR(20) NOT NULL DEFAULT 'pending' COMMENT 'confirmed/pending',
  create_time    DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time    DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_reservation_id (reservation_id),
  KEY idx_student_id (student_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- ============================================================
-- 7. violation
-- ============================================================
DROP TABLE IF EXISTS violation;
CREATE TABLE violation (
  id               BIGINT       NOT NULL AUTO_INCREMENT COMMENT 'PK',
  student_id       BIGINT       NOT NULL,
  reservation_id   BIGINT       DEFAULT NULL,
  reason           VARCHAR(256) NOT NULL,
  deduction_points INT          NOT NULL DEFAULT 0,
  admin_id         BIGINT       DEFAULT 0 COMMENT '0=system',
  create_time      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_student_id (student_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- ============================================================
-- 8. message
-- ============================================================
DROP TABLE IF EXISTS message;
CREATE TABLE message (
  id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT 'PK',
  student_id  BIGINT       NOT NULL,
  title       VARCHAR(256) NOT NULL,
  content     TEXT         NOT NULL,
  type        VARCHAR(30)  NOT NULL DEFAULT 'system' COMMENT 'system/reservation/violation/report',
  is_read     TINYINT(1)   NOT NULL DEFAULT 0 COMMENT '0=unread 1=read',
  create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_student_id (student_id),
  KEY idx_is_read (is_read)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- ============================================================
-- 9. report
-- ============================================================
DROP TABLE IF EXISTS report;
CREATE TABLE report (
  id            BIGINT       NOT NULL AUTO_INCREMENT COMMENT 'PK',
  reporter_id   BIGINT       NOT NULL,
  target_res_id BIGINT       NOT NULL,
  reason        VARCHAR(128) NOT NULL,
  description   TEXT         DEFAULT NULL,
  status        VARCHAR(20)  NOT NULL DEFAULT 'pending' COMMENT 'pending/approved/rejected',
  admin_id      BIGINT       DEFAULT NULL,
  handle_time   DATETIME     DEFAULT NULL,
  handle_note   VARCHAR(512) DEFAULT NULL,
  create_time   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_reporter_id (reporter_id),
  KEY idx_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- ============================================================
-- 10. seat_exchange
-- ============================================================
DROP TABLE IF EXISTS seat_exchange;
CREATE TABLE seat_exchange (
  id                  BIGINT       NOT NULL AUTO_INCREMENT COMMENT 'PK',
  from_reservation_id BIGINT       NOT NULL,
  to_seat_id          BIGINT       NOT NULL,
  student_id          BIGINT       NOT NULL,
  reason              VARCHAR(256) NOT NULL,
  status              VARCHAR(20)  NOT NULL DEFAULT 'pending' COMMENT 'pending/approved/rejected',
  admin_id            BIGINT       DEFAULT NULL,
  handle_time         DATETIME     DEFAULT NULL,
  handle_note         VARCHAR(512) DEFAULT NULL,
  idempotency_key     VARCHAR(64)  NOT NULL,
  create_time         DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time         DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_exchange_idempotency (idempotency_key),
  KEY idx_student_id (student_id),
  KEY idx_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- ============================================================
-- 11. favorite
-- ============================================================
DROP TABLE IF EXISTS favorite;
CREATE TABLE favorite (
  id          BIGINT   NOT NULL AUTO_INCREMENT COMMENT 'PK',
  student_id  BIGINT   NOT NULL,
  seat_id     BIGINT   NOT NULL,
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_student_seat (student_id, seat_id),
  KEY idx_student_id (student_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- ============================================================
-- 12. operation_log
-- ============================================================
DROP TABLE IF EXISTS operation_log;
CREATE TABLE operation_log (
  id            BIGINT        NOT NULL AUTO_INCREMENT COMMENT 'PK',
  operator_type VARCHAR(20)   NOT NULL COMMENT 'admin/student',
  operator_id   BIGINT        NOT NULL,
  action        VARCHAR(128)  NOT NULL,
  target_type   VARCHAR(64)   DEFAULT NULL,
  target_id     BIGINT        DEFAULT NULL,
  detail        TEXT          DEFAULT NULL COMMENT 'JSON',
  create_time   DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time   DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_operator (operator_type, operator_id),
  KEY idx_create_time (create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- ============================================================
-- 13. system_config
-- ============================================================
DROP TABLE IF EXISTS system_config;
CREATE TABLE system_config (
  id           BIGINT       NOT NULL AUTO_INCREMENT COMMENT 'PK',
  config_key   VARCHAR(64)  NOT NULL,
  config_value VARCHAR(256) NOT NULL,
  value_type   VARCHAR(20)  NOT NULL DEFAULT 'string' COMMENT 'string/int/boolean',
  description  VARCHAR(256) DEFAULT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_config_key (config_key)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- ============================================================
-- 14. announcement
-- ============================================================
DROP TABLE IF EXISTS announcement;
CREATE TABLE announcement (
  id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT 'PK',
  title       VARCHAR(256) NOT NULL,
  content     TEXT         NOT NULL,
  is_pinned   TINYINT(1)   NOT NULL DEFAULT 0 COMMENT '0=no 1=yes',
  status      VARCHAR(20)  NOT NULL DEFAULT 'published' COMMENT 'published/draft/archived',
  expire_time DATETIME     DEFAULT NULL COMMENT 'NULL=permanent',
  admin_id    BIGINT       NOT NULL,
  create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_status (status),
  KEY idx_pinned (is_pinned)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- ============================================================
-- 15. feedback
-- ============================================================
DROP TABLE IF EXISTS feedback;
CREATE TABLE feedback (
  id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT 'PK',
  student_id  BIGINT       NOT NULL,
  title       VARCHAR(256) NOT NULL,
  content     TEXT         NOT NULL,
  reply       TEXT         DEFAULT NULL,
  reply_time  DATETIME     DEFAULT NULL,
  admin_id    BIGINT       DEFAULT NULL,
  status      VARCHAR(20)  NOT NULL DEFAULT 'pending' COMMENT 'pending/replied/archived',
  create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_student_id (student_id),
  KEY idx_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- ============================================================
-- Default system config
-- ============================================================
INSERT INTO system_config (config_key, config_value, value_type, description) VALUES
('max_reserve_hours',       '4',    'int',     'max reserve hours'),
('sign_in_grace_minutes',   '15',   'int',     'sign-in grace minutes'),
('cancel_deadline_minutes', '30',   'int',     'cancel deadline minutes before start'),
('default_max_count',       '3',    'int',     'default max concurrent reservations'),
('max_advance_days',        '7',    'int',     'max advance days'),
('open_time',               '08:00','string',  'library open time'),
('close_time',              '22:00','string',  'library close time'),
('time_slot_minutes',       '30',   'int',     'time slot interval minutes'),
('extend_max_minutes',      '60',   'int',     'max extend minutes'),
('auto_ban_score',          '0',    'int',     'auto ban credit score threshold'),
('no_show_points',          '5',    'int',     'no-show deduction points'),
('report_points',           '10',   'int',     'report verified deduction points'),
('gps_radius_meters',       '500',  'int',     'GPS sign-in radius meters'),
('credit_recovery_days',    '30',   'int',     'credit recovery period days'),
('credit_recovery_max_score','100', 'int',     'credit recovery max score');
