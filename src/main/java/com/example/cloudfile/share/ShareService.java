package com.example.cloudfile.share;

import com.example.cloudfile.common.BusinessException;
import com.example.cloudfile.storage.StorageService;
import com.example.cloudfile.storage.StoredFile;
import com.example.cloudfile.user.UserAccount;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class ShareService {
    private final FileShareRepository shareRepository;
    private final StorageService storageService;

    public ShareService(FileShareRepository shareRepository, StorageService storageService) {
        this.shareRepository = shareRepository;
        this.storageService = storageService;
    }

    @Transactional
    public ShareDto create(UserAccount owner, CreateShareRequest request) {
        StoredFile file = storageService.requireOwnedFile(owner, request.getFileId());
        FileShare share = new FileShare();
        share.setFile(file);
        share.setOwner(owner);
        share.setShareToken(UUID.randomUUID().toString().replace("-", ""));
        share.setExtractionCode(request.getExtractionCode().trim());
        share.setExpireTime(request.getExpireTime());
        return ShareDto.from(shareRepository.save(share));
    }

    @Transactional
    public void cancel(UserAccount owner, Long shareId) {
        FileShare share = shareRepository.findById(shareId)
                .orElseThrow(() -> BusinessException.notFound("分享不存在"));
        if (!share.getOwner().getId().equals(owner.getId())) {
            throw BusinessException.forbidden("无权取消该分享");
        }
        share.setActive(false);
        shareRepository.save(share);
    }

    @Transactional(readOnly = true)
    public List<ShareDto> list(UserAccount owner) {
        return shareRepository.findByOwnerOrderByCreatedAtDesc(owner)
                .stream()
                .map(ShareDto::from)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public FileShare requireDownloadableShare(String token, String code) {
        FileShare share = shareRepository.findByShareToken(token)
                .orElseThrow(() -> BusinessException.notFound("分享不存在"));
        if (!share.isActive()) {
            throw BusinessException.gone("分享已取消");
        }
        if (share.getExpireTime().isBefore(LocalDateTime.now())) {
            throw BusinessException.gone("分享已过期");
        }
        if (!share.getExtractionCode().equals(code)) {
            throw BusinessException.forbidden("提取码错误");
        }
        if (share.getFile().isDeleted()) {
            throw BusinessException.gone("分享文件已删除");
        }
        return share;
    }
}
