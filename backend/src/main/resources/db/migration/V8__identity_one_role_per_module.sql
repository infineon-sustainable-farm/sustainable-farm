-- V8: a person holds at most one role per module (ADR 0005, revision of 2026-12-02).
-- The roles of a module are ordered (VIEWER then EDITOR, USER then ADMIN): the Administration
-- screen picks one per module. Until now only EDITOR was granted, so at most one row exists per
-- person and module; the newest one is kept if there were more.

DELETE FROM module_role_assignment a
USING module_role_assignment b
WHERE a.person_id = b.person_id
  AND a.module = b.module
  AND a.id < b.id;

ALTER TABLE module_role_assignment DROP CONSTRAINT uk_module_role_assignment;
ALTER TABLE module_role_assignment
    ADD CONSTRAINT uk_module_role_assignment UNIQUE (person_id, module);
