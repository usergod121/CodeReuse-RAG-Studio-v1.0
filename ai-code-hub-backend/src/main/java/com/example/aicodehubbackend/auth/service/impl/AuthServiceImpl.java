package com.example.aicodehubbackend.auth.service.impl;

import com.example.aicodehubbackend.auth.model.dto.LoginRequest;
import com.example.aicodehubbackend.auth.model.dto.RegisterRequest;
import com.example.aicodehubbackend.auth.model.vo.CurrentUserResponse;
import com.example.aicodehubbackend.auth.model.vo.LoginResponse;
import com.example.aicodehubbackend.auth.service.AuthService;
import com.example.aicodehubbackend.common.exception.BusinessException;
import com.example.aicodehubbackend.common.result.ResultCode;
import com.example.aicodehubbackend.common.util.JwtUtils;
import com.example.aicodehubbackend.common.util.PasswordUtils;
import com.example.aicodehubbackend.common.util.UserContext;
import com.example.aicodehubbackend.user.entity.SysUser;
import com.example.aicodehubbackend.user.mapper.SysUserMapper;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
public class AuthServiceImpl implements AuthService {

    private final SysUserMapper sysUserMapper;
    private final PasswordUtils passwordUtils;
    private final JwtUtils jwtUtils;

    public AuthServiceImpl(SysUserMapper sysUserMapper, PasswordUtils passwordUtils, JwtUtils jwtUtils) {
        this.sysUserMapper = sysUserMapper;
        this.passwordUtils = passwordUtils;
        this.jwtUtils = jwtUtils;
    }

    @Override
    public CurrentUserResponse register(RegisterRequest request) {
        validateRegisterRequest(request);

        String username = request.getUsername().trim();
        String email = request.getEmail().trim();
        String password = request.getPassword().trim();
        String nickname = StringUtils.hasText(request.getNickname()) ? request.getNickname().trim() : username;

        if (sysUserMapper.selectByUsername(username) != null) {
            throw new BusinessException(ResultCode.USERNAME_EXISTS);
        }
        if (sysUserMapper.selectByEmail(email) != null) {
            throw new BusinessException(ResultCode.EMAIL_EXISTS);
        }

        SysUser user = new SysUser();
        user.setUsername(username);
        user.setEmail(email);
        user.setNickname(nickname);
        user.setPasswordHash(passwordUtils.encode(password));
        user.setStatus(1);
        sysUserMapper.insert(user);
        return toCurrentUserResponse(user);
    }

    @Override
    public LoginResponse login(LoginRequest request) {
        if (request == null || !StringUtils.hasText(request.getAccount()) || !StringUtils.hasText(request.getPassword())) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "account and password are required");
        }

        String account = request.getAccount().trim();
        String password = request.getPassword().trim();
        SysUser user = sysUserMapper.selectByUsernameOrEmail(account);
        if (user == null) {
            throw new BusinessException(ResultCode.ACCOUNT_OR_PASSWORD_ERROR);
        }
        if (!Integer.valueOf(1).equals(user.getStatus())) {
            throw new BusinessException(ResultCode.USER_DISABLED);
        }
        if (!StringUtils.hasText(user.getPasswordHash()) || !passwordUtils.matches(password, user.getPasswordHash())) {
            throw new BusinessException(ResultCode.ACCOUNT_OR_PASSWORD_ERROR);
        }

        LoginResponse response = new LoginResponse();
        response.setToken(jwtUtils.generateToken(user.getId(), user.getUsername()));
        response.setUser(toCurrentUserResponse(user));
        return response;
    }

    @Override
    public CurrentUserResponse currentUser() {
        Long userId = UserContext.getUserId();
        if (userId == null) {
            throw new BusinessException(ResultCode.UNAUTHORIZED);
        }

        SysUser user = sysUserMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(ResultCode.UNAUTHORIZED, "user not found");
        }
        if (!Integer.valueOf(1).equals(user.getStatus())) {
            throw new BusinessException(ResultCode.USER_DISABLED);
        }
        return toCurrentUserResponse(user);
    }

    @Override
    public void logout(String token) {
        if (!StringUtils.hasText(token)) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "token is required");
        }
        jwtUtils.revokeToken(token);
    }

    private void validateRegisterRequest(RegisterRequest request) {
        if (request == null
                || !StringUtils.hasText(request.getUsername())
                || !StringUtils.hasText(request.getEmail())
                || !StringUtils.hasText(request.getPassword())) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "username, email and password are required");
        }
    }

    private CurrentUserResponse toCurrentUserResponse(SysUser user) {
        CurrentUserResponse response = new CurrentUserResponse();
        response.setId(user.getId());
        response.setUsername(user.getUsername());
        response.setEmail(user.getEmail());
        response.setNickname(user.getNickname());
        return response;
    }
}
