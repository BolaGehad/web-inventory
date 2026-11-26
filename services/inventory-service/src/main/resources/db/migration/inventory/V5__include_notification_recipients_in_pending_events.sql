UPDATE outbox_events oe
SET payload = jsonb_set(
  oe.payload,
  '{recipientUserIds}',
  COALESCE((
    SELECT jsonb_agg(DISTINCT u.id::text)
    FROM users u
    WHERE u.enabled
      AND (
        EXISTS (
          SELECT 1 FROM user_branches ub
          WHERE ub.user_id = u.id
            AND ub.branch_id = (oe.payload->>'branchId')::UUID
        )
        OR EXISTS (
          SELECT 1 FROM user_roles ur
          JOIN roles r ON r.id = ur.role_id
          WHERE ur.user_id = u.id AND r.name = 'SYSTEM_ADMINISTRATOR'
        )
      )
  ), '[]'::jsonb),
  true
)
WHERE oe.payload ? 'branchId'
  AND NOT oe.payload ? 'recipientUserIds';
