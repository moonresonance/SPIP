package com.powermonitor.service;

import com.powermonitor.controller.ReportController.ReportPreview;

import java.util.List;

/**
 * 报表服务接口
 */
public interface ReportService {

    /** 生成报表预览数据 */
    ReportPreview preview(List<Long> deviceIds, String startTime, String endTime,
                          Integer statType, String reportName);
}
