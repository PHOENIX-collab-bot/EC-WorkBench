-- Run once against an existing installation after checking duplicate business keys.
ALTER TABLE inventory_record
  ADD UNIQUE KEY uk_inventory_biz (merchant_id, product_id, biz_type, biz_no);
