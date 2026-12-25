package com.focustime.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.focustime.entity.RefreshToken;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

public interface RefreshTokenMapper extends BaseMapper<RefreshToken> {

    @Select("SELECT * FROM refresh_token WHERE token_hash = #{tokenHash} LIMIT 1")
    RefreshToken findByTokenHash(@Param("tokenHash") String tokenHash);

    @Update("UPDATE refresh_token SET revoked = 1 WHERE id = #{id} AND revoked = 0")
    int revokeById(@Param("id") Long id);

    /** 改密 / 重置密码 / 检测到令牌重放时，吊销该用户全部刷新令牌 */
    @Update("UPDATE refresh_token SET revoked = 1 WHERE user_id = #{userId} AND revoked = 0")
    int revokeAllByUserId(@Param("userId") Long userId);
}