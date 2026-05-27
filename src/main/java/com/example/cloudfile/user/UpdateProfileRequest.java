package com.example.cloudfile.user;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;

public class UpdateProfileRequest {
    @NotBlank(message = "昵称不能为空")
    @Size(max = 80, message = "昵称不能超过80个字符")
    private String nickname;

    public String getNickname() {
        return nickname;
    }

    public void setNickname(String nickname) {
        this.nickname = nickname;
    }
}
