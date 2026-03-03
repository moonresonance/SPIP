package com.powermonitor.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 历史统计数据实体
 */
@Data
@TableName("history_statistics")
public class HistoryStatistics implements Serializable {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long deviceId;
    /** 统计粒度：1-小时 2-天 3-月 */
    private Integer statType;
    private LocalDateTime statTime;
    private BigDecimal avgActivePower;
    private BigDecimal maxActivePower;
    private BigDecimal minActivePower;
    private BigDecimal avgVoltageA;
    private BigDecimal avgCurrentA;
    private BigDecimal avgPowerFactor;
    private BigDecimal totalEnergy;
    private BigDecimal maxDemand;
    private BigDecimal avgThdVoltage;
    private BigDecimal avgThdCurrent;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(exist = false)
    private String deviceName;
}
