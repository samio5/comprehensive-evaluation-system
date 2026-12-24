-- =====================================================================
-- Student Comprehensive Evaluation & Conduct Credit Management System
-- Database schema (MySQL 8.0.16+)
-- Author: Sam
--
-- Usage:  mysql -u root -p < sql/schema.sql
--         mysql -u root -p < sql/seed.sql
-- Re-running this script drops and recreates the database.
-- =====================================================================

DROP DATABASE IF EXISTS student_eval;
CREATE DATABASE student_eval DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE student_eval;

-- ---------------------------------------------------------------------
-- Organization
-- ---------------------------------------------------------------------

CREATE TABLE major (
    id         BIGINT       NOT NULL AUTO_INCREMENT,
    name       VARCHAR(64)  NOT NULL,
    created_at DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_major_name (name)
) ENGINE = InnoDB COMMENT = 'Major (programme of study)';

CREATE TABLE clazz (
    id         BIGINT       NOT NULL AUTO_INCREMENT,
    name       VARCHAR(64)  NOT NULL,
    major_id   BIGINT       NOT NULL,
    grade_year SMALLINT     NOT NULL COMMENT 'Enrolment year, e.g. 2024',
    created_at DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_clazz_name (name),
    CONSTRAINT fk_clazz_major FOREIGN KEY (major_id) REFERENCES major (id)
) ENGINE = InnoDB COMMENT = 'Class of students';

CREATE TABLE sys_user (
    id            BIGINT       NOT NULL AUTO_INCREMENT,
    username      VARCHAR(32)  NOT NULL,
    password_hash VARCHAR(100) NOT NULL COMMENT 'BCrypt hash',
    real_name     VARCHAR(32)  NOT NULL,
    role          VARCHAR(16)  NOT NULL,
    class_id      BIGINT       NULL COMMENT 'Required for STUDENT and CLASS_REP',
    status        TINYINT      NOT NULL DEFAULT 1 COMMENT '1 enabled, 0 disabled',
    created_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_user_username (username),
    KEY idx_user_class (class_id),
    CONSTRAINT fk_user_class FOREIGN KEY (class_id) REFERENCES clazz (id),
    CONSTRAINT ck_user_role CHECK (role IN ('STUDENT', 'CLASS_REP', 'ADVISOR', 'ADMIN')),
    CONSTRAINT ck_user_status CHECK (status IN (0, 1)),
    -- Students and class representatives must belong to a class.
    CONSTRAINT ck_user_class CHECK (role NOT IN ('STUDENT', 'CLASS_REP') OR class_id IS NOT NULL)
) ENGINE = InnoDB COMMENT = 'User account of any role';

CREATE TABLE advisor_class (
    advisor_id BIGINT NOT NULL,
    class_id   BIGINT NOT NULL,
    PRIMARY KEY (advisor_id, class_id),
    KEY idx_advisor_class_class (class_id),
    CONSTRAINT fk_ac_advisor FOREIGN KEY (advisor_id) REFERENCES sys_user (id) ON DELETE CASCADE,
    CONSTRAINT fk_ac_class FOREIGN KEY (class_id) REFERENCES clazz (id) ON DELETE CASCADE
) ENGINE = InnoDB COMMENT = 'Classes assigned to each advisor';

-- ---------------------------------------------------------------------
-- Evaluation configuration
-- ---------------------------------------------------------------------

CREATE TABLE eval_period (
    id         BIGINT      NOT NULL AUTO_INCREMENT,
    name       VARCHAR(64) NOT NULL,
    start_date DATE        NOT NULL,
    end_date   DATE        NOT NULL,
    is_active  TINYINT     NOT NULL DEFAULT 0,
    score_mode VARCHAR(16) NOT NULL DEFAULT 'SUM' COMMENT 'SUM or WEIGHTED',
    created_at DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_period_name (name),
    CONSTRAINT ck_period_dates CHECK (end_date >= start_date),
    CONSTRAINT ck_period_mode CHECK (score_mode IN ('SUM', 'WEIGHTED'))
) ENGINE = InnoDB COMMENT = 'Evaluation period, usually one academic year';

