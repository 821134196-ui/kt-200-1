package com.port.yard.container.dto;

import com.port.yard.common.constant.YardConstants;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
@Schema(description = "集装箱建档请求")
public class ContainerCreateDTO {

    @NotBlank(message = "箱号不能为空")
    @Pattern(regexp = YardConstants.CONTAINER_NO_REGEX, message = "箱号格式不正确，应为4位字母+7位数字")
    @Schema(description = "集装箱号", example = "MSKU1234567")
    private String containerNo;

    @NotBlank(message = "箱型不能为空")
    @Schema(description = "箱型", example = "40HQ")
    private String containerType;

    @NotBlank(message = "空重状态不能为空")
    @Schema(description = "空重状态 EMPTY/LOADED", example = "LOADED")
    private String loadStatus;

    @Size(max = YardConstants.SEAL_NO_MAX_LENGTH, message = "封条号长度不能超过20位")
    @Schema(description = "封条号")
    private String sealNo;

    @Schema(description = "箱主代码", example = "MSK")
    private String ownerCode;

    @Schema(description = "箱主名称")
    private String ownerName;

    @Schema(description = "船公司代码", example = "MAEU")
    private String shippingLineCode;

    @Schema(description = "船公司名称")
    private String shippingLineName;

    @Schema(description = "货主")
    private String cargoOwner;

    @Schema(description = "提单号")
    private String blNo;

    @Schema(description = "危险品标记")
    private Boolean dangerousFlag = false;

    @Schema(description = "IMO危规等级")
    private String imoClass;

    @Schema(description = "UN编号")
    private String unNo;

    @Schema(description = "皮重(吨)")
    private BigDecimal tareWeight;

    @Schema(description = "货重(吨)")
    private BigDecimal cargoWeight;

    @Schema(description = "货物描述")
    private String cargoDesc;

    @Schema(description = "冷藏箱温度设置(℃)")
    private Integer temperature;

    @Schema(description = "装货港")
    private String pol;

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
