package com.port.yard.container.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
@Schema(description = "集装箱查询条件")
public class ContainerQueryDTO {

    @Schema(description = "箱号(模糊)")
    private String containerNo;

    @Schema(description = "箱型")
    private String containerType;

    @Schema(description = "空重状态 EMPTY/LOADED")
    private String loadStatus;

    @Schema(description = "箱状态")
    private String containerStatus;

    @Schema(description = "船公司代码")
    private String shippingLineCode;

    @Schema(description = "箱主代码")
    private String ownerCode;

    @Schema(description = "危险品标记")
    private Boolean dangerousFlag;

    @Schema(description = "当前堆位(模糊)")
    private String currentSlot;

    @Schema(description = "航次号")
    private String voyageNo;

    @Schema(description = "是否在堆")
    private Boolean inYard;

    @Schema(description = "页码", defaultValue = "1")
    private Long current = 1L;

    @Schema(description = "每页条数", defaultValue = "20")
    private Long size = 20L;
}
