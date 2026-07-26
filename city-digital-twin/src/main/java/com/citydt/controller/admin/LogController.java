package com.citydt.controller.admin;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.citydt.model.entity.AdminOperationLog;
import com.citydt.model.entity.DataImportLog;
import com.citydt.service.LogService;
import jakarta.validation.constraints.Min;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;

@RestController
@Validated
@RequestMapping("/api/admin/logs")
public class LogController {

    @Autowired
    private LogService logService;

    /**
     * 权限标识：admin:log:import:list（预留，暂不校验）
     */
    @GetMapping("/import")
    public IPage<DataImportLog> getImportLogs(
            @RequestParam(defaultValue = "1") @Min(value = 1, message = "页码必须大于等于 1") int page,
            @RequestParam(defaultValue = "10") @Min(value = 1, message = "每页条数必须大于等于 1") int size,
            @RequestParam(required = false) String tableName) {
        return logService.getImportLogs(page, size, tableName);
    }

    /**
     * 权限标识：admin:log:operation:list（预留，暂不校验）
     */
    @GetMapping("/operation")
    public IPage<AdminOperationLog> getOperationLogs(
            @RequestParam(defaultValue = "1") @Min(value = 1, message = "页码必须大于等于 1") int page,
            @RequestParam(defaultValue = "10") @Min(value = 1, message = "每页条数必须大于等于 1") int size,
            @RequestParam(required = false) String adminUser,
            @RequestParam(required = false)
            @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime startTime,
            @RequestParam(required = false)
            @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime endTime) {
        return logService.getOperationLogs(page, size, adminUser, startTime, endTime);
    }

    @DeleteMapping("/operation/batch")
    public void deleteOperationLogs(@RequestBody java.util.List<Long> ids) {
        logService.deleteOperationLogs(ids);
    }

    @DeleteMapping("/operation/clear")
    public void clearAllOperationLogs() {
        logService.clearAllOperationLogs();
    }
}
