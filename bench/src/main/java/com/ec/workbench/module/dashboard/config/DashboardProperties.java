package com.ec.workbench.module.dashboard.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.math.BigDecimal;

@Data
@ConfigurationProperties(prefix = "dashboard")
public class DashboardProperties {
    private BigDecimal dailySalesTarget = new BigDecimal("100000");
}
