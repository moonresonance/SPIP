-- ====================================================
-- 智能配电监控系统 数据库脚本
-- 数据库版本：MySQL 8.0+
-- 创建时间：2026-03-03
-- ====================================================

CREATE DATABASE IF NOT EXISTS power_monitor DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE power_monitor;

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- ====================================================
-- 1. 系统用户表 sys_user
-- ====================================================
DROP TABLE IF EXISTS `sys_user`;
CREATE TABLE `sys_user` (
  `id`          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '用户ID',
  `username`    VARCHAR(50)  NOT NULL COMMENT '用户名',
  `password`    VARCHAR(255) NOT NULL COMMENT '加密密码',
  `real_name`   VARCHAR(50)  DEFAULT NULL COMMENT '真实姓名',
  `email`       VARCHAR(100) DEFAULT NULL COMMENT '邮箱',
  `phone`       VARCHAR(20)  DEFAULT NULL COMMENT '手机号',
  `avatar`      VARCHAR(255) DEFAULT NULL COMMENT '头像URL',
  `status`      TINYINT      NOT NULL DEFAULT 1 COMMENT '状态：0-禁用 1-启用',
  `last_login`  DATETIME     DEFAULT NULL COMMENT '最后登录时间',
  `create_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted`     TINYINT      NOT NULL DEFAULT 0 COMMENT '逻辑删除：0-正常 1-删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_username` (`username`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='系统用户表';

-- ====================================================
-- 2. 角色表 sys_role
-- ====================================================
DROP TABLE IF EXISTS `sys_role`;
CREATE TABLE `sys_role` (
  `id`          BIGINT      NOT NULL AUTO_INCREMENT COMMENT '角色ID',
  `role_code`   VARCHAR(50) NOT NULL COMMENT '角色编码',
  `role_name`   VARCHAR(50) NOT NULL COMMENT '角色名称',
  `description` VARCHAR(200) DEFAULT NULL COMMENT '描述',
  `create_time` DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `deleted`     TINYINT     NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_role_code` (`role_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='系统角色表';

-- ====================================================
-- 3. 用户角色关联表 sys_user_role
-- ====================================================
DROP TABLE IF EXISTS `sys_user_role`;
CREATE TABLE `sys_user_role` (
  `id`          BIGINT NOT NULL AUTO_INCREMENT,
  `user_id`     BIGINT NOT NULL COMMENT '用户ID',
  `role_id`     BIGINT NOT NULL COMMENT '角色ID',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_role` (`user_id`, `role_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户角色关联表';

-- ====================================================
-- 4. 设备类型表 device_type
-- ====================================================
DROP TABLE IF EXISTS `device_type`;
CREATE TABLE `device_type` (
  `id`          BIGINT      NOT NULL AUTO_INCREMENT COMMENT '类型ID',
  `type_code`   VARCHAR(50) NOT NULL COMMENT '类型编码',
  `type_name`   VARCHAR(50) NOT NULL COMMENT '类型名称（变压器/开关柜/线路/配电箱）',
  `description` VARCHAR(200) DEFAULT NULL COMMENT '描述',
  `create_time` DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_type_code` (`type_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='设备类型表';

-- ====================================================
-- 5. 设备档案表 device_info
-- ====================================================
DROP TABLE IF EXISTS `device_info`;
CREATE TABLE `device_info` (
  `id`              BIGINT       NOT NULL AUTO_INCREMENT COMMENT '设备ID',
  `device_code`     VARCHAR(50)  NOT NULL COMMENT '设备编号',
  `device_name`     VARCHAR(100) NOT NULL COMMENT '设备名称',
  `device_type_id`  BIGINT       NOT NULL COMMENT '设备类型ID',
  `location`        VARCHAR(200) DEFAULT NULL COMMENT '安装位置',
  `manufacturer`    VARCHAR(100) DEFAULT NULL COMMENT '制造厂商',
  `model`           VARCHAR(100) DEFAULT NULL COMMENT '型号规格',
  `rated_voltage`   DECIMAL(10,2) DEFAULT NULL COMMENT '额定电压(kV)',
  `rated_current`   DECIMAL(10,2) DEFAULT NULL COMMENT '额定电流(A)',
  `rated_power`     DECIMAL(10,2) DEFAULT NULL COMMENT '额定功率(kW)',
  `install_date`    DATE         DEFAULT NULL COMMENT '安装日期',
  `last_maint_date` DATE         DEFAULT NULL COMMENT '上次维护日期',
  `next_maint_date` DATE         DEFAULT NULL COMMENT '下次维护日期',
  `status`          TINYINT      NOT NULL DEFAULT 1 COMMENT '运行状态：0-停运 1-运行 2-检修 3-故障',
  `longitude`       DECIMAL(10,6) DEFAULT NULL COMMENT '经度（地图定位）',
  `latitude`        DECIMAL(10,6) DEFAULT NULL COMMENT '纬度（地图定位）',
  `parent_id`       BIGINT       DEFAULT NULL COMMENT '父设备ID（用于拓扑）',
  `remark`          VARCHAR(500) DEFAULT NULL COMMENT '备注',
  `create_time`     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time`     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `deleted`         TINYINT      NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_device_code` (`device_code`),
  KEY `idx_device_type` (`device_type_id`),
  KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='设备档案表';

-- ====================================================
-- 6. 实时采集数据表 realtime_data
-- ====================================================
DROP TABLE IF EXISTS `realtime_data`;
CREATE TABLE `realtime_data` (
  `id`                 BIGINT        NOT NULL AUTO_INCREMENT COMMENT '记录ID',
  `device_id`          BIGINT        NOT NULL COMMENT '设备ID',
  `collect_time`       DATETIME(3)   NOT NULL COMMENT '采集时间（精确到毫秒）',
  -- 三相电压 (V)
  `voltage_a`          DECIMAL(10,3) DEFAULT NULL COMMENT 'A相电压(V)',
  `voltage_b`          DECIMAL(10,3) DEFAULT NULL COMMENT 'B相电压(V)',
  `voltage_c`          DECIMAL(10,3) DEFAULT NULL COMMENT 'C相电压(V)',
  `voltage_ab`         DECIMAL(10,3) DEFAULT NULL COMMENT 'AB线电压(V)',
  `voltage_bc`         DECIMAL(10,3) DEFAULT NULL COMMENT 'BC线电压(V)',
  `voltage_ca`         DECIMAL(10,3) DEFAULT NULL COMMENT 'CA线电压(V)',
  -- 三相电流 (A)
  `current_a`          DECIMAL(10,3) DEFAULT NULL COMMENT 'A相电流(A)',
  `current_b`          DECIMAL(10,3) DEFAULT NULL COMMENT 'B相电流(A)',
  `current_c`          DECIMAL(10,3) DEFAULT NULL COMMENT 'C相电流(A)',
  `current_n`          DECIMAL(10,3) DEFAULT NULL COMMENT '零线电流(A)',
  -- 功率 (kW / kVar / kVA)
  `active_power`       DECIMAL(12,3) DEFAULT NULL COMMENT '有功功率(kW)',
  `reactive_power`     DECIMAL(12,3) DEFAULT NULL COMMENT '无功功率(kVar)',
  `apparent_power`     DECIMAL(12,3) DEFAULT NULL COMMENT '视在功率(kVA)',
  `power_factor`       DECIMAL(5,4)  DEFAULT NULL COMMENT '功率因数',
  -- 频率
  `frequency`          DECIMAL(6,3)  DEFAULT NULL COMMENT '频率(Hz)',
  -- 电能质量
  `voltage_thd_a`      DECIMAL(6,3)  DEFAULT NULL COMMENT 'A相电压谐波畸变率(%)',
  `voltage_thd_b`      DECIMAL(6,3)  DEFAULT NULL COMMENT 'B相电压谐波畸变率(%)',
  `voltage_thd_c`      DECIMAL(6,3)  DEFAULT NULL COMMENT 'C相电压谐波畸变率(%)',
  `current_thd_a`      DECIMAL(6,3)  DEFAULT NULL COMMENT 'A相电流谐波畸变率(%)',
  `current_thd_b`      DECIMAL(6,3)  DEFAULT NULL COMMENT 'B相电流谐波畸变率(%)',
  `current_thd_c`      DECIMAL(6,3)  DEFAULT NULL COMMENT 'C相电流谐波畸变率(%)',
  `voltage_unbalance`  DECIMAL(6,3)  DEFAULT NULL COMMENT '电压不平衡度(%)',
  `current_unbalance`  DECIMAL(6,3)  DEFAULT NULL COMMENT '电流不平衡度(%)',
  -- 电能计量 (kWh)
  `positive_energy`    DECIMAL(14,3) DEFAULT NULL COMMENT '正向有功电能(kWh)',
  `negative_energy`    DECIMAL(14,3) DEFAULT NULL COMMENT '反向有功电能(kWh)',
  -- 温度
  `temperature`        DECIMAL(6,2)  DEFAULT NULL COMMENT '设备温度(°C)',
  `create_time`        DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_device_time` (`device_id`, `collect_time`),
  KEY `idx_collect_time` (`collect_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='实时采集数据表'
PARTITION BY RANGE (TO_DAYS(`collect_time`)) (
  PARTITION p_2026_01 VALUES LESS THAN (TO_DAYS('2026-02-01')),
  PARTITION p_2026_02 VALUES LESS THAN (TO_DAYS('2026-03-01')),
  PARTITION p_2026_03 VALUES LESS THAN (TO_DAYS('2026-04-01')),
  PARTITION p_2026_04 VALUES LESS THAN (TO_DAYS('2026-05-01')),
  PARTITION p_2026_05 VALUES LESS THAN (TO_DAYS('2026-06-01')),
  PARTITION p_2026_06 VALUES LESS THAN (TO_DAYS('2026-07-01')),
  PARTITION p_future   VALUES LESS THAN MAXVALUE
);

-- ====================================================
-- 7. 历史统计数据表 history_statistics
-- ====================================================
DROP TABLE IF EXISTS `history_statistics`;
CREATE TABLE `history_statistics` (
  `id`                 BIGINT        NOT NULL AUTO_INCREMENT,
  `device_id`          BIGINT        NOT NULL COMMENT '设备ID',
  `stat_type`          TINYINT       NOT NULL COMMENT '统计粒度：1-小时 2-天 3-月',
  `stat_time`          DATETIME      NOT NULL COMMENT '统计时间点',
  `avg_active_power`   DECIMAL(12,3) DEFAULT NULL COMMENT '平均有功功率(kW)',
  `max_active_power`   DECIMAL(12,3) DEFAULT NULL COMMENT '最大有功功率(kW)',
  `min_active_power`   DECIMAL(12,3) DEFAULT NULL COMMENT '最小有功功率(kW)',
  `avg_voltage_a`      DECIMAL(10,3) DEFAULT NULL COMMENT 'A相平均电压(V)',
  `avg_current_a`      DECIMAL(10,3) DEFAULT NULL COMMENT 'A相平均电流(A)',
  `avg_power_factor`   DECIMAL(5,4)  DEFAULT NULL COMMENT '平均功率因数',
  `total_energy`       DECIMAL(14,3) DEFAULT NULL COMMENT '统计周期用电量(kWh)',
  `max_demand`         DECIMAL(12,3) DEFAULT NULL COMMENT '最大需量(kW)',
  `avg_thd_voltage`    DECIMAL(6,3)  DEFAULT NULL COMMENT '平均电压THD(%)',
  `avg_thd_current`    DECIMAL(6,3)  DEFAULT NULL COMMENT '平均电流THD(%)',
  `create_time`        DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_device_stat` (`device_id`, `stat_type`, `stat_time`),
  KEY `idx_stat_time` (`stat_time`, `stat_type`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='历史统计数据表';

-- ====================================================
-- 8. 告警规则表 alarm_rule
-- ====================================================
DROP TABLE IF EXISTS `alarm_rule`;
CREATE TABLE `alarm_rule` (
  `id`            BIGINT       NOT NULL AUTO_INCREMENT COMMENT '规则ID',
  `rule_name`     VARCHAR(100) NOT NULL COMMENT '规则名称',
  `device_id`     BIGINT       DEFAULT NULL COMMENT '设备ID（NULL表示全局规则）',
  `device_type_id` BIGINT      DEFAULT NULL COMMENT '设备类型ID',
  `param_code`    VARCHAR(50)  NOT NULL COMMENT '监测参数编码（如voltage_a/current_a）',
  `param_name`    VARCHAR(50)  NOT NULL COMMENT '参数名称',
  `alarm_level`   TINYINT      NOT NULL COMMENT '告警级别：1-提示 2-一般 3-严重 4-紧急',
  `condition_type` TINYINT     NOT NULL COMMENT '条件类型：1->上限 2-<下限 3-范围外',
  `upper_limit`   DECIMAL(14,4) DEFAULT NULL COMMENT '上限值',
  `lower_limit`   DECIMAL(14,4) DEFAULT NULL COMMENT '下限值',
  `duration_sec`  INT          NOT NULL DEFAULT 0 COMMENT '持续时间(秒)，0表示立即告警',
  `enabled`       TINYINT      NOT NULL DEFAULT 1 COMMENT '启用状态：0-禁用 1-启用',
  `description`   VARCHAR(200) DEFAULT NULL COMMENT '规则描述',
  `create_time`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `deleted`       TINYINT      NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  KEY `idx_device_id` (`device_id`),
  KEY `idx_param_code` (`param_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='告警规则配置表';

-- ====================================================
-- 9. 告警记录表 alarm_record
-- ====================================================
DROP TABLE IF EXISTS `alarm_record`;
CREATE TABLE `alarm_record` (
  `id`              BIGINT       NOT NULL AUTO_INCREMENT COMMENT '告警ID',
  `alarm_no`        VARCHAR(30)  NOT NULL COMMENT '告警编号',
  `device_id`       BIGINT       NOT NULL COMMENT '设备ID',
  `rule_id`         BIGINT       DEFAULT NULL COMMENT '告警规则ID',
  `alarm_type`      TINYINT      NOT NULL COMMENT '告警类型：1-越限 2-设备故障 3-通信异常 4-电能质量',
  `alarm_level`     TINYINT      NOT NULL COMMENT '告警级别：1-提示 2-一般 3-严重 4-紧急',
  `param_code`      VARCHAR(50)  DEFAULT NULL COMMENT '告警参数编码',
  `param_name`      VARCHAR(50)  DEFAULT NULL COMMENT '告警参数名称',
  `actual_value`    DECIMAL(14,4) DEFAULT NULL COMMENT '告警时实际值',
  `threshold_value` DECIMAL(14,4) DEFAULT NULL COMMENT '阈值',
  `alarm_title`     VARCHAR(200) NOT NULL COMMENT '告警标题',
  `alarm_content`   VARCHAR(500) NOT NULL COMMENT '告警详情',
  `alarm_time`      DATETIME     NOT NULL COMMENT '告警发生时间',
  `restore_time`    DATETIME     DEFAULT NULL COMMENT '告警恢复时间',
  `status`          TINYINT      NOT NULL DEFAULT 0 COMMENT '状态：0-未确认 1-已确认 2-已处理 3-已关闭',
  `handler_id`      BIGINT       DEFAULT NULL COMMENT '处理人ID',
  `handle_time`     DATETIME     DEFAULT NULL COMMENT '处理时间',
  `handle_note`     VARCHAR(500) DEFAULT NULL COMMENT '处理备注',
  `is_push`         TINYINT      NOT NULL DEFAULT 0 COMMENT '是否已推送：0-否 1-是',
  `create_time`     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time`     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_alarm_no` (`alarm_no`),
  KEY `idx_device_id` (`device_id`),
  KEY `idx_alarm_time` (`alarm_time`),
  KEY `idx_status` (`status`),
  KEY `idx_level` (`alarm_level`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='告警记录表';

-- ====================================================
-- 10. 事件日志表 event_log
-- ====================================================
DROP TABLE IF EXISTS `event_log`;
CREATE TABLE `event_log` (
  `id`           BIGINT       NOT NULL AUTO_INCREMENT COMMENT '日志ID',
  `event_type`   TINYINT      NOT NULL COMMENT '事件类型：1-操作日志 2-系统事件 3-设备事件',
  `event_code`   VARCHAR(50)  NOT NULL COMMENT '事件编码',
  `event_name`   VARCHAR(100) NOT NULL COMMENT '事件名称',
  `device_id`    BIGINT       DEFAULT NULL COMMENT '关联设备ID',
  `user_id`      BIGINT       DEFAULT NULL COMMENT '操作用户ID',
  `ip_address`   VARCHAR(50)  DEFAULT NULL COMMENT '操作IP',
  `event_detail` TEXT         DEFAULT NULL COMMENT '事件详情(JSON)',
  `event_time`   DATETIME     NOT NULL COMMENT '事件时间',
  `create_time`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_event_type` (`event_type`),
  KEY `idx_device_id` (`device_id`),
  KEY `idx_user_id` (`user_id`),
  KEY `idx_event_time` (`event_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='事件日志表';

-- ====================================================
-- 11. 报表任务配置表 report_task
-- ====================================================
DROP TABLE IF EXISTS `report_task`;
CREATE TABLE `report_task` (
  `id`            BIGINT       NOT NULL AUTO_INCREMENT COMMENT '任务ID',
  `task_name`     VARCHAR(100) NOT NULL COMMENT '报表名称',
  `report_type`   TINYINT      NOT NULL COMMENT '报表类型：1-日报 2-周报 3-月报 4-自定义',
  `device_ids`    TEXT         DEFAULT NULL COMMENT '设备ID列表(JSON数组)',
  `start_time`    DATETIME     DEFAULT NULL COMMENT '数据开始时间',
  `end_time`      DATETIME     DEFAULT NULL COMMENT '数据结束时间',
  `cron_expr`     VARCHAR(50)  DEFAULT NULL COMMENT '定时表达式（定时报表）',
  `file_path`     VARCHAR(255) DEFAULT NULL COMMENT '生成文件路径',
  `file_name`     VARCHAR(100) DEFAULT NULL COMMENT '文件名',
  `status`        TINYINT      NOT NULL DEFAULT 0 COMMENT '状态：0-待生成 1-生成中 2-已完成 3-失败',
  `creator_id`    BIGINT       DEFAULT NULL COMMENT '创建人ID',
  `create_time`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `deleted`       TINYINT      NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='报表任务配置表';

-- ====================================================
-- 12. IoT 网关表 iot_gateway
-- ====================================================
DROP TABLE IF EXISTS `iot_gateway`;
CREATE TABLE `iot_gateway` (
  `id`              BIGINT       NOT NULL AUTO_INCREMENT COMMENT '网关ID',
  `gateway_code`    VARCHAR(50)  NOT NULL COMMENT '网关编号',
  `gateway_name`    VARCHAR(100) NOT NULL COMMENT '网关名称',
  `ip_address`      VARCHAR(50)  DEFAULT NULL COMMENT 'IP地址',
  `port`            INT          DEFAULT NULL COMMENT '端口',
  `protocol`        VARCHAR(20)  DEFAULT NULL COMMENT '通信协议（MQTT/Modbus/IEC104）',
  `network_type`    VARCHAR(20)  DEFAULT NULL COMMENT '网络类型（4G/5G/光纤/以太网）',
  `status`          TINYINT      NOT NULL DEFAULT 1 COMMENT '在线状态：0-离线 1-在线',
  `last_heartbeat`  DATETIME     DEFAULT NULL COMMENT '最后心跳时间',
  `firmware_version` VARCHAR(50) DEFAULT NULL COMMENT '固件版本',
  `location`        VARCHAR(200) DEFAULT NULL COMMENT '安装位置',
  `create_time`     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time`     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `deleted`         TINYINT      NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_gateway_code` (`gateway_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='IoT网关表';

-- ====================================================
-- 初始化数据
-- ====================================================

-- 初始化角色
INSERT INTO `sys_role` (`role_code`, `role_name`, `description`) VALUES
('ROLE_ADMIN',    '系统管理员', '拥有所有权限'),
('ROLE_OPERATOR', '运维人员',   '负责日常运维操作'),
('ROLE_VIEWER',   '只读用户',   '仅查看数据，无操作权限');

-- 初始化用户（密码 admin123 的 BCrypt 哈希）
INSERT INTO `sys_user` (`username`, `password`, `real_name`, `email`, `phone`, `status`) VALUES
('admin',    '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iAt6ZkGa', '系统管理员', 'admin@powermonitor.com', '13800000001', 1),
('operator', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iAt6ZkGa', '运维人员',   'op@powermonitor.com',    '13800000002', 1),
('viewer',   '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iAt6ZkGa', '只读用户',   'view@powermonitor.com',  '13800000003', 1);

-- 用户角色关联
INSERT INTO `sys_user_role` (`user_id`, `role_id`) VALUES
(1, 1), (2, 2), (3, 3);

-- 初始化设备类型
INSERT INTO `device_type` (`type_code`, `type_name`, `description`) VALUES
('TRANSFORMER',  '变压器',   '电力变压器，升压/降压设备'),
('SWITCHGEAR',   '开关柜',   '高低压开关柜'),
('CABLE_LINE',   '线路',     '输配电线路'),
('DIST_BOX',     '配电箱',   '低压配电箱'),
('SMART_METER',  '智能电表', 'IoT智能电能表'),
('CAPACITOR',    '电容补偿', '无功补偿电容柜');

-- 初始化设备档案（示例数据）
INSERT INTO `device_info` (`device_code`,`device_name`,`device_type_id`,`location`,`manufacturer`,`model`,`rated_voltage`,`rated_current`,`rated_power`,`install_date`,`status`,`longitude`,`latitude`) VALUES
('T001','1号主变压器',    1,'1号变电站A区','国家电网','S11-2000/10',10.5,110.0,2000.0,'2022-01-15',1,116.3974,39.9093),
('T002','2号主变压器',    1,'1号变电站B区','国家电网','S11-1600/10',10.5,88.0, 1600.0,'2022-03-20',1,116.3980,39.9095),
('SG001','10kV进线开关柜',2,'1号变电站一楼','正泰电气','KYN28-12',  10.0,630.0,NULL,  '2022-01-15',1,116.3975,39.9092),
('SG002','400V出线开关柜',2,'1号变电站一楼','正泰电气','GCS-0.4',   0.4, 1600.0,NULL, '2022-01-15',1,116.3975,39.9092),
('CL001','1号馈线',      3,'架空线路区',  NULL,       NULL,          10.0,200.0,NULL,  '2022-06-01',1,116.3990,39.9100),
('SM001','1号智能电表',   5,'1号变电站计量室','许继电气','DTSD66',   0.22,100.0,NULL,  '2022-01-15',1,116.3974,39.9093),
('SM002','2号智能电表',   5,'2号配电室',  '许继电气','DTSD66',       0.22,100.0,NULL,  '2022-02-01',1,116.4000,39.9080),
('DB001','生产车间配电箱',4,'生产车间一楼','德力西','XL-21',         0.4, 400.0,NULL,  '2022-04-01',1,116.4010,39.9070);

-- 初始化 IoT 网关
INSERT INTO `iot_gateway` (`gateway_code`,`gateway_name`,`ip_address`,`port`,`protocol`,`network_type`,`status`) VALUES
('GW001','1号变电站网关','192.168.1.100',1883,'MQTT',  '光纤',1),
('GW002','2号配电室网关','192.168.1.101',502, 'Modbus','工业以太网',1),
('GW003','户外线路网关','192.168.1.102', 2404,'IEC104','4G/5G',1);

-- 初始化告警规则
INSERT INTO `alarm_rule` (`rule_name`,`device_type_id`,`param_code`,`param_name`,`alarm_level`,`condition_type`,`upper_limit`,`lower_limit`,`duration_sec`,`description`) VALUES
('电压上限告警',  NULL,'voltage_a','A相电压',2,1,253.00,NULL,30,'相电压超过253V（额定220V的115%）'),
('电压下限告警',  NULL,'voltage_a','A相电压',2,2,NULL,187.00,30,'相电压低于187V（额定220V的85%）'),
('电压越限紧急',  NULL,'voltage_a','A相电压',4,3,264.00,176.00,10,'相电压超过264V或低于176V（±20%）'),
('电流过载告警',  NULL,'current_a','A相电流',3,1,110.00,NULL, 60,'电流超过额定值110%'),
('功率因数低告警',NULL,'power_factor','功率因数',2,2,NULL,0.85,120,'功率因数低于0.85'),
('谐波超标告警',  NULL,'voltage_thd_a','电压THD',2,1,5.00,NULL,30,'电压谐波畸变率超过5%'),
('频率超限告警',  NULL,'frequency','频率',3,3,50.50,49.50,10,'频率超出49.5~50.5Hz范围'),
('温度过高告警',  NULL,'temperature','设备温度',3,1,70.00,NULL,60,'设备温度超过70°C'),
('变压器过载严重',1,   'active_power','有功功率',4,1,NULL,NULL,30,'变压器负载率超过120%'),
('电流不平衡告警',NULL,'current_unbalance','电流不平衡度',2,1,15.00,NULL,60,'三相电流不平衡度超过15%');

-- ====================================================
-- 模拟实时数据（用于测试/演示）
-- ====================================================
INSERT INTO `realtime_data` (`device_id`,`collect_time`,`voltage_a`,`voltage_b`,`voltage_c`,`current_a`,`current_b`,`current_c`,`active_power`,`reactive_power`,`apparent_power`,`power_factor`,`frequency`,`voltage_thd_a`,`positive_energy`,`temperature`) VALUES
(1,'2026-03-03 11:00:00',220.5,221.2,219.8,85.3,86.1,84.9,56.2,12.3,57.5,0.978,50.01,2.1,125680.5,42.3),
(1,'2026-03-03 11:05:00',221.0,220.8,220.2,87.5,88.0,86.8,57.8,12.8,59.2,0.976,50.02,2.3,125690.7,42.5),
(1,'2026-03-03 11:10:00',219.8,220.1,219.5,82.1,83.0,81.8,54.1,11.9,55.4,0.977,49.99,2.0,125700.2,42.1),
(2,'2026-03-03 11:00:00',10450.0,10480.0,10430.0,52.3,53.1,51.9,878.5,125.3,888.4,0.989,50.01,1.2,258960.0,38.5),
(2,'2026-03-03 11:05:00',10460.0,10470.0,10440.0,54.0,54.8,53.5,906.2,128.9,915.4,0.990,50.02,1.3,258980.0,38.7),
(6,'2026-03-03 11:00:00',220.1,220.5,219.9,12.5,12.8,12.3,8.1,1.8,8.3,0.976,50.00,1.8,5680.3,NULL),
(7,'2026-03-03 11:00:00',219.8,220.2,219.6,18.3,18.9,18.1,11.8,2.5,12.1,0.975,50.01,2.0,8920.5,NULL);

-- ====================================================
-- 模拟告警记录
-- ====================================================
INSERT INTO `alarm_record` (`alarm_no`,`device_id`,`rule_id`,`alarm_type`,`alarm_level`,`param_code`,`param_name`,`actual_value`,`threshold_value`,`alarm_title`,`alarm_content`,`alarm_time`,`status`) VALUES
('ALM20260301001',1,1,1,2,'voltage_a','A相电压',255.30,253.00,'1号主变压器 - A相电压偏高','A相电压255.3V，超过上限253V，请检查供电质量','2026-03-01 08:23:15',2),
('ALM20260301002',3,5,1,2,'power_factor','功率因数',0.82,0.85,'1号开关柜 - 功率因数偏低','功率因数0.82，低于0.85，建议投入无功补偿','2026-03-01 14:10:00',1),
('ALM20260302001',1,8,1,3,'temperature','设备温度',72.50,70.00,'1号主变压器 - 温度过高','变压器温度72.5°C，超过70°C上限，请检查散热','2026-03-02 09:45:30',0),
('ALM20260302002',4,6,1,2,'voltage_thd_a','电压THD',6.20,5.00,'400V开关柜 - 谐波超标','A相电压谐波畸变率6.2%，超过5%限值','2026-03-02 16:20:00',0),
('ALM20260303001',2,9,1,4,'active_power','有功功率',1980.00,1920.00,'2号主变压器 - 变压器过载','有功功率1980kW，超过额定容量120%，请立即减负荷','2026-03-03 10:30:00',0);

-- ====================================================
-- 模拟历史统计数据
-- ====================================================
INSERT INTO `history_statistics` (`device_id`,`stat_type`,`stat_time`,`avg_active_power`,`max_active_power`,`min_active_power`,`avg_voltage_a`,`avg_current_a`,`avg_power_factor`,`total_energy`,`max_demand`) VALUES
(1,2,'2026-03-01 00:00:00',52.3,68.5,35.2,220.2,78.5,0.975,1255.2,68.5),
(1,2,'2026-03-02 00:00:00',55.8,72.3,38.1,219.8,82.3,0.977,1339.2,72.3),
(1,2,'2026-03-03 00:00:00',56.5,71.8,40.2,220.1,83.1,0.978,678.0, 71.8),
(2,2,'2026-03-01 00:00:00',856.2,1050.5,625.3,10455.0,48.2,0.988,20548.8,1050.5),
(2,2,'2026-03-02 00:00:00',892.5,1125.8,680.1,10460.0,50.1,0.989,21420.0,1125.8),
(1,1,'2026-03-03 08:00:00',54.2,63.5,45.2,220.0,80.5,0.976,54.2, 63.5),
(1,1,'2026-03-03 09:00:00',57.3,68.2,48.5,220.3,83.8,0.977,57.3, 68.2),
(1,1,'2026-03-03 10:00:00',56.8,70.1,46.2,220.1,82.5,0.978,56.8, 70.1),
(1,3,'2026-02-01 00:00:00',48.5,82.3,28.5,220.5,72.5,0.974,32856.0,82.3),
(1,3,'2026-03-01 00:00:00',53.2,78.5,32.1,220.2,79.8,0.976,3273.6, 78.5);

-- 事件日志示例
INSERT INTO `event_log` (`event_type`,`event_code`,`event_name`,`device_id`,`user_id`,`ip_address`,`event_detail`,`event_time`) VALUES
(1,'USER_LOGIN',  '用户登录',     NULL,1,'192.168.1.50', '{"username":"admin","result":"success"}',          '2026-03-03 08:00:00'),
(3,'DEV_OFFLINE', '设备离线告警', 5,   NULL,'',           '{"deviceCode":"CL001","duration":120}',            '2026-03-03 09:15:30'),
(1,'ALARM_HANDLE','告警处理',     1,   2,'192.168.1.51', '{"alarmNo":"ALM20260301001","action":"handle"}',    '2026-03-03 09:30:00'),
(2,'SYS_STARTUP', '系统启动',     NULL,NULL,'127.0.0.1', '{"version":"1.0.0","startTime":"2026-03-03"}',     '2026-03-03 07:50:00');

SET FOREIGN_KEY_CHECKS = 1;
-- ====================================================
-- 脚本结束
-- ====================================================
