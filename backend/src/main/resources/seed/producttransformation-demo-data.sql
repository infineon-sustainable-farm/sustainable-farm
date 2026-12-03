-- Product Transformation demo roles (dev profile, issue #118).
--
-- The shared demo data set is loaded after the migrations and still grants the former EDITOR role
-- of this module. The catalog now offers VIEWER, OPERATOR, QC_INSPECTOR, AUDITOR and SUPERVISOR,
-- and a stored role the catalog does not offer is ignored: this script keeps the demo people who
-- had EDITOR (full write access) by moving them to the equivalent SUPERVISOR role.
UPDATE module_role_assignment
SET role = 'SUPERVISOR', updated_at = now()
WHERE module = 'producttransformation'
  AND role = 'EDITOR';
