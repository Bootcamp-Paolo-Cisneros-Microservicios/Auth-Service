package com.bootcamp.auth_service.service.interfaces;

import com.bootcamp.auth_service.dto.request.LoginRequest;
import com.bootcamp.auth_service.dto.request.RegisterRequest;
import com.bootcamp.auth_service.dto.response.TokenResponse;
import com.bootcamp.auth_service.dto.response.UserResponse;
import io.reactivex.rxjava3.core.Single;

public interface AuthService {

    Single<UserResponse> register(RegisterRequest registerRequest);

    Single<TokenResponse> login(LoginRequest loginRequest);
}
