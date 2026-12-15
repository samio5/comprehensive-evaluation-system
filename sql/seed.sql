-- =====================================================================
-- Seed data: organization, test accounts, evaluation rules, demo records
-- Author: Sam
--
-- Run after schema.sql:  mysql -u root -p < sql/seed.sql
-- Every account's password is 123456 (stored as a BCrypt hash).
--
-- Test accounts (one or more per role):
--   admin     ADMIN       all data
--   advisor   ADVISOR     classes 1 and 2
--   advisor2  ADVISOR     class 3
--   rep       CLASS_REP   class 1 (also a student of class 1)
--   student   STUDENT     class 1
-- =====================================================================

USE student_eval;

-- BCrypt hash of "123456", cost 10
SET @pwd = '$2a$10$QdA2DwMFhOjxtSWh1DjPXe5ggO7Bjt7ZWI1UX7UeNkabWcLS0.bL2';

-- ---------------------------------------------------------------------
-- Organization
-- ---------------------------------------------------------------------

INSERT INTO major (id, name) VALUES
    (1, 'Computer Science and Technology'),
    (2, 'Software Engineering');

INSERT INTO clazz (id, name, major_id, grade_year) VALUES
    (1, '2024 Computer Science 1', 1, 2024),
    (2, '2024 Computer Science 2', 1, 2024),
    (3, '2024 Software Engineering 1', 2, 2024);

INSERT INTO sys_user (id, username, password_hash, real_name, role, class_id) VALUES
    (1,  'admin',    @pwd, 'System Administrator', 'ADMIN',     NULL),
    (2,  'advisor',  @pwd, 'Wang Fang',            'ADVISOR',   NULL),
    (3,  'advisor2', @pwd, 'Chen Jie',             'ADVISOR',   NULL),
    (4,  'rep',      @pwd, 'Zhou Min',             'CLASS_REP', 1),
    (5,  'student',  @pwd, 'Zhang Wei',            'STUDENT',   1),
    (6,  'stu1003',  @pwd, 'Liu Yang',             'STUDENT',   1),
    (7,  'stu1004',  @pwd, 'Huang Li',             'STUDENT',   1),
    (8,  'rep2',     @pwd, 'Wu Hao',               'CLASS_REP', 2),
    (9,  'stu2002',  @pwd, 'Xu Jing',              'STUDENT',   2),
    (10, 'stu2003',  @pwd, 'Sun Lei',              'STUDENT',   2),
    (11, 'rep3',     @pwd, 'Ma Lin',               'CLASS_REP', 3),
    (12, 'stu3002',  @pwd, 'Zhu Qing',             'STUDENT',   3),
    (13, 'stu3003',  @pwd, 'Hu Bo',                'STUDENT',   3);

-- advisor looks after classes 1 and 2, advisor2 after class 3
INSERT INTO advisor_class (advisor_id, class_id) VALUES
    (2, 1),
    (2, 2),
    (3, 3);

-- ---------------------------------------------------------------------
-- Evaluation configuration
-- ---------------------------------------------------------------------

INSERT INTO eval_period (id, name, start_date, end_date, is_active, score_mode) VALUES
    (1, '2025-2026 Academic Year', '2025-09-01', '2026-08-31', 1, 'SUM');

-- Weights add up to 1 and are only used in WEIGHTED mode.
INSERT INTO eval_category (id, name, type, weight, max_points, sort_order) VALUES
    (1, 'Academic Performance',         'BASE',      0.60, 100, 1),
    (2, 'Civic & Ethical Conduct',      'BONUS',     0.10,  10, 2),
    (3, 'Cultural & Sports Activities', 'BONUS',     0.10,  10, 3),
    (4, 'Volunteer Service',            'BONUS',     0.10,  10, 4),
    (5, 'Competition Awards',           'BONUS',     0.10,  20, 5),
    (6, 'Disciplinary Deductions',      'DEDUCTION', 0.00,  30, 6);

INSERT INTO score_rule (id, category_id, name, default_points) VALUES
    (1,  2, 'Outstanding student leader award',          5),
    (2,  2, 'Good deed recognised by the school',        3),
    (3,  2, 'Party or League activity participation',    2),
    (4,  3, 'Sports meeting medal',                      3),
    (5,  3, 'Cultural performance',                      2),
    (6,  3, 'Student club leadership',                   2),
    (7,  4, 'Volunteer service, per 10 hours',           1),
    (8,  4, 'Major volunteer event',                     3),
    (9,  5, 'National competition prize',               10),
    (10, 5, 'Provincial competition prize',              6),
    (11, 5, 'School competition prize',                  3),
    (12, 6, 'Warning',                                   5),
    (13, 6, 'Serious warning',                          10),
    (14, 6, 'Unexcused absence, per class',              0.5);

