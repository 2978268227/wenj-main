package com.example.cloudfile.storage;

import com.example.cloudfile.common.ApiResponse;
import com.example.cloudfile.user.TokenService;
import com.example.cloudfile.user.UserAccount;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import javax.validation.Valid;
import java.nio.charset.StandardCharsets;

@RestController
@RequestMapping("/api/files")
public class FileController {
    private final StorageService storageService;
    private final TokenService tokenService;

    public FileController(StorageService storageService, TokenService tokenService) {
        this.storageService = storageService;
        this.tokenService = tokenService;
    }

    @PostMapping("/upload")
    public ApiResponse<FileDto> upload(
            @RequestHeader("Authorization") String authorization,
            @RequestParam(value = "folderId", required = false) Long folderId,
            @RequestParam("file") MultipartFile file
    ) {
        UserAccount user = tokenService.requireUser(authorization);
        return ApiResponse.success(storageService.store(user, folderId, file));
    }

    @GetMapping
    public ApiResponse<FileListDto> list(
            @RequestHeader("Authorization") String authorization,
            @RequestParam(value = "folderId", required = false) Long folderId
    ) {
        UserAccount user = tokenService.requireUser(authorization);
        return ApiResponse.success(storageService.list(user, folderId));
    }

    @GetMapping("/{id}/download")
    public ResponseEntity<Resource> download(
            @RequestHeader("Authorization") String authorization,
            @PathVariable("id") Long id
    ) {
        UserAccount user = tokenService.requireUser(authorization);
        StoredFile file = storageService.requireOwnedFile(user, id);
        return fileResponse(file);
    }

    @PutMapping("/{id}/rename")
    public ApiResponse<FileDto> rename(
            @RequestHeader("Authorization") String authorization,
            @PathVariable("id") Long id,
            @Valid @RequestBody RenameRequest request
    ) {
        UserAccount user = tokenService.requireUser(authorization);
        return ApiResponse.success(storageService.rename(user, id, request));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(
            @RequestHeader("Authorization") String authorization,
            @PathVariable("id") Long id
    ) {
        UserAccount user = tokenService.requireUser(authorization);
        storageService.delete(user, id);
        return ApiResponse.success("删除成功", null);
    }

    public ResponseEntity<Resource> fileResponse(StoredFile file) {
        Resource resource = storageService.toResource(file);
        ContentDisposition disposition = ContentDisposition.attachment()
                .filename(file.getOriginalName(), StandardCharsets.UTF_8)
                .build();
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .body(resource);
    }
}
