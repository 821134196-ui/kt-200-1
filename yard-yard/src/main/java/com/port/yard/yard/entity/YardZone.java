package com.port.yard.yard.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.port.yard.common.entity.BaseEntity;
import com.port.yard.common.enums.YardZoneTypeEnum;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("t_yard_zone")
public class YardZone extends BaseEntity {

    private String zoneCode;

    private String zoneName;

    private String zoneType;

    private Integer bayCount;

    private Integer rowCount;

    private Integer tierCount;

    private String blockPrefix;

    private BigDecimal longitude;

    private BigDecimal latitude;

    private Boolean active;

    private String remark;
}
