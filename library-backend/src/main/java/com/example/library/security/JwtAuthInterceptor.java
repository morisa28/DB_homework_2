package com.example.library.security;

import com.example.library.entity.UserAccount;
import com.example.library.exception.BusinessException;
import com.example.library.mapper.UserAccountMapper;
import com.example.library.utils.JwtUtils;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
@RequiredArgsConstructor
public class JwtAuthInterceptor implements HandlerInterceptor {
    private final JwtUtils jwtUtils;
    private final UserAccountMapper userAccountMapper;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }

        String authorization = request.getHeader("Authorization");
        if (authorization == null || !authorization.startsWith("Bearer ")) {
            throw new BusinessException(401, "请先登录");
        }

        LoginUser loginUser = jwtUtils.parseToken(authorization.substring(7));
        UserAccount account = userAccountMapper.selectById(loginUser.getId());
        if (account == null || !Integer.valueOf(1).equals(account.getStatus())) {
            throw new BusinessException(401, "登录已失效，请重新登录");
        }
        Integer currentVersion = account.getSessionVersion() == null ? 0 : account.getSessionVersion();
        if (!currentVersion.equals(loginUser.getSessionVersion())) {
            throw new BusinessException(401, "登录已失效，请重新登录");
        }

        LoginUser current = new LoginUser(
                account.getId(),
                account.getUsername(),
                account.getRealName(),
                account.getRole(),
                account.getReaderId(),
                currentVersion
        );
        UserContext.set(current);

        if (handler instanceof HandlerMethod method) {
            boolean requireAdmin = method.hasMethodAnnotation(RequireAdmin.class)
                    || method.getBeanType().isAnnotationPresent(RequireAdmin.class);
            if (requireAdmin && !Integer.valueOf(1).equals(current.getRole())) {
                throw new BusinessException(403, "无管理员权限");
            }
        }
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        UserContext.clear();
    }
}
