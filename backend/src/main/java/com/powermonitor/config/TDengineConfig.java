package com.powermonitor.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

/**
 * TDengine 数据源配置
 *
 * 注意：DataSource 不声明为独立的 @Bean，
 * 因为 Spring 容器中存在多个 DataSource 时，MyBatis 的 SqlSessionFactory 会
 * 在没有 @Primary 标注的情况下随机选一个，导致 MySQL 查询被路由到 TDengine。
 * 通过将 DataSource 内联在 JdbcTemplate 方法内，让 Spring 容器中只留 Druid 的
 * MySQL DataSource 作为唯一主数据源。
 */
@Configuration
public class TDengineConfig {

    @Value("${spring.tdengine.url}")
    private String url;

    @Value("${spring.tdengine.username}")
    private String username;

    @Value("${spring.tdengine.password}")
    private String password;

    @Value("${spring.tdengine.driver-class-name}")
    private String driverClassName;

    /**
     * TDengine 专用 JdbcTemplate。
     * DataSource 在此方法内部构建，不作为 @Bean 暴露给 Spring 容器，
     * 从而避免 MyBatis 的 SqlSessionFactory 误用此数据源。
     */
    @Bean(name = "tdengineJdbcTemplate")
    public JdbcTemplate tdengineJdbcTemplate() {
        DriverManagerDataSource ds = new DriverManagerDataSource();
        ds.setDriverClassName(driverClassName);
        ds.setUrl(url);
        ds.setUsername(username);
        ds.setPassword(password);
        return new JdbcTemplate(ds);
    }
}
