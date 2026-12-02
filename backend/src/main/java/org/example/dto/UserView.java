package org.example.dto;

import org.example.entity.User;

public record UserView(Long id, String nickname, String account, String phone, String avatar) {
    public static UserView from(User user) {
        return new UserView(user.getId(), user.getNickname(), user.getAccount(), user.getPhone(), user.getAvatar());
    }
}
