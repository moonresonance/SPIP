package com.powermonitor.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 告警规则实体
 */
@Data
@TableName("alarm_rule")
public class AlarmRule implements Serializable {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String ruleName;
    private Long deviceId;
    private Long deviceTypeId;
    private String paramCode;
    private String paramName;
    /** 告警级别：1-提示 2-一般 3-严重 4-紧急 */
    private Integer alarmLevel;
    /** 条件类型：1->上限 2-<下限 3-范围外 */
    private Integer conditionType;
    private BigDecimal upperLimit;
    private BigDecimal lowerLimit;
    private Integer durationSec;
    private Integer enabled;
    private String description;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
    @TableLogic
    private Integer deleted;
}
