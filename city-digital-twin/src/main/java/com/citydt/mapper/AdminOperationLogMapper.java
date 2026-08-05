package com.citydt.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.citydt.model.entity.AdminOperationLog;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface AdminOperationLogMapper extends BaseMapper<AdminOperationLog> {

    @Select("<script>" +
            "SELECT id, admin_user AS adminUser, operation, target_type AS targetType, " +
            "target_id AS targetId, details, created_at AS createdAt " +
            "FROM admin_operation_log " +
            "<where>" +
            "<if test='adminUser != null and adminUser != \"\"'>" +
            "AND admin_user = #{adminUser} " +
            "</if>" +
            "<if test='startTime != null'>" +
            "AND created_at &gt;= #{startTime} " +
            "</if>" +
            "<if test='endTime != null'>" +
            "AND created_at &lt;= #{endTime} " +
            "</if>" +
            "</where>" +
            "ORDER BY created_at DESC" +
            "</script>")
    IPage<AdminOperationLog> selectOperationLogsPage(Page<?> page,
                                                      @Param("adminUser") String adminUser,
                                                      @Param("startTime") LocalDateTime startTime,
                                                      @Param("endTime") LocalDateTime endTime);

    @Select("SELECT id, admin_user AS adminUser, operation, details, created_at AS createdAt " +
            "FROM admin_operation_log WHERE operation = 'UPDATE_CONFIG' ORDER BY created_at DESC LIMIT 200")
    List<AdminOperationLog> selectConfigUpdateLogs();
}
