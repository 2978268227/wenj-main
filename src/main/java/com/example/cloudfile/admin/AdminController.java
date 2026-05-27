package com.example.cloudfile.admin;

import com.example.cloudfile.common.ApiResponse;
import com.example.cloudfile.storage.FileDto;
import com.example.cloudfile.storage.StorageService;
import com.example.cloudfile.user.TokenService;
import com.example.cloudfile.user.UserDto;
import com.example.cloudfile.user.UserRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/admin")
public class AdminController {
    private final TokenService tokenService;
    private final UserRepository userRepository;
    private final StorageService storageService;

    public AdminController(TokenService tokenService, UserRepository userRepository, StorageService storageService) {
        this.tokenService = tokenService;
        this.userRepository = userRepository;
        this.storageService = storageService;
    }

    @GetMapping("/users")
    public ApiResponse<List<UserDto>> users(@RequestHeader("Authorization") String authorization) {
        tokenService.requireAdmin(authorization);
        List<UserDto> users = userRepository.findAll().stream()
                .map(UserDto::from)
                .collect(Collectors.toList());
        return ApiResponse.success(users);
    }

    @GetMapping("/files")
    public ApiResponse<List<FileDto>> files(@RequestHeader("Authorization") String authorization) {
        tokenService.requireAdmin(authorization);
        return ApiResponse.success(storageService.listAllActiveFiles());
    }

    @GetMapping("/storage")
    public ApiResponse<Map<String, Object>> storage(@RequestHeader("Authorization") String authorization) {
        tokenService.requireAdmin(authorization);
        Map<String, Object> data = new LinkedHashMap<String, Object>();
        data.put("totalFileCount", storageService.totalFileCount());
        data.put("totalUsedBytes", storageService.totalUsedBytes());
        return ApiResponse.success(data);
    }
}
