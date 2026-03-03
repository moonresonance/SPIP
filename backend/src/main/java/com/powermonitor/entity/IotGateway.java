package com.powermonitor.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * IoT 网关实体
 */
@Data
@TableName("iot_gateway")
public class IotGateway implements Serializable {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String gatewayCode;
    private String gatewayName;
    private String ipAddress;
    private Integer port;
    /** 通信协议：MQTT/Modbus/IEC104 */
    private String protocol;
    /** 网络类型：4G/5G/光纤/以太网 */
    private String networkType;
    /** 在线状态：0-离线 1-在线 */
    private Integer status;
    private LocalDateTime lastHeartbeat;
    private String firmwareVersion;
    private String location;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
    @TableLogic
    private Integer deleted;
}
