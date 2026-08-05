package com.citydt.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.citydt.model.entity.User;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface UserMapper extends BaseMapper<User> {

    @Select("SELECT id, username, password, nickname, phone, avatar_url AS avatarUrl, role, status, " +
            "created_at AS createdAt, updated_at AS updatedAt FROM users WHERE username = #{username} LIMIT 1")
    User selectByUsername(@Param("username") String username);

    @Select("SELECT id, username, password, nickname, phone, avatar_url AS avatarUrl, role, status, " +
            "created_at AS createdAt, updated_at AS updatedAt FROM users WHERE id = #{id} LIMIT 1")
    User selectById(@Param("id") Long id);

    @Select("SELECT COUNT(*) + 1 FROM users u " +
            "WHERE u.role = 'citizen' AND (" +
            "  (SELECT COUNT(*) FROM scenario_votes WHERE user_id = u.id) + " +
            "  (SELECT COUNT(*) FROM public_feedback WHERE user_id = u.id)" +
            ") > #{activityScore}")
    int countUsersWithHigherActivity(@Param("activityScore") int activityScore);
}
