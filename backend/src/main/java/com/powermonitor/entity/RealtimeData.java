package com.powermonitor.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 实时采集数据实体
 */
@Data
@TableName("realtime_data")
public class RealtimeData implements Serializable {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long deviceId;
    private LocalDateTime collectTime;
    // 三相电压
    private BigDecimal voltageA;
    private BigDecimal voltageB;
    private BigDecimal voltageC;
    private BigDecimal voltageAb;
    private BigDecimal voltageBc;
    private BigDecimal voltageCa;
    // 三相电流
    private BigDecimal currentA;
    private BigDecimal currentB;
    private BigDecimal currentC;
    private BigDecimal currentN;
    // 功率
    private BigDecimal activePower;
    private BigDecimal reactivePower;
    private BigDecimal apparentPower;
    private BigDecimal powerFactor;
    private BigDecimal frequency;
    // 电能质量
    private BigDecimal voltageThdA;
    private BigDecimal voltageThdB;
    private BigDecimal voltageThdC;
    private BigDecimal currentThdA;
    private BigDecimal currentThdB;
    private BigDecimal currentThdC;
    private BigDecimal voltageUnbalance;
    private BigDecimal currentUnbalance;
    // 电能计量
    private BigDecimal positiveEnergy;
    private BigDecimal negativeEnergy;
    private BigDecimal temperature;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(exist = false)
    private String deviceName;
}
