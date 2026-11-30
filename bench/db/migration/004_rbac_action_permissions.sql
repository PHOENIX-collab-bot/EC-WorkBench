-- Apply after backing up the database. Existing roles keep their current list permissions.
INSERT INTO sys_menu
    (merchant_id, parent_id, menu_name, menu_type, route_path, perms, sort_no, status, is_deleted, created_by, updated_by)
SELECT 1, 0, permission_name, 3, NULL, permission_code, sort_no, 1, 0, 0, 0
FROM (
    SELECT '查询商品' permission_name, 'product:read' permission_code, 1 sort_no UNION ALL
    SELECT '新建商品', 'product:create', 2 UNION ALL
    SELECT '编辑商品', 'product:update', 3 UNION ALL
    SELECT '上下架商品', 'product:status', 4 UNION ALL
    SELECT '删除商品', 'product:delete', 5 UNION ALL
    SELECT '查询商品分类', 'product:category:read', 6 UNION ALL
    SELECT '新建商品分类', 'product:category:create', 7 UNION ALL
    SELECT '编辑商品分类', 'product:category:update', 8 UNION ALL
    SELECT '查询订单', 'order:read', 9 UNION ALL
    SELECT '订单完成', 'order:complete', 10 UNION ALL
    SELECT '订单发货', 'order:deliver', 11 UNION ALL
    SELECT '查询库存预警', 'inventory:warn:read', 12 UNION ALL
    SELECT '查询库存流水', 'inventory:record:read', 13 UNION ALL
    SELECT '调整库存', 'inventory:record:create', 14 UNION ALL
    SELECT '查询用户', 'sys:user:read', 15 UNION ALL
    SELECT '新建用户', 'sys:user:create', 16 UNION ALL
    SELECT '编辑用户及角色分配', 'sys:user:update', 17 UNION ALL
    SELECT '删除用户', 'sys:user:delete', 18 UNION ALL
    SELECT '查询角色', 'sys:role:read', 19 UNION ALL
    SELECT '查询菜单', 'sys:menu:read', 20
) permissions
WHERE NOT EXISTS (
    SELECT 1 FROM sys_menu existing
    WHERE existing.merchant_id = 1 AND existing.perms = permissions.permission_code
      AND existing.is_deleted = 0
);

INSERT INTO sys_role_menu (merchant_id, role_id, menu_id, created_by)
SELECT 1, existing_assignment.role_id, action_permission.id, 0
FROM sys_role_menu existing_assignment
JOIN sys_menu existing_permission ON existing_permission.id = existing_assignment.menu_id
JOIN sys_menu action_permission ON action_permission.merchant_id = 1 AND action_permission.is_deleted = 0
WHERE existing_assignment.merchant_id = 1
  AND existing_permission.merchant_id = 1 AND existing_permission.is_deleted = 0
  AND (
    (existing_permission.perms = 'product:list'
      AND action_permission.perms IN ('product:create', 'product:update', 'product:status'))
    OR (existing_permission.perms = 'product:category:list'
      AND action_permission.perms IN ('product:category:create', 'product:category:update'))
    OR (existing_permission.perms = 'order:list'
      AND action_permission.perms IN ('order:complete', 'order:deliver'))
    OR (existing_permission.perms = 'inventory:record:list'
      AND action_permission.perms = 'inventory:record:create')
    OR (existing_permission.perms = 'sys:user:list'
      AND action_permission.perms IN ('sys:user:create', 'sys:user:update', 'sys:user:delete'))
    OR (existing_permission.perms = 'sys:role:list'
      AND action_permission.perms = 'sys:role:read')
  )
  AND NOT EXISTS (
    SELECT 1 FROM sys_role_menu existing
    WHERE existing.merchant_id = 1 AND existing.role_id = existing_assignment.role_id
      AND existing.menu_id = action_permission.id
  );

INSERT INTO sys_role_menu (merchant_id, role_id, menu_id, created_by)
SELECT 1, r.id, permission.id, 0
FROM sys_role r
JOIN sys_menu permission ON permission.merchant_id = 1 AND permission.is_deleted = 0
WHERE r.merchant_id = 1 AND r.role_code = 'SUPER_ADMIN' AND r.is_deleted = 0
  AND permission.perms IN (
    'product:read', 'product:create', 'product:update', 'product:status', 'product:delete',
    'product:category:read', 'product:category:create', 'product:category:update',
    'order:read', 'order:complete', 'order:deliver',
    'inventory:warn:read', 'inventory:record:read', 'inventory:record:create',
    'sys:user:read', 'sys:user:create', 'sys:user:update', 'sys:user:delete',
    'sys:role:read', 'sys:menu:read'
  )
  AND NOT EXISTS (
    SELECT 1 FROM sys_role_menu existing
    WHERE existing.merchant_id = 1 AND existing.role_id = r.id AND existing.menu_id = permission.id
  );