-- ---------------------------------------------------------------------
-- Demo records for period 1
-- ---------------------------------------------------------------------

-- Base academic scores, entered by the advisor of each class
INSERT INTO base_score (student_id, period_id, academic_score, entered_by) VALUES
    (4,  1, 86.50, 2),
    (5,  1, 82.00, 2),
    (6,  1, 88.25, 2),
    (7,  1, 79.00, 2),
    (8,  1, 84.00, 2),
    (9,  1, 90.50, 2),
    (10, 1, 76.75, 2),
    (11, 1, 85.00, 3),
    (12, 1, 81.50, 3),
    (13, 1, 87.00, 3);

INSERT INTO deduction_record (student_id, period_id, category_id, points, reason, entered_by) VALUES
    (7, 1, 6, 5.00, 'Warning for missing the dormitory safety inspection', 2);

-- Applications in every status so each role has something to review
INSERT INTO bonus_application
    (id, student_id, period_id, category_id, rule_id, title, description, claimed_points, final_points, status, version)
VALUES
    (1, 5,  1, 4, 8,  'City marathon volunteer',           'Served at a water station for the city marathon.', 3.00, 3.00, 'APPROVED',        2),
    (2, 5,  1, 5, 10, 'Provincial programming contest',    'Second prize in the provincial programming contest.', 6.00, NULL, 'PENDING_REP',     0),
    (3, 6,  1, 3, 4,  'Sports meeting 400 m silver medal', NULL,                                                3.00, NULL, 'PENDING_ADVISOR', 1),
    (4, 7,  1, 2, 2,  'Returned lost wallet',              'Returned a lost wallet to its owner.',              3.00, NULL, 'RETURNED',        1),
    (5, 5,  1, 3, 6,  'Robotics club leader',              'Draft, not submitted yet.',                         2.00, NULL, 'DRAFT',           0),
    (6, 6,  1, 5, 11, 'School maths competition',          'Claimed without a certificate.',                    3.00, NULL, 'REJECTED',        1),
    (7, 9,  1, 5, 9,  'National mathematical modelling',   'First prize, national round.',                     10.00, 10.00, 'APPROVED',       2),
    (8, 12, 1, 4, 7,  'Community library volunteering',    '30 hours at the community library.',                3.00, NULL, 'PENDING_REP',     0);

-- Review history that matches the statuses above (tier 0 = student, 1 = rep, 2 = advisor)
INSERT INTO review_record (application_id, reviewer_id, tier, action, from_status, to_status, comment) VALUES
    (1, 5,  0, 'SUBMIT',  'DRAFT',           'PENDING_REP',     NULL),
    (1, 4,  1, 'APPROVE', 'PENDING_REP',     'PENDING_ADVISOR', 'Certificate checked.'),
    (1, 2,  2, 'CONFIRM', 'PENDING_ADVISOR', 'APPROVED',        'Confirmed, 3 points.'),
    (2, 5,  0, 'SUBMIT',  'DRAFT',           'PENDING_REP',     NULL),
    (3, 6,  0, 'SUBMIT',  'DRAFT',           'PENDING_REP',     NULL),
    (3, 4,  1, 'APPROVE', 'PENDING_REP',     'PENDING_ADVISOR', 'Result list confirms the medal.'),
    (4, 7,  0, 'SUBMIT',  'DRAFT',           'PENDING_REP',     NULL),
    (4, 4,  1, 'RETURN',  'PENDING_REP',     'RETURNED',        'Please attach the thank-you letter from the owner.'),
    (6, 6,  0, 'SUBMIT',  'DRAFT',           'PENDING_REP',     NULL),
    (6, 4,  1, 'REJECT',  'PENDING_REP',     'REJECTED',        'No proof of the prize was provided.'),
    (7, 9,  0, 'SUBMIT',  'DRAFT',           'PENDING_REP',     NULL),
    (7, 8,  1, 'APPROVE', 'PENDING_REP',     'PENDING_ADVISOR', 'Certificate checked.'),
    (7, 2,  2, 'CONFIRM', 'PENDING_ADVISOR', 'APPROVED',        'Confirmed, 10 points.'),
    (8, 12, 0, 'SUBMIT',  'DRAFT',           'PENDING_REP',     NULL);
