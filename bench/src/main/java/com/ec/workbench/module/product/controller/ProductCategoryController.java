package com.ec.workbench.module.product.controller;

import com.ec.workbench.common.result.Result;
import com.ec.workbench.module.product.dto.ProductCategoryCreateDTO;
import com.ec.workbench.module.product.dto.ProductCategoryUpdateDTO;
import com.ec.workbench.module.product.service.ProductCategoryService;
import com.ec.workbench.module.product.vo.ProductCategoryVO;
import com.ec.workbench.security.CurrentUserContext;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/product-categories")
@RequiredArgsConstructor
public class ProductCategoryController {

    private final ProductCategoryService categoryService;

    @PreAuthorize("hasAnyAuthority('product:list', 'product:read', 'product:category:list', 'product:category:read')")
    @GetMapping
    public Result<List<ProductCategoryVO>> list(@RequestParam(required = false) Integer status) {
        return Result.success(categoryService.list(status));
    }

    @PreAuthorize("hasAuthority('product:category:create')")
    @PostMapping
    public Result<Void> create(@RequestBody @Valid ProductCategoryCreateDTO dto) {
        categoryService.create(dto, CurrentUserContext.getUserId());
        return Result.success();
    }

    @PreAuthorize("hasAuthority('product:category:update')")
    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id, @RequestBody @Valid ProductCategoryUpdateDTO dto) {
        categoryService.update(id, dto, CurrentUserContext.getUserId());
        return Result.success();
    }
}
