package com.powermonitor.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 设备档案实体
 */
@Data
@TableName("device_info")
public class DeviceInfo implements Serializable {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String deviceCode;
    private String deviceName;
    private Long deviceTypeId;
    private String location;
    private String manufacturer;
    private String model;
    private BigDecimal ratedVoltage;
    private BigDecimal ratedCurrent;
    private BigDecimal ratedPower;
    private LocalDate installDate;
    private LocalDate lastMaintDate;
    private LocalDate nextMaintDate;
    /** 运行状态：0-停运 1-运行 2-检修 3-故障 */
    private Integer status;
    private BigDecimal longitude;
    private BigDecimal latitude;
    private Long parentId;
    private String remark;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
    @TableLogic
    private Integer deleted;

    /** 非数据库字段 */
    @TableField(exist = false)
    private String deviceTypeName;
}
