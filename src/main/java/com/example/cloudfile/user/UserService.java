package com.example.cloudfile.user;

import com.example.cloudfile.common.BusinessException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
public class UserService {
    private final UserRepository userRepository;
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    public UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Transactional
    public UserDto register(RegisterRequest request) {
        String username = request.getUsername().trim();
        if (userRepository.existsByUsername(username)) {
            throw BusinessException.badRequest("账号已存在");
        }
        UserAccount user = new UserAccount();
        user.setUsername(username);
        user.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        user.setNickname(StringUtils.hasText(request.getNickname()) ? request.getNickname().trim() : username);
        user.setRole(request.getRole() == null ? UserRole.USER : request.getRole());
        return UserDto.from(userRepository.save(user));
    }

    public UserAccount login(LoginRequest request) {
        UserAccount user = userRepository.findByUsername(request.getUsername().trim())
                .orElseThrow(() -> BusinessException.unauthorized("账号密码错误"));
        if (!passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            throw BusinessException.unauthorized("账号密码错误");
        }
        return user;
    }

    @Transactional
    public UserDto updateProfile(UserAccount user, UpdateProfileRequest request) {
        user.setNickname(request.getNickname().trim());
        return UserDto.from(userRepository.save(user));
    }
}
