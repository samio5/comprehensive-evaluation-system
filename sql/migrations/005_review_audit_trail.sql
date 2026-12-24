-- Apply once to an existing M3 or M4 database while the application is stopped.
-- Fresh installations use sql/schema.sql. Historical event names are left unknown.
USE student_eval;

ALTER TABLE review_record
    ADD COLUMN reviewer_name VARCHAR(32) NULL COMMENT 'Name at event time, NULL for legacy events'
        AFTER reviewer_id,
    DROP FOREIGN KEY fk_review_app,
    ADD CONSTRAINT fk_review_application FOREIGN KEY (application_id)
        REFERENCES bonus_application (id) ON DELETE RESTRICT;

CREATE TRIGGER review_record_no_update BEFORE UPDATE ON review_record
FOR EACH ROW SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Review history is append-only';

CREATE TRIGGER review_record_no_delete BEFORE DELETE ON review_record
FOR EACH ROW SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Review history is append-only';
