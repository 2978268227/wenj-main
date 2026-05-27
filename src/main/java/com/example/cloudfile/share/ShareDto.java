package com.example.cloudfile.share;

import java.time.LocalDateTime;

public class ShareDto {
    private Long id;
    private Long fileId;
    private String fileName;
    private String shareToken;
    private String shareUrl;
    private LocalDateTime expireTime;
    private boolean active;

    public static ShareDto from(FileShare share) {
        ShareDto dto = new ShareDto();
        dto.setId(share.getId());
        dto.setFileId(share.getFile().getId());
        dto.setFileName(share.getFile().getOriginalName());
        dto.setShareToken(share.getShareToken());
        dto.setShareUrl("/share/" + share.getShareToken());
        dto.setExpireTime(share.getExpireTime());
        dto.setActive(share.isActive());
        return dto;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getFileId() {
        return fileId;
    }

    public void setFileId(Long fileId) {
        this.fileId = fileId;
    }

    public String getFileName() {
        return fileName;
    }

    public void setFileName(String fileName) {
        this.fileName = fileName;
    }

    public String getShareToken() {
        return shareToken;
    }

    public void setShareToken(String shareToken) {
        this.shareToken = shareToken;
    }

    public String getShareUrl() {
        return shareUrl;
    }

    public void setShareUrl(String shareUrl) {
        this.shareUrl = shareUrl;
    }

    public LocalDateTime getExpireTime() {
        return expireTime;
    }

    public void setExpireTime(LocalDateTime expireTime) {
        this.expireTime = expireTime;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }
}
