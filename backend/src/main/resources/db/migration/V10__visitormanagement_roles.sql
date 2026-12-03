-- V10: Visitor Management now offers GUIDE, RECEPTION and MANAGER (issue #117, access specification
-- of the module owner). A stored role the catalog no longer offers is ignored, so the former roles
-- are moved: EDITOR (every write) becomes MANAGER, VIEWER becomes GUIDE, the role with the least
-- access (its own slots only).
UPDATE module_role_assignment
SET role = 'MANAGER', updated_at = now()
WHERE module = 'visitormanagement'
  AND role = 'EDITOR';

UPDATE module_role_assignment
SET role = 'GUIDE', updated_at = now()
WHERE module = 'visitormanagement'
  AND role = 'VIEWER';
