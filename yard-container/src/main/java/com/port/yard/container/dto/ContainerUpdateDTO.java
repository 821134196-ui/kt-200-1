package com.port.yard.container.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
@Schema(description = "集装箱更新请求")
public class ContainerUpdateDTO {

    @Schema(description = "箱型")
    private String containerType;

    @Schema(description = "空重状态")
    private String loadStatus;

    @Schema(description = "封条号")
    private String sealNo;

    @Schema(description = "箱主代码")
    private String ownerCode;

    @Schema(description = "船公司代码")
    private String shippingLineCode;

    @Schema(description = "货主")
    private String cargoOwner;

    @Schema(description = "提单号")
    private String blNo;

    @Schema(description = "危险品标记")
    private Boolean dangerousFlag;

    @Schema(description = "IMO等级")
    private String imoClass;

    @Schema(description = "UN编号")
    private String unNo;

    @Schema(description = "货重(吨)")
    private BigDecimal cargoWeight;

    @Schema(description = "货物描述")
    private String cargoDesc;

    @Schema(description = "冷藏温度")
    private Integer temperature;

    @Schema(description = "卸货港")
    private String pod;

    @Schema(description = "最终目的地")
    private String finalDest;

    @Schema(description = "航次号")
    private String voyageNo;

    @Schema(description = "预计到港日期")
    private LocalDate etaDate;

    @Schema(description = "预计离港日期")
    private LocalDate etdDate;

    @Schema(description = "备注")
    private String remark;
}
