package com.ec.workbench;

import com.ec.workbench.common.exception.BusinessException;
import com.ec.workbench.module.inventory.dto.InventoryRecordCreateDTO;
import com.ec.workbench.module.inventory.mapper.InventoryMapper;
import com.ec.workbench.module.inventory.service.impl.InventoryServiceImpl;
import com.ec.workbench.module.order.dto.OrderDeliveryDTO;
import com.ec.workbench.module.order.entity.Orders;
import com.ec.workbench.module.order.mapper.OrderMapper;
import com.ec.workbench.module.order.service.impl.OrderServiceImpl;
import com.ec.workbench.module.product.entity.Product;
import com.ec.workbench.module.auth.service.impl.AuthServiceImpl;
import com.ec.workbench.module.auth.entity.RefreshToken;
import com.ec.workbench.module.auth.mapper.RefreshTokenMapper;
import com.ec.workbench.module.auth.service.RefreshTokenRevocationService;
import com.ec.workbench.module.dashboard.config.DashboardProperties;
import com.ec.workbench.module.dashboard.mapper.DashboardMapper;
import com.ec.workbench.module.dashboard.service.impl.DashboardServiceImpl;
import com.ec.workbench.module.inventory.vo.InventoryWarnVO;
import com.ec.workbench.module.rbac.mapper.SysMenuMapper;
import com.ec.workbench.module.rbac.mapper.SysRoleMapper;
import com.ec.workbench.security.*;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.DisabledException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class ReviewRegressionTests {
    @Test
    void dashboardUsesLiveWarningsAndHandlesZeroYesterdayBaseline() {
        DashboardMapper mapper = mock(DashboardMapper.class);
        when(mapper.countOrderToday()).thenReturn(4L);
        when(mapper.sumSalesToday()).thenReturn(new java.math.BigDecimal("120.00"));
        when(mapper.countProductOnSale()).thenReturn(2L);
        when(mapper.countStockWarn()).thenReturn(1L);
        when(mapper.countOrderYesterday()).thenReturn(0L);
        when(mapper.sumSalesYesterday()).thenReturn(java.math.BigDecimal.ZERO);
        InventoryWarnVO warning = new InventoryWarnVO();
        warning.setProductName("Live product");
        when(mapper.selectStockWarnings()).thenReturn(java.util.List.of(warning));
        DashboardProperties properties = new DashboardProperties();
        properties.setDailySalesTarget(new java.math.BigDecimal("2500.00"));

        var metrics = new DashboardServiceImpl(mapper, properties).metrics();
        assertEquals(4L, metrics.getOrderToday());
        assertNull(metrics.getOrderGrowthRate());
        assertNull(metrics.getSalesGrowthRate());
        assertEquals(new java.math.BigDecimal("2500.00"), metrics.getSalesTarget());
        assertEquals("Live product", metrics.getStockWarnings().get(0).getProductName());
    }

    @Test
    void disabledAccountCannotRefreshToken() {
        JwtUtil jwt = mock(JwtUtil.class);
        CustomUserDetailsService users = mock(CustomUserDetailsService.class);
        RefreshTokenMapper tokens = mock(RefreshTokenMapper.class);
        RefreshToken stored = new RefreshToken();
        stored.setId(9L);
        stored.setUserId(1L);
        stored.setFamilyId("family");
        stored.setExpiresAt(java.time.LocalDateTime.now().plusDays(1));
        when(tokens.selectByHash(anyString())).thenReturn(stored);
        when(users.loadUserById(1L)).thenThrow(new DisabledException("disabled"));
        AuthServiceImpl service = new AuthServiceImpl(mock(AuthenticationManager.class), jwt,
                new JwtProperties(), mock(SysRoleMapper.class), mock(SysMenuMapper.class), users,
                tokens, mock(RefreshTokenRevocationService.class));
        assertThrows(BusinessException.class, () -> service.refresh("token"));
        verify(jwt, never()).generateAccessToken(anyLong(), anyString(), anyLong());
        verify(tokens, never()).insert(any());
    }

    @Test
    void refreshRotatesOpaqueTokenAndRejectsReplay() {
        JwtUtil jwt = mock(JwtUtil.class);
        CustomUserDetailsService users = mock(CustomUserDetailsService.class);
        RefreshTokenMapper tokens = mock(RefreshTokenMapper.class);
        RefreshTokenRevocationService revocations = mock(RefreshTokenRevocationService.class);
        RefreshToken current = new RefreshToken();
        current.setId(10L);
        current.setUserId(1L);
        current.setFamilyId("family");
        current.setExpiresAt(java.time.LocalDateTime.now().plusDays(1));
        when(tokens.selectByHash(anyString())).thenReturn(current);
        LoginUser user = new LoginUser(1L, "operator", "hash", true, java.util.List.of());
        when(users.loadUserById(1L)).thenReturn(user);
        when(tokens.revokeAndReplace(eq(10L), anyString())).thenReturn(1);
        org.mockito.Mockito.doAnswer(invocation -> {
            RefreshToken replacement = invocation.getArgument(0);
            replacement.setId(11L);
            return 1;
        }).when(tokens).insert(any(RefreshToken.class));
        when(jwt.generateAccessToken(eq(1L), eq("operator"), eq(11L))).thenReturn("access");
        JwtProperties properties = new JwtProperties();
        properties.setTokenPrefix("Bearer ");
        properties.setExpireSeconds(900L);
        properties.setRefreshExpireSeconds(3600L);
        AuthServiceImpl service = new AuthServiceImpl(mock(AuthenticationManager.class), jwt,
                properties, mock(SysRoleMapper.class), mock(SysMenuMapper.class), users, tokens, revocations);

        var response = service.refresh("old-refresh");
        assertEquals("access", response.getToken());
        assertNotEquals("old-refresh", response.getRefreshToken());
        assertTrue(response.getRefreshToken().length() >= 40);
        verify(tokens).revokeAndReplace(eq(10L), anyString());
        verify(jwt).generateAccessToken(1L, "operator", 11L);

        current.setRevokedAt(java.time.LocalDateTime.now());
        assertThrows(BusinessException.class, () -> service.refresh("old-refresh"));
        verify(revocations).revokeFamily("family");
    }

    @Test
    void stockOverflowAndLockedStockDoNotWriteInventory() {
        InventoryMapper mapper = mock(InventoryMapper.class);
        Product product = new Product();
        product.setId(1L);
        product.setIsDeleted(0);
        product.setStockQuantity(Integer.MAX_VALUE);
        product.setStockLocked(0);
        when(mapper.selectProductById(1L)).thenReturn(product);
        when(mapper.updateProductStock(1L, 7, 1L)).thenReturn(1);
        InventoryRecordCreateDTO dto = new InventoryRecordCreateDTO();
        dto.setProductId(1L);
        dto.setBizNo("BOUNDARY-1");
        dto.setChangeQty(1);
        InventoryServiceImpl service = new InventoryServiceImpl(mapper);
        assertThrows(BusinessException.class, () -> service.addRecord(dto, 1L));
        product.setStockQuantity(10);
        product.setStockLocked(8);
        dto.setChangeQty(-3);
        assertThrows(BusinessException.class, () -> service.addRecord(dto, 1L));
        verify(mapper, never()).updateProductStock(anyLong(), anyInt(), anyLong());
        verify(mapper, never()).insertRecord(any());
    }

    @Test
    void stockAdjustmentWritesMatchingRecord() {
        InventoryMapper mapper = mock(InventoryMapper.class);
        Product product = new Product();
        product.setId(1L);
        product.setIsDeleted(0);
        product.setStockQuantity(10);
        product.setStockLocked(2);
        when(mapper.selectProductById(1L)).thenReturn(product);
        when(mapper.updateProductStock(1L, 7, 1L)).thenReturn(1);
        InventoryRecordCreateDTO dto = new InventoryRecordCreateDTO();
        dto.setProductId(1L);
        dto.setBizNo("STOCK-ADJUST-1");
        dto.setChangeQty(-3);
        dto.setBizType(1);
        new InventoryServiceImpl(mapper).addRecord(dto, 1L);
        verify(mapper).updateProductStock(1L, 7, 1L);
        verify(mapper).insertRecord(argThat(record -> record.getStockBefore() == 10
                && record.getStockAfter() == 7 && record.getChangeQty() == -3));
    }

    @Test
    void repeatedInventoryBusinessKeyDoesNotApplyTwice() {
        InventoryMapper mapper = mock(InventoryMapper.class);
        Product product = new Product();
        product.setId(1L);
        product.setIsDeleted(0);
        product.setStockQuantity(10);
        product.setStockLocked(0);
        when(mapper.selectProductById(1L)).thenReturn(product);
        when(mapper.selectByBizKey(1L, 1, "ORDER-1")).thenReturn(new com.ec.workbench.module.inventory.entity.InventoryRecord());
        InventoryRecordCreateDTO dto = new InventoryRecordCreateDTO();
        dto.setProductId(1L);
        dto.setBizType(1);
        dto.setBizNo("ORDER-1");
        dto.setChangeQty(-1);

        assertThrows(BusinessException.class, () -> new InventoryServiceImpl(mapper).addRecord(dto, 1L));
        verify(mapper, never()).updateProductStock(anyLong(), anyInt(), anyLong());
        verify(mapper, never()).insertRecord(any());
    }

    @Test
    void rejectedAtomicOrderUpdatesDoNotReportSuccess() {
        OrderMapper mapper = mock(OrderMapper.class);
        Orders order = new Orders();
        order.setIsDeleted(0);
        when(mapper.selectById(1L)).thenReturn(order);
        OrderServiceImpl service = new OrderServiceImpl(mapper);
        assertThrows(BusinessException.class, () -> service.updateStatus(1L, 3, 1L));
        OrderDeliveryDTO delivery = new OrderDeliveryDTO();
        delivery.setLogisticsCompany("Carrier");
        delivery.setLogisticsNo("TRACK123");
        assertThrows(BusinessException.class, () -> service.deliver(1L, delivery, 1L));
        assertThrows(BusinessException.class, () -> service.updateStatus(1L, 0, 1L));
    }
}
