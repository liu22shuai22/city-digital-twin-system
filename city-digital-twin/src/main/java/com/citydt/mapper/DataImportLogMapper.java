package com.citydt.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.citydt.model.entity.DataImportLog;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface DataImportLogMapper extends BaseMapper<DataImportLog> {

    @Select("SELECT id, table_name AS tableName, source_desc AS sourceDesc, " +
            "record_count AS recordCount, import_time AS importTime, status " +
            "FROM data_import_log ORDER BY import_time DESC")
    IPage<DataImportLog> selectImportLogsPage(Page<?> page);

    @Select("SELECT id, table_name AS tableName, source_desc AS sourceDesc, " +
            "record_count AS recordCount, import_time AS importTime, status " +
            "FROM data_import_log WHERE table_name = #{tableName} ORDER BY import_time DESC")
    IPage<DataImportLog> selectImportLogsByTableName(Page<?> page, @Param("tableName") String tableName);
}
