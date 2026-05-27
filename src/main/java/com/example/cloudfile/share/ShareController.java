package com.example.cloudfile.share;

import com.example.cloudfile.common.ApiResponse;
import com.example.cloudfile.storage.FileController;
import com.example.cloudfile.user.TokenService;
import com.example.cloudfile.user.UserAccount;
import org.springframework.core.io.Resource;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;
import java.util.List;

@RestController
public class ShareController {
    private final ShareService shareService;
    private final TokenService tokenService;
    private final FileController fileController;

    public ShareController(ShareService shareService, TokenService tokenService, FileController fileController) {
        this.shareService = shareService;
        this.tokenService = tokenService;
        this.fileController = fileController;
    }

    @PostMapping("/api/shares")
    public ApiResponse<ShareDto> create(
            @RequestHeader("Authorization") String authorization,
            @Valid @RequestBody CreateShareRequest request
    ) {
        UserAccount user = tokenService.requireUser(authorization);
        return ApiResponse.success(shareService.create(user, request));
    }

    @GetMapping("/api/shares")
    public ApiResponse<List<ShareDto>> list(@RequestHeader("Authorization") String authorization) {
        UserAccount user = tokenService.requireUser(authorization);
        return ApiResponse.success(shareService.list(user));
    }

    @DeleteMapping("/api/shares/{id}")
    public ApiResponse<Void> cancel(
            @RequestHeader("Authorization") String authorization,
            @PathVariable("id") Long id
    ) {
        UserAccount user = tokenService.requireUser(authorization);
        shareService.cancel(user, id);
        return ApiResponse.success("取消分享成功", null);
    }

    @GetMapping("/api/public/shares/{token}/download")
    public ResponseEntity<Resource> download(
            @PathVariable("token") String token,
            @RequestParam("code") String code
    ) {
        FileShare share = shareService.requireDownloadableShare(token, code);
        return fileController.fileResponse(share.getFile());
    }
}
