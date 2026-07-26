package com.citydt.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.citydt.model.entity.AdminOperationLog;
import com.citydt.model.entity.DataImportLog;

import java.time.LocalDateTime;

public interface LogService {

    IPage<DataImportLog> getImportLogs(int page, int size, String tableName);

    IPage<AdminOperationLog> getOperationLogs(int page, int size, String adminUser,
                                              LocalDateTime startTime, LocalDateTime endTime);

    DataImportLog triggerManualImport(String adminUser);

    void logOperation(String adminUser, String operation, String targetType, Long targetId, String details);

    void deleteOperationLogs(java.util.List<Long> ids);

    void clearAllOperationLogs();
}
