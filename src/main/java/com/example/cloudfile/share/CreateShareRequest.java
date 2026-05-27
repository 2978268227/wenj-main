package com.example.cloudfile.share;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import java.time.LocalDateTime;

public class CreateShareRequest {
    @NotNull(message = "文件ID不能为空")
    private Long fileId;

    @NotBlank(message = "提取码不能为空")
    @Size(max = 32, message = "提取码不能超过32个字符")
    private String extractionCode;

    @NotNull(message = "过期时间不能为空")
    private LocalDateTime expireTime;

    public Long getFileId() {
        return fileId;
    }

    public void setFileId(Long fileId) {
        this.fileId = fileId;
    }

    public String getExtractionCode() {
        return extractionCode;
    }

    public void setExtractionCode(String extractionCode) {
        this.extractionCode = extractionCode;
    }

    public LocalDateTime getExpireTime() {
        return expireTime;
    }

    public void setExpireTime(LocalDateTime expireTime) {
        this.expireTime = expireTime;
    }
}
