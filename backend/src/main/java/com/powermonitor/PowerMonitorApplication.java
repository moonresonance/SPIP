package com.powermonitor;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * 智能配电监控系统 启动类
 */
@SpringBootApplication
@MapperScan("com.powermonitor.mapper")
@EnableScheduling
public class PowerMonitorApplication {
    public static void main(String[] args) {
        SpringApplication.run(PowerMonitorApplication.class, args);
    }
}
