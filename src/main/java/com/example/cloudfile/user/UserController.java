package com.example.cloudfile.user;

import com.example.cloudfile.common.ApiResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;

@RestController
@RequestMapping("/api/users")
public class UserController {
    private final UserService userService;
    private final TokenService tokenService;

    public UserController(UserService userService, TokenService tokenService) {
        this.userService = userService;
        this.tokenService = tokenService;
    }

    @PostMapping("/register")
    public ApiResponse<UserDto> register(@Valid @RequestBody RegisterRequest request) {
        return ApiResponse.success(userService.register(request));
    }

    @PostMapping("/login")
    public ApiResponse<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        UserAccount user = userService.login(request);
        return ApiResponse.success(new LoginResponse(tokenService.issue(user), UserDto.from(user)));
    }

    @GetMapping("/me")
    public ApiResponse<UserDto> me(@RequestHeader("Authorization") String authorization) {
        return ApiResponse.success(UserDto.from(tokenService.requireUser(authorization)));
    }

    @PutMapping("/me")
    public ApiResponse<UserDto> updateProfile(
            @RequestHeader("Authorization") String authorization,
            @Valid @RequestBody UpdateProfileRequest request
    ) {
        UserAccount user = tokenService.requireUser(authorization);
        return ApiResponse.success(userService.updateProfile(user, request));
    }
}
