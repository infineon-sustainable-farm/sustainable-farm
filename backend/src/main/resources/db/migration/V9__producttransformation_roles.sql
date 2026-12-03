-- V9: Product Transformation now offers VIEWER, OPERATOR, QC_INSPECTOR, AUDITOR and SUPERVISOR
-- (issue #118). The former EDITOR role covered every write, exactly like SUPERVISOR, and a stored
-- role the catalog no longer offers is ignored: without this migration the people who held EDITOR
-- would silently lose their access to the module.
UPDATE module_role_assignment
SET role = 'SUPERVISOR', updated_at = now()
WHERE module = 'producttransformation'
  AND role = 'EDITOR';
