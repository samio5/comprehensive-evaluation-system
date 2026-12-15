-- Small, fixed data set for automated tests. Every password is 123456.

INSERT INTO major (id, name) VALUES (1, 'Computer Science and Technology');

INSERT INTO clazz (id, name, major_id, grade_year) VALUES
    (1, '2024 Computer Science 1', 1, 2024),
    (2, '2024 Computer Science 2', 1, 2024);

INSERT INTO sys_user (id, username, password_hash, real_name, role, class_id, status) VALUES
    (1, 'admin',    '$2a$10$QdA2DwMFhOjxtSWh1DjPXe5ggO7Bjt7ZWI1UX7UeNkabWcLS0.bL2', 'System Administrator', 'ADMIN',     NULL, 1),
    (2, 'advisor',  '$2a$10$QdA2DwMFhOjxtSWh1DjPXe5ggO7Bjt7ZWI1UX7UeNkabWcLS0.bL2', 'Wang Fang',            'ADVISOR',   NULL, 1),
    (3, 'rep',      '$2a$10$QdA2DwMFhOjxtSWh1DjPXe5ggO7Bjt7ZWI1UX7UeNkabWcLS0.bL2', 'Zhou Min',             'CLASS_REP', 1,    1),
    (4, 'student',  '$2a$10$QdA2DwMFhOjxtSWh1DjPXe5ggO7Bjt7ZWI1UX7UeNkabWcLS0.bL2', 'Zhang Wei',            'STUDENT',   1,    1),
    (5, 'stu2',     '$2a$10$QdA2DwMFhOjxtSWh1DjPXe5ggO7Bjt7ZWI1UX7UeNkabWcLS0.bL2', 'Xu Jing',              'STUDENT',   2,    1),
    (6, 'disabled', '$2a$10$QdA2DwMFhOjxtSWh1DjPXe5ggO7Bjt7ZWI1UX7UeNkabWcLS0.bL2', 'Disabled Student',     'STUDENT',   1,    0);

INSERT INTO advisor_class (advisor_id, class_id) VALUES (2, 1), (2, 2);

INSERT INTO eval_period (id, name, start_date, end_date, is_active, score_mode) VALUES
    (1, '2025-2026 Academic Year', '2025-09-01', '2026-08-31', 1, 'SUM');

INSERT INTO eval_category (id, name, type, weight, max_points, sort_order) VALUES
    (1, 'Academic Performance', 'BASE',  0.60, 100, 1),
    (2, 'Volunteer Service',    'BONUS', 0.10,  10, 2);

INSERT INTO score_rule (id, category_id, name, default_points) VALUES
    (1, 2, 'Major volunteer event', 3);

INSERT INTO bonus_application
    (id, student_id, period_id, category_id, rule_id, title, claimed_points, status, version)
VALUES
    (1, 4, 1, 2, 1, 'City marathon volunteer', 3.00, 'PENDING_REP', 0);
