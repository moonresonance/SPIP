package com.powermonitor.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 告警记录实体
 */
@Data
@TableName("alarm_record")
public class AlarmRecord implements Serializable {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String alarmNo;
    private Long deviceId;
    private Long ruleId;
    /** 告警类型：1-越限 2-设备故障 3-通信异常 4-电能质量 */
    private Integer alarmType;
    /** 告警级别：1-提示 2-一般 3-严重 4-紧急 */
    private Integer alarmLevel;
    private String paramCode;
    private String paramName;
    private BigDecimal actualValue;
    private BigDecimal thresholdValue;
    private String alarmTitle;
    private String alarmContent;
    private LocalDateTime alarmTime;
    private LocalDateTime restoreTime;
    /** 状态：0-未确认 1-已确认 2-已处理 3-已关闭 */
    private Integer status;
    private Long handlerId;
    private LocalDateTime handleTime;
    private String handleNote;
    private Integer isPush;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    @TableField(exist = false)
    private String deviceName;
    @TableField(exist = false)
    private String handlerName;
}
