package com.citydt.controller.admin;

import com.citydt.constant.AuthConstants;
import com.citydt.model.entity.DataImportLog;
import com.citydt.service.LogService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Objects;

@RestController
@RequestMapping("/api/admin/data-import")
public class DataImportController {

    @Autowired
    private LogService logService;

    @PostMapping("/trigger")
    public DataImportLog triggerImport(
            @RequestAttribute(AuthConstants.REQUEST_ADMIN_USERNAME) String adminUser) {
        return logService.triggerManualImport(Objects.requireNonNullElse(adminUser, "admin"));
    }
}