CREATE TABLE eval_category (
    id         BIGINT       NOT NULL AUTO_INCREMENT,
    name       VARCHAR(64)  NOT NULL,
    type       VARCHAR(16)  NOT NULL COMMENT 'BASE, BONUS or DEDUCTION',
    weight     DECIMAL(4,2) NOT NULL DEFAULT 0 COMMENT 'Used in WEIGHTED mode',
    max_points DECIMAL(6,2) NOT NULL COMMENT 'Cap per student per period',
    sort_order INT          NOT NULL DEFAULT 0,
    enabled    TINYINT      NOT NULL DEFAULT 1,
    PRIMARY KEY (id),
    UNIQUE KEY uk_category_name (name),
    CONSTRAINT ck_category_type CHECK (type IN ('BASE', 'BONUS', 'DEDUCTION')),
    CONSTRAINT ck_category_weight CHECK (weight BETWEEN 0 AND 1),
    CONSTRAINT ck_category_max CHECK (max_points >= 0)
) ENGINE = InnoDB COMMENT = 'Evaluation category';

CREATE TABLE score_rule (
    id             BIGINT       NOT NULL AUTO_INCREMENT,
    category_id    BIGINT       NOT NULL,
    name           VARCHAR(128) NOT NULL,
    default_points DECIMAL(6,2) NOT NULL,
    enabled        TINYINT      NOT NULL DEFAULT 1,
    PRIMARY KEY (id),
    UNIQUE KEY uk_rule_category_name (category_id, name),
    CONSTRAINT fk_rule_category FOREIGN KEY (category_id) REFERENCES eval_category (id),
    CONSTRAINT ck_rule_points CHECK (default_points >= 0)
) ENGINE = InnoDB COMMENT = 'Scoring rule inside a category';

-- ---------------------------------------------------------------------
-- Applications and review
-- ---------------------------------------------------------------------

CREATE TABLE bonus_application (
    id             BIGINT        NOT NULL AUTO_INCREMENT,
    student_id     BIGINT        NOT NULL,
    period_id      BIGINT        NOT NULL,
    category_id    BIGINT        NOT NULL,
    rule_id        BIGINT        NOT NULL,
    title          VARCHAR(128)  NOT NULL,
    description    VARCHAR(1000) NULL,
    claimed_points DECIMAL(6,2)  NOT NULL,
    final_points   DECIMAL(6,2)  NULL COMMENT 'Set by the advisor on confirmation',
    status         VARCHAR(20)   NOT NULL DEFAULT 'DRAFT',
    version        INT           NOT NULL DEFAULT 0 COMMENT 'Optimistic lock',
    created_at     DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at     DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_app_student_period (student_id, period_id),
    KEY idx_app_status (status),
    CONSTRAINT fk_app_student FOREIGN KEY (student_id) REFERENCES sys_user (id),
    CONSTRAINT fk_app_period FOREIGN KEY (period_id) REFERENCES eval_period (id),
    CONSTRAINT fk_app_category FOREIGN KEY (category_id) REFERENCES eval_category (id),
    CONSTRAINT fk_app_rule FOREIGN KEY (rule_id) REFERENCES score_rule (id),
    CONSTRAINT ck_app_status CHECK (status IN
        ('DRAFT', 'PENDING_REP', 'PENDING_ADVISOR', 'APPROVED', 'REJECTED', 'RETURNED')),
    CONSTRAINT ck_app_claimed CHECK (claimed_points > 0),
    CONSTRAINT ck_app_final CHECK (final_points IS NULL OR final_points >= 0)
) ENGINE = InnoDB COMMENT = 'Student bonus-point application';

CREATE TABLE attachment (
    id             BIGINT       NOT NULL AUTO_INCREMENT,
    application_id BIGINT       NOT NULL,
    original_name  VARCHAR(255) NOT NULL,
    stored_path    VARCHAR(255) NOT NULL COMMENT 'Relative to the uploads folder',
    file_size      BIGINT       NOT NULL,
    content_type   VARCHAR(100) NOT NULL,
    created_at     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_attachment_app (application_id),
    CONSTRAINT fk_attachment_app FOREIGN KEY (application_id)
        REFERENCES bonus_application (id) ON DELETE CASCADE,
    CONSTRAINT ck_attachment_size CHECK (file_size BETWEEN 1 AND 5242880)
) ENGINE = InnoDB COMMENT = 'Supporting file stored on local disk';

