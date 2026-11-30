package com.ec.workbench.module.product.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Max;
import lombok.Data;

@Data
public class ProductPageQueryDTO {
    @Min(value = 1, message = "pageNo最小为1")
    @Max(value = 2147483647, message = "Page number exceeds limit")
    private long pageNo = 1;

    @Min(value = 1, message = "pageSize最小为1")
    @Max(value = 500, message = "Page size must not exceed 500")
    private long pageSize = 10;

    private String productNo;
    private String productName;
    private Long categoryId;
    private Integer status;
}
