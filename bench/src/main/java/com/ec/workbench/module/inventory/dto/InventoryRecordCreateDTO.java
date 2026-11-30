package com.ec.workbench.module.inventory.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class InventoryRecordCreateDTO {
    @NotNull(message = "商品ID不能为空")
    private Long productId;

    @NotNull(message = "业务类型不能为空")
    @Min(value = 1, message = "业务类型非法")
    @Max(value = 9, message = "业务类型非法")
    private Integer bizType;

    @NotBlank(message = "业务单号不能为空，用于防止重复调整库存")
    @Size(max = 64, message = "业务单号不能超过64个字符")
    private String bizNo;

    @NotNull(message = "变更数量不能为空")
    private Integer changeQty;

    @Size(max = 255, message = "备注不能超过255个字符")
    private String remark;
}
