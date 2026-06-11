package com.port.yard.vessel.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.port.yard.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("t_vessel_voyage")
public class VesselVoyage extends BaseEntity {

    private String vesselName;

    private String vesselCode;

    private String vesselImo;

    private String vesselFlag;

    private String inboundVoyage;

    private String outboundVoyage;

    private String lineCode;

    private String lineName;

    private String serviceCode;

    private String terminalCode;

    private LocalDateTime eta;

    private LocalDateTime etb;

    private LocalDateTime etd;

    private LocalDateTime ata;

    private LocalDateTime atb;

    private LocalDateTime atd;

    private LocalDateTime cutoffTime;

    private LocalDateTime docCutoff;

    private LocalDateTime dgCutoff;

    private LocalDateTime reeferCutoff;

    private Integer totalTeu;

    private Integer totalFeu;

    private Integer loadTeu;

    private Integer dischargeTeu;

    private String status;

    private String remark;
}