CREATE TABLE review_record (
    id             BIGINT       NOT NULL AUTO_INCREMENT,
    application_id BIGINT       NOT NULL,
    reviewer_id    BIGINT       NOT NULL COMMENT 'The student for SUBMIT actions',
    reviewer_name  VARCHAR(32)  NULL COMMENT 'Name at event time, NULL for legacy events',
    tier           TINYINT      NOT NULL COMMENT '0 student, 1 class rep, 2 advisor',
    action         VARCHAR(16)  NOT NULL,
    from_status    VARCHAR(20)  NOT NULL,
    to_status      VARCHAR(20)  NOT NULL,
    comment        VARCHAR(500) NULL,
    created_at     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_review_app (application_id),
    CONSTRAINT fk_review_application FOREIGN KEY (application_id)
        REFERENCES bonus_application (id) ON DELETE RESTRICT,
    CONSTRAINT fk_review_user FOREIGN KEY (reviewer_id) REFERENCES sys_user (id),
    CONSTRAINT ck_review_tier CHECK (tier IN (0, 1, 2)),
    CONSTRAINT ck_review_action CHECK (action IN ('SUBMIT', 'APPROVE', 'REJECT', 'RETURN', 'CONFIRM'))
) ENGINE = InnoDB COMMENT = 'Audit trail of every status change';

CREATE TRIGGER review_record_no_update BEFORE UPDATE ON review_record
FOR EACH ROW SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Review history is append-only';

CREATE TRIGGER review_record_no_delete BEFORE DELETE ON review_record
FOR EACH ROW SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Review history is append-only';

-- ---------------------------------------------------------------------
-- Scores
-- ---------------------------------------------------------------------

CREATE TABLE base_score (
    id             BIGINT       NOT NULL AUTO_INCREMENT,
    student_id     BIGINT       NOT NULL,
    period_id      BIGINT       NOT NULL,
    academic_score DECIMAL(6,2) NOT NULL,
    entered_by     BIGINT       NOT NULL,
    created_at     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_base_student_period (student_id, period_id),
    CONSTRAINT fk_base_student FOREIGN KEY (student_id) REFERENCES sys_user (id),
    CONSTRAINT fk_base_period FOREIGN KEY (period_id) REFERENCES eval_period (id),
    CONSTRAINT fk_base_entered FOREIGN KEY (entered_by) REFERENCES sys_user (id),
    CONSTRAINT ck_base_range CHECK (academic_score BETWEEN 0 AND 100)
) ENGINE = InnoDB COMMENT = 'Base academic score per student and period';

CREATE TABLE deduction_record (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    student_id  BIGINT       NOT NULL,
    period_id   BIGINT       NOT NULL,
    category_id BIGINT       NOT NULL,
    points      DECIMAL(6,2) NOT NULL COMMENT 'Positive value that is subtracted',
    reason      VARCHAR(255) NOT NULL,
    entered_by  BIGINT       NOT NULL,
    created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_deduction_student_period (student_id, period_id),
    CONSTRAINT fk_deduction_student FOREIGN KEY (student_id) REFERENCES sys_user (id),
    CONSTRAINT fk_deduction_period FOREIGN KEY (period_id) REFERENCES eval_period (id),
    CONSTRAINT fk_deduction_category FOREIGN KEY (category_id) REFERENCES eval_category (id),
    CONSTRAINT fk_deduction_entered FOREIGN KEY (entered_by) REFERENCES sys_user (id),
    CONSTRAINT ck_deduction_points CHECK (points > 0)
) ENGINE = InnoDB COMMENT = 'Disciplinary deduction';

CREATE TABLE score_summary (
    id              BIGINT       NOT NULL AUTO_INCREMENT,
    student_id      BIGINT       NOT NULL,
    period_id       BIGINT       NOT NULL,
    class_id        BIGINT       NOT NULL,
    major_id        BIGINT       NOT NULL,
    base_score      DECIMAL(7,2) NOT NULL DEFAULT 0,
    bonus_score     DECIMAL(7,2) NOT NULL DEFAULT 0,
    deduction_score DECIMAL(7,2) NOT NULL DEFAULT 0,
    total_score     DECIMAL(7,2) NOT NULL DEFAULT 0,
    class_rank      INT          NOT NULL DEFAULT 0,
    major_rank      INT          NOT NULL DEFAULT 0,
    calculated_at   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    score_mode      VARCHAR(16)  NULL COMMENT 'Mode of this calculated snapshot',
    breakdown_json  TEXT         NULL COMMENT 'Itemized values from the same calculation',
    PRIMARY KEY (id),
    UNIQUE KEY uk_summary_student_period (student_id, period_id),
    KEY idx_summary_class (period_id, class_id),
    KEY idx_summary_major (period_id, major_id),
    CONSTRAINT fk_summary_student FOREIGN KEY (student_id) REFERENCES sys_user (id),
    CONSTRAINT fk_summary_period FOREIGN KEY (period_id) REFERENCES eval_period (id)
) ENGINE = InnoDB COMMENT = 'Calculated total score and rankings';
