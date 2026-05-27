package com.example.cloudfile.storage;

import com.example.cloudfile.common.ApiResponse;
import com.example.cloudfile.user.TokenService;
import com.example.cloudfile.user.UserAccount;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;

@RestController
@RequestMapping("/api/folders")
public class FolderController {
    private final StorageService storageService;
    private final TokenService tokenService;

    public FolderController(StorageService storageService, TokenService tokenService) {
        this.storageService = storageService;
        this.tokenService = tokenService;
    }

    @PostMapping
    public ApiResponse<FolderDto> create(
            @RequestHeader("Authorization") String authorization,
            @Valid @RequestBody FolderRequest request
    ) {
        UserAccount user = tokenService.requireUser(authorization);
        return ApiResponse.success(storageService.createFolder(user, request));
    }
}
