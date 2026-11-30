package com.ec.workbench.module.dashboard.service.impl;

import com.ec.workbench.module.dashboard.mapper.DashboardMapper;
import com.ec.workbench.module.dashboard.service.DashboardService;
import com.ec.workbench.module.dashboard.vo.DashboardMetricsVO;
import com.ec.workbench.module.dashboard.config.DashboardProperties;
import com.ec.workbench.module.inventory.vo.InventoryWarnVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Service
@RequiredArgsConstructor
public class DashboardServiceImpl implements DashboardService {

    private final DashboardMapper dashboardMapper;
    private final DashboardProperties dashboardProperties;

    @Override
    public DashboardMetricsVO metrics() {
        DashboardMetricsVO vo = new DashboardMetricsVO();
        vo.setOrderToday(defaultLong(dashboardMapper.countOrderToday()));
        vo.setSalesToday(defaultDecimal(dashboardMapper.sumSalesToday()));
        vo.setProductOnSale(defaultLong(dashboardMapper.countProductOnSale()));
        vo.setStockWarnCount(defaultLong(dashboardMapper.countStockWarn()));
        vo.setOrderYesterday(defaultLong(dashboardMapper.countOrderYesterday()));
        vo.setSalesYesterday(defaultDecimal(dashboardMapper.sumSalesYesterday()));
        vo.setOrderGrowthRate(growthRate(vo.getOrderToday(), vo.getOrderYesterday()));
        vo.setSalesGrowthRate(growthRate(vo.getSalesToday(), vo.getSalesYesterday()));
        vo.setSalesTarget(dashboardProperties.getDailySalesTarget());
        vo.setProductOffSale(defaultLong(dashboardMapper.countProductOffSale()));
        vo.setStockWarnings(dashboardMapper.selectStockWarnings());
        return vo;
    }

    private Long defaultLong(Long v) {
        return v == null ? 0L : v;
    }

    private BigDecimal defaultDecimal(BigDecimal v) {
        return v == null ? BigDecimal.ZERO : v;
    }

    private BigDecimal growthRate(Number today, Number yesterday) {
        if (yesterday == null || yesterday.doubleValue() == 0) {
            return null;
        }
        return BigDecimal.valueOf((today.doubleValue() - yesterday.doubleValue()) * 100 / yesterday.doubleValue())
                .setScale(2, RoundingMode.HALF_UP);
    }
}
