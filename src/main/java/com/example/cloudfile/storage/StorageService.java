package com.example.cloudfile.storage;

import com.example.cloudfile.common.BusinessException;
import com.example.cloudfile.user.UserAccount;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class StorageService {
    private final FolderRepository folderRepository;
    private final StoredFileRepository fileRepository;
    private final Path uploadRoot;

    public StorageService(
            FolderRepository folderRepository,
            StoredFileRepository fileRepository,
            @Value("${file.upload-path}") String uploadPath
    ) {
        this.folderRepository = folderRepository;
        this.fileRepository = fileRepository;
        this.uploadRoot = Paths.get(uploadPath).toAbsolutePath().normalize();
    }

    @Transactional
    public FolderDto createFolder(UserAccount owner, FolderRequest request) {
        Folder folder = new Folder();
        folder.setName(request.getName().trim());
        folder.setOwner(owner);
        folder.setParent(resolveOwnedFolder(owner, request.getParentId()));
        return FolderDto.from(folderRepository.save(folder));
    }

    @Transactional
    public FileDto store(UserAccount owner, Long folderId, MultipartFile multipartFile) {
        if (multipartFile == null || multipartFile.isEmpty()) {
            throw BusinessException.badRequest("上传文件不能为空");
        }
        Folder folder = resolveOwnedFolder(owner, folderId);
        try {
            Files.createDirectories(uploadRoot);
            String originalName = cleanFileName(multipartFile.getOriginalFilename());
            String extension = "";
            int dot = originalName.lastIndexOf('.');
            if (dot >= 0) {
                extension = originalName.substring(dot);
            }
            String savedName = System.currentTimeMillis() + "_" + UUID.randomUUID().toString().replace("-", "") + extension;
            Path target = uploadRoot.resolve(savedName).normalize();
            multipartFile.transferTo(target.toFile());

            StoredFile file = new StoredFile();
            file.setOriginalName(originalName);
            file.setSavePath(target.toString());
            file.setSizeBytes(multipartFile.getSize());
            file.setContentType(multipartFile.getContentType());
            file.setOwner(owner);
            file.setFolder(folder);
            return FileDto.from(fileRepository.save(file));
        } catch (IOException exception) {
            throw BusinessException.badRequest("上传失败：" + exception.getMessage());
        }
    }

    @Transactional(readOnly = true)
    public FileListDto list(UserAccount owner, Long folderId) {
        Folder folder = resolveOwnedFolder(owner, folderId);
        List<FolderDto> folders = folderRepository.findByOwnerAndParent(owner, folder)
                .stream()
                .map(FolderDto::from)
                .collect(Collectors.toList());
        List<FileDto> files = fileRepository.findByOwnerAndFolderAndDeletedFalse(owner, folder)
                .stream()
                .map(FileDto::from)
                .collect(Collectors.toList());
        return new FileListDto(folders, files);
    }

    @Transactional(readOnly = true)
    public StoredFile requireOwnedFile(UserAccount owner, Long fileId) {
        StoredFile file = requireActiveFile(fileId);
        if (!file.getOwner().getId().equals(owner.getId())) {
            throw BusinessException.forbidden("无权访问该文件");
        }
        return file;
    }

    @Transactional(readOnly = true)
    public StoredFile requireActiveFile(Long fileId) {
        StoredFile file = fileRepository.findById(fileId)
                .orElseThrow(() -> BusinessException.notFound("文件不存在"));
        if (file.isDeleted()) {
            throw BusinessException.notFound("文件不存在或已删除");
        }
        return file;
    }

    public Resource toResource(StoredFile file) {
        FileSystemResource resource = new FileSystemResource(file.getSavePath());
        if (!resource.exists()) {
            throw BusinessException.notFound("实体文件不存在");
        }
        return resource;
    }

    @Transactional
    public FileDto rename(UserAccount owner, Long fileId, RenameRequest request) {
        StoredFile file = requireOwnedFile(owner, fileId);
        file.setOriginalName(request.getName().trim());
        file.setUpdatedAt(LocalDateTime.now());
        return FileDto.from(fileRepository.save(file));
    }

    @Transactional
    public void delete(UserAccount owner, Long fileId) {
        StoredFile file = requireOwnedFile(owner, fileId);
        file.setDeleted(true);
        file.setUpdatedAt(LocalDateTime.now());
        fileRepository.save(file);
    }

    @Transactional(readOnly = true)
    public List<FileDto> listAllActiveFiles() {
        return fileRepository.findByDeletedFalse().stream()
                .map(FileDto::from)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public long totalUsedBytes() {
        return fileRepository.sumActiveFileSize();
    }

    @Transactional(readOnly = true)
    public long totalFileCount() {
        return fileRepository.countByDeletedFalse();
    }

    private Folder resolveOwnedFolder(UserAccount owner, Long folderId) {
        if (folderId == null) {
            return null;
        }
        Folder folder = folderRepository.findById(folderId)
                .orElseThrow(() -> BusinessException.notFound("文件夹不存在"));
        if (!folder.getOwner().getId().equals(owner.getId())) {
            throw BusinessException.forbidden("无权访问该文件夹");
        }
        return folder;
    }

    private String cleanFileName(String originalName) {
        String name = StringUtils.hasText(originalName) ? originalName : "未命名文件";
        name = Paths.get(name).getFileName().toString();
        return name.replaceAll("[\\\\/:*?\"<>|]", "_");
    }
}
