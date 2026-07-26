package com.citydt.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.citydt.mapper.AdminOperationLogMapper;
import com.citydt.mapper.DataImportLogMapper;
import com.citydt.model.entity.AdminOperationLog;
import com.citydt.model.entity.DataImportLog;
import com.citydt.service.LogService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
public class LogServiceImpl implements LogService {

    @Autowired
    private DataImportLogMapper dataImportLogMapper;

    @Autowired
    private AdminOperationLogMapper operationLogMapper;

    @Override
    public IPage<DataImportLog> getImportLogs(int page, int size, String tableName) {
        Page<DataImportLog> pageParam = new Page<>(page, size);
        if (tableName != null && !tableName.isEmpty()) {
            return dataImportLogMapper.selectImportLogsByTableName(pageParam, tableName);
        }
        return dataImportLogMapper.selectImportLogsPage(pageParam);
    }

    @Override
    public IPage<AdminOperationLog> getOperationLogs(int page, int size, String adminUser,
                                                     LocalDateTime startTime, LocalDateTime endTime) {
        Page<AdminOperationLog> pageParam = new Page<>(page, size);
        return operationLogMapper.selectOperationLogsPage(pageParam, adminUser, startTime, endTime);
    }

    @Override
    public DataImportLog triggerManualImport(String adminUser) {
        DataImportLog log = new DataImportLog();
        log.setTableName("_manual_trigger");
        log.setSourceDesc("管理员手动触发（" + adminUser + "）");
        log.setRecordCount(0);
        log.setImportTime(LocalDateTime.now());
        log.setStatus("SUCCESS");
        dataImportLogMapper.insert(log);

        // 记录操作日志，注意此时 log.getId() 已由 MyBatis-Plus 自动填充
        logOperation(adminUser, "TRIGGER_DATA_IMPORT", "data_import_log", log.getId(),
                "记录手动导入请求；实际 ETL 任务需由运维脚本或定时任务执行");

        return log;
    }

    @Override
    public void logOperation(String adminUser, String operation, String targetType, Long targetId, String details) {
        AdminOperationLog op = new AdminOperationLog();
        op.setAdminUser(adminUser);
        op.setOperation(operation);
        op.setTargetType(targetType);
        op.setTargetId(targetId);
        op.setDetails(details);
        op.setCreatedAt(LocalDateTime.now());
        operationLogMapper.insert(op);
    }

    @Override
    public void deleteOperationLogs(java.util.List<Long> ids) {
        if (ids != null && !ids.isEmpty()) {
            operationLogMapper.deleteBatchIds(ids);
        }
    }

    @Override
    public void clearAllOperationLogs() {
        operationLogMapper.delete(null);
    }
}
