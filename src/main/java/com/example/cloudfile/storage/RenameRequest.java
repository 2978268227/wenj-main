package com.example.cloudfile.storage;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;

public class RenameRequest {
    @NotBlank(message = "名称不能为空")
    @Size(max = 255, message = "名称不能超过255个字符")
    private String name;

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }
}
