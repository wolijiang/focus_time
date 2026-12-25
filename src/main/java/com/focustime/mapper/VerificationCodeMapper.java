package com.focustime.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.focustime.entity.EmailVerificationCode;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDateTime;

public interface VerificationCodeMapper extends BaseMapper<EmailVerificationCode> {

    /** 同邮箱同场景，since 之后的发送次数（60 秒间隔频控） */
    @Select("SELECT COUNT(*) FROM email_verification_code " +
            "WHERE email = #{email} AND scene = #{scene} AND created_at >= #{since}")
    long countSince(@Param("email") String email,
                    @Param("scene") String scene,
                    @Param("since") LocalDateTime since);

    /** 同邮箱（不分场景）since 之后的发送次数（每日上限） */
    @Select("SELECT COUNT(*) FROM email_verification_code " +
            "WHERE email = #{email} AND created_at >= #{since}")
    long countByEmailSince(@Param("email") String email,
                           @Param("since") LocalDateTime since);

    /** 同 IP since 之后的发送次数（每小时上限） */
    @Select("SELECT COUNT(*) FROM email_verification_code " +
            "WHERE ip = #{ip} AND created_at >= #{since}")
    long countByIpSince(@Param("ip") String ip,
                        @Param("since") LocalDateTime since);

    /** 最新一条未使用验证码（新码发出后旧码自然失效） */
    @Select("SELECT * FROM email_verification_code " +
            "WHERE email = #{email} AND scene = #{scene} AND used = 0 " +
            "ORDER BY id DESC LIMIT 1")
    EmailVerificationCode findLatestUnused(@Param("email") String email,
                                           @Param("scene") String scene);

    @Update("UPDATE email_verification_code SET attempts = attempts + 1 WHERE id = #{id}")
    int incrementAttempts(@Param("id") Long id);

    /** 条件更新防并发重放：影响行数为 0 说明已被其他请求用掉 */
    @Update("UPDATE email_verification_code SET used = 1 WHERE id = #{id} AND used = 0")
    int markUsed(@Param("id") Long id);

    @Delete("DELETE FROM email_verification_code WHERE expires_at < DATE_SUB(NOW(), INTERVAL 1 DAY)")
    int deleteExpired();
}