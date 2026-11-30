package com.ec.workbench.module.dashboard.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.math.BigDecimal;
import java.util.List;
import com.ec.workbench.module.inventory.vo.InventoryWarnVO;

@Mapper
public interface DashboardMapper {
    @Select("SELECT COUNT(1) FROM orders WHERE merchant_id = 1 AND is_deleted = 0 "
            + "AND order_status <> 4 AND created_at >= CURRENT_DATE() "
            + "AND created_at < CURRENT_DATE() + INTERVAL 1 DAY")
    Long countOrderToday();

    @Select("SELECT COALESCE(SUM(paid_amount), 0) FROM orders WHERE merchant_id = 1 AND is_deleted = 0 "
            + "AND order_status <> 4 AND pay_status = 2 AND created_at >= CURRENT_DATE() "
            + "AND created_at < CURRENT_DATE() + INTERVAL 1 DAY")
    BigDecimal sumSalesToday();

    @Select("SELECT COUNT(1) FROM orders WHERE merchant_id = 1 AND is_deleted = 0 "
            + "AND order_status <> 4 AND created_at >= CURRENT_DATE() - INTERVAL 1 DAY "
            + "AND created_at < CURRENT_DATE()")
    Long countOrderYesterday();

    @Select("SELECT COALESCE(SUM(paid_amount), 0) FROM orders WHERE merchant_id = 1 AND is_deleted = 0 "
            + "AND order_status <> 4 AND pay_status = 2 AND created_at >= CURRENT_DATE() - INTERVAL 1 DAY "
            + "AND created_at < CURRENT_DATE()")
    BigDecimal sumSalesYesterday();

    @Select("SELECT COUNT(1) FROM product WHERE merchant_id = 1 AND is_deleted = 0 AND status = 1")
    Long countProductOnSale();

    @Select("SELECT COUNT(1) FROM product WHERE merchant_id = 1 AND is_deleted = 0 AND status <> 1")
    Long countProductOffSale();

    @Select("SELECT COUNT(1) FROM product WHERE merchant_id = 1 AND is_deleted = 0 AND status = 1 AND stock_quantity <= stock_warn_threshold")
    Long countStockWarn();

    @Select("SELECT p.id AS product_id, p.product_no, p.product_name, p.stock_quantity, "
            + "p.stock_warn_threshold, p.status FROM product p "
            + "WHERE p.merchant_id = 1 AND p.is_deleted = 0 AND p.status = 1 "
            + "AND p.stock_quantity <= p.stock_warn_threshold "
            + "ORDER BY p.stock_quantity ASC, p.id DESC LIMIT 10")
    List<InventoryWarnVO> selectStockWarnings();
}
