-- Apply after 002 if that migration was already deployed without refresh-token families.
ALTER TABLE sys_refresh_token
  ADD COLUMN family_id CHAR(36) NULL AFTER user_id;

UPDATE sys_refresh_token SET family_id = UUID() WHERE family_id IS NULL;

ALTER TABLE sys_refresh_token
  MODIFY family_id CHAR(36) NOT NULL,
  ADD KEY idx_refresh_family (merchant_id, family_id, revoked_at);
