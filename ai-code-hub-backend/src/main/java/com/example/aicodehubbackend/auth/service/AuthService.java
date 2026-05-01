package com.example.aicodehubbackend.auth.service;

import com.example.aicodehubbackend.auth.model.dto.LoginRequest;
import com.example.aicodehubbackend.auth.model.dto.RegisterRequest;
import com.example.aicodehubbackend.auth.model.vo.CurrentUserResponse;
import com.example.aicodehubbackend.auth.model.vo.LoginResponse;

public interface AuthService {

    CurrentUserResponse register(RegisterRequest request);

    LoginResponse login(LoginRequest request);

    CurrentUserResponse currentUser();

    void logout(String token);
}
