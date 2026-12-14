package com.bootcamp.auth_service.service.impl;

import com.bootcamp.auth_service.dto.request.LoginRequest;
import com.bootcamp.auth_service.dto.request.RegisterRequest;
import com.bootcamp.auth_service.dto.response.TokenResponse;
import com.bootcamp.auth_service.dto.response.UserResponse;
import com.bootcamp.auth_service.exception.custom.BusinessLogicException;
import com.bootcamp.auth_service.exception.custom.InvalidCredentialsException;
import com.bootcamp.auth_service.mapper.UserMapper;
import com.bootcamp.auth_service.model.document.User;
import com.bootcamp.auth_service.model.enums.Role;
import com.bootcamp.auth_service.repository.UserRepository;
import com.bootcamp.auth_service.security.JwtService;
import com.bootcamp.auth_service.service.interfaces.AuthService;
import io.reactivex.rxjava3.core.Single;
import io.reactivex.rxjava3.schedulers.Schedulers;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final UserMapper userMapper;

    @Override
    public Single<UserResponse> register(RegisterRequest registerRequest) {
        log.info("Registering user {}", registerRequest.username());
        return userRepository.existsByUsername(registerRequest.username())
                .flatMap(exists -> {
                    if (Boolean.TRUE.equals(exists)) {
                        return Single.error(new BusinessLogicException("Username already exists"));
                    }
                    return saveCustomer(registerRequest);
                })
                .map(userMapper::toUserResponse);
    }

    @Override
    public Single<TokenResponse> login(LoginRequest loginRequest) {
        log.info("Login attempt for user {}", loginRequest.username());
        return userRepository.findByUsername(loginRequest.username())
                .switchIfEmpty(Single.error(new InvalidCredentialsException()))
                .flatMap(user -> checkPassword(user, loginRequest.password()))
                .map(user -> new TokenResponse(jwtService.generateToken(user), jwtService.getExpiresInSeconds()));
    }

    private Single<User> saveCustomer(RegisterRequest registerRequest) {
        return encode(registerRequest.password())
                .map(hash -> User.builder()
                        .username(registerRequest.username())
                        .password(hash)
                        .role(Role.CUSTOMER)
                        .build())
                .flatMap(userRepository::save);
    }

    private Single<User> checkPassword(User user, String rawPassword) {
        return matches(rawPassword, user.getPassword())
                .flatMap(valid -> valid
                        ? Single.just(user)
                        : Single.error(new InvalidCredentialsException()));
    }

    private Single<String> encode(String rawPassword) {
        return Single.fromCallable(() -> passwordEncoder.encode(rawPassword))
                .subscribeOn(Schedulers.computation());
    }

    private Single<Boolean> matches(String rawPassword, String hash) {
        return Single.fromCallable(() -> passwordEncoder.matches(rawPassword, hash))
                .subscribeOn(Schedulers.computation());
    }
}
