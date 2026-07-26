package com.citydt.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("data_import_log")
public class DataImportLog {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String tableName;

    private String sourceDesc;

    private Integer recordCount;

    private LocalDateTime importTime;

    private String status;
}
