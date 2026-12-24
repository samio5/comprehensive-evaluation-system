-- Apply once to an existing M2 database. Fresh installations use sql/schema.sql.
USE student_eval;

ALTER TABLE score_summary
    ADD COLUMN score_mode VARCHAR(16) NULL COMMENT 'Mode of this calculated snapshot',
    ADD COLUMN breakdown_json TEXT NULL COMMENT 'Itemized values from the same calculation';
