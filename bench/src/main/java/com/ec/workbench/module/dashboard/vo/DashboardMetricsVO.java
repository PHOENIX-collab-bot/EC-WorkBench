package com.ec.workbench.module.dashboard.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.util.List;
import com.ec.workbench.module.inventory.vo.InventoryWarnVO;

@Data
public class DashboardMetricsVO {
    private Long orderToday;
    private BigDecimal salesToday;
    private Long productOnSale;
    private Long stockWarnCount;
    private Long orderYesterday;
    private BigDecimal salesYesterday;
    private BigDecimal orderGrowthRate;
    private BigDecimal salesGrowthRate;
    private BigDecimal salesTarget;
    private Long productOffSale;
    private List<InventoryWarnVO> stockWarnings;
}
