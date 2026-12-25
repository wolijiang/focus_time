package com.focustime.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.focustime.entity.User;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

public interface UserMapper extends BaseMapper<User> {

    @Select("SELECT * FROM `user` WHERE email = #{email} LIMIT 1")
    User findByEmail(@Param("email") String email);

    @Update("UPDATE `user` SET last_login_at = NOW() WHERE id = #{id}")
    int updateLastLoginAt(@Param("id") Long id);
}