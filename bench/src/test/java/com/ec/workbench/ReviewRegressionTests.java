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
    void disabledAccountCannotRefreshToken() {
        JwtUtil jwt = mock(JwtUtil.class);
        CustomUserDetailsService users = mock(CustomUserDetailsService.class);
        when(jwt.getUsername("token")).thenReturn("disabled");
        when(jwt.getUserId("token")).thenReturn(1L);
        when(users.loadUserByUsername("disabled")).thenThrow(new DisabledException("disabled"));
        AuthServiceImpl service = new AuthServiceImpl(mock(AuthenticationManager.class), jwt,
                new JwtProperties(), mock(SysRoleMapper.class), mock(SysMenuMapper.class), users);
        assertThrows(BusinessException.class, () -> service.refresh("token"));
        verify(jwt, never()).generateToken(anyLong(), anyString());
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
        InventoryRecordCreateDTO dto = new InventoryRecordCreateDTO();
        dto.setProductId(1L);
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
        InventoryRecordCreateDTO dto = new InventoryRecordCreateDTO();
        dto.setProductId(1L);
        dto.setChangeQty(-3);
        dto.setBizType(1);
        new InventoryServiceImpl(mapper).addRecord(dto, 1L);
        verify(mapper).updateProductStock(1L, 7, 1L);
        verify(mapper).insertRecord(argThat(record -> record.getStockBefore() == 10
                && record.getStockAfter() == 7 && record.getChangeQty() == -3));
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
