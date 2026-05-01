package com.example.aicodehubbackend.common.interceptor;

import com.example.aicodehubbackend.common.constant.SecurityConstants;
import com.example.aicodehubbackend.common.exception.BusinessException;
import com.example.aicodehubbackend.common.result.ResultCode;
import com.example.aicodehubbackend.common.util.JwtUtils;
import com.example.aicodehubbackend.common.util.UserContext;
import io.jsonwebtoken.JwtException;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

@Component
public class JwtAuthInterceptor implements HandlerInterceptor {

    private final JwtUtils jwtUtils;

    public JwtAuthInterceptor(JwtUtils jwtUtils) {
        this.jwtUtils = jwtUtils;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        String authorization = request.getHeader(SecurityConstants.AUTHORIZATION_HEADER);
        if (authorization == null || !authorization.startsWith(SecurityConstants.TOKEN_PREFIX)) {
            throw new BusinessException(ResultCode.UNAUTHORIZED, "missing or invalid authorization header");
        }

        String token = authorization.substring(SecurityConstants.TOKEN_PREFIX.length());
        try {
            Long userId = jwtUtils.getUserId(token);
            String username = jwtUtils.getUsername(token);
            UserContext.set(new UserContext.LoginUser(userId, username));
            return true;
        } catch (JwtException | IllegalArgumentException exception) {
            throw new BusinessException(ResultCode.UNAUTHORIZED, "invalid or expired token");
        }
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        UserContext.clear();
    }
}
