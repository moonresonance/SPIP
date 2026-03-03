package com.powermonitor.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 事件日志实体
 */
@Data
@TableName("event_log")
public class EventLog implements Serializable {
    @TableId(type = IdType.AUTO)
    private Long id;
    /** 事件类型：1-操作日志 2-系统事件 3-设备事件 */
    private Integer eventType;
    private String eventCode;
    private String eventName;
    private Long deviceId;
    private Long userId;
    private String ipAddress;
    private String eventDetail;
    private LocalDateTime eventTime;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(exist = false)
    private String deviceName;
    @TableField(exist = false)
    private String userName;
}
