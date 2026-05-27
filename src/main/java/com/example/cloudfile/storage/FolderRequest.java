package com.example.cloudfile.storage;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;

public class FolderRequest {
    @NotBlank(message = "文件夹名称不能为空")
    @Size(max = 160, message = "文件夹名称不能超过160个字符")
    private String name;
    private Long parentId;

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public Long getParentId() {
        return parentId;
    }

    public void setParentId(Long parentId) {
        this.parentId = parentId;
    }
}
