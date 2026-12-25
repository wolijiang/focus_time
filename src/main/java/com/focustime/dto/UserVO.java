package com.focustime.dto;

import com.focustime.entity.User;
import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * 对外用户信息，绝不包含密码哈希。
 */
@Data
@AllArgsConstructor
public class UserVO {

    private Long id;
    private String email;
    private String nickname;

    public static UserVO from(User user) {
        return new UserVO(user.getId(), user.getEmail(), user.getNickname());
    }
}