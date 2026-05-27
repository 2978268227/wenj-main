package com.example.cloudfile.user;

import com.example.cloudfile.common.BusinessException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class TokenService {
    private final Map<String, Long> tokens = new ConcurrentHashMap<String, Long>();
    private final UserRepository userRepository;

    public TokenService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public String issue(UserAccount user) {
        String token = UUID.randomUUID().toString().replace("-", "");
        tokens.put(token, user.getId());
        return token;
    }

    public UserAccount requireUser(String authorization) {
        String token = parseBearerToken(authorization);
        Long userId = tokens.get(token);
        if (userId == null) {
            throw BusinessException.unauthorized("请先登录");
        }
        return userRepository.findById(userId)
                .orElseThrow(() -> new BusinessException(HttpStatus.UNAUTHORIZED, "登录已失效"));
    }

    public UserAccount requireAdmin(String authorization) {
        UserAccount user = requireUser(authorization);
        if (user.getRole() != UserRole.ADMIN) {
            throw BusinessException.forbidden("无权访问管理员功能");
        }
        return user;
    }

    private String parseBearerToken(String authorization) {
        if (!StringUtils.hasText(authorization) || !authorization.startsWith("Bearer ")) {
            throw BusinessException.unauthorized("请先登录");
        }
        return authorization.substring("Bearer ".length()).trim();
    }
}
