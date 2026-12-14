package com.bootcamp.auth_service.service.impl;

import com.bootcamp.auth_service.dto.request.LoginRequest;
import com.bootcamp.auth_service.dto.request.RegisterRequest;
import com.bootcamp.auth_service.dto.response.TokenResponse;
import com.bootcamp.auth_service.dto.response.UserResponse;
import com.bootcamp.auth_service.exception.custom.BusinessLogicException;
import com.bootcamp.auth_service.exception.custom.InvalidCredentialsException;
import com.bootcamp.auth_service.mapper.UserMapper;
import com.bootcamp.auth_service.model.enums.Role;
import com.bootcamp.auth_service.model.document.User;
import com.bootcamp.auth_service.repository.UserRepository;
import com.bootcamp.auth_service.security.JwtService;
import io.reactivex.rxjava3.core.Maybe;
import io.reactivex.rxjava3.core.Single;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceImplTest {

    private static final String USERNAME = "alice";
    private static final String RAW_PASSWORD = "raw-password-123";
    private static final String HASHED_PASSWORD = "$2a$10$fakeHashForTestsOnly";

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    @Spy
    private UserMapper userMapper = Mappers.getMapper(UserMapper.class);

    @InjectMocks
    private AuthServiceImpl authService;

    @Captor
    private ArgumentCaptor<User> userCaptor;

    @Test
    void register_whenUsernameAlreadyExists_returnsBusinessLogicException() {
        when(userRepository.existsByUsername(USERNAME)).thenReturn(Single.just(true));

        authService.register(new RegisterRequest(USERNAME, RAW_PASSWORD))
                .test()
                .awaitDone(5, TimeUnit.SECONDS)
                .assertError(BusinessLogicException.class)
                .assertError(error -> "Username already exists".equals(error.getMessage()));

        verify(userRepository, never()).save(any(User.class));
        verifyNoInteractions(passwordEncoder);
    }

    @Test
    void register_whenUsernameIsFree_savesCustomerWithEncodedPassword() {
        when(userRepository.existsByUsername(USERNAME)).thenReturn(Single.just(false));
        when(passwordEncoder.encode(RAW_PASSWORD)).thenReturn(HASHED_PASSWORD);
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> {
            User toSave = invocation.getArgument(0);
            return Single.just(User.builder()
                    .id("user-1")
                    .username(toSave.getUsername())
                    .password(toSave.getPassword())
                    .role(toSave.getRole())
                    .build());
        });

        authService.register(new RegisterRequest(USERNAME, RAW_PASSWORD))
                .test()
                .awaitDone(5, TimeUnit.SECONDS)
                .assertNoErrors()
                .assertComplete()
                .assertValue(new UserResponse("user-1", USERNAME, Role.CUSTOMER));

        verify(userRepository).save(userCaptor.capture());
        User saved = userCaptor.getValue();
        assertThat(saved.getUsername()).isEqualTo(USERNAME);
        assertThat(saved.getRole()).isEqualTo(Role.CUSTOMER);
        assertThat(saved.getPassword())
                .isEqualTo(HASHED_PASSWORD)
                .isNotEqualTo(RAW_PASSWORD);
    }

    @Test
    void login_whenUserDoesNotExist_returnsInvalidCredentials() {
        when(userRepository.findByUsername(USERNAME)).thenReturn(Maybe.empty());

        authService.login(new LoginRequest(USERNAME, RAW_PASSWORD))
                .test()
                .awaitDone(5, TimeUnit.SECONDS)
                .assertError(InvalidCredentialsException.class)
                .assertNoValues();

        verifyNoInteractions(passwordEncoder, jwtService);
    }

    @Test
    void login_whenPasswordIsWrong_returnsInvalidCredentials() {
        when(userRepository.findByUsername(USERNAME)).thenReturn(Maybe.just(storedUser()));
        when(passwordEncoder.matches("wrong-password", HASHED_PASSWORD)).thenReturn(false);

        authService.login(new LoginRequest(USERNAME, "wrong-password"))
                .test()
                .awaitDone(5, TimeUnit.SECONDS)
                .assertError(InvalidCredentialsException.class)
                .assertNoValues();

        verifyNoInteractions(jwtService);
    }

    @Test
    void login_whenCredentialsAreValid_returnsTokenAndExpiresIn() {
        User user = storedUser();
        when(userRepository.findByUsername(USERNAME)).thenReturn(Maybe.just(user));
        when(passwordEncoder.matches(RAW_PASSWORD, HASHED_PASSWORD)).thenReturn(true);
        when(jwtService.generateToken(user)).thenReturn("fake.jwt.token");
        when(jwtService.getExpiresInSeconds()).thenReturn(3600L);

        authService.login(new LoginRequest(USERNAME, RAW_PASSWORD))
                .test()
                .awaitDone(5, TimeUnit.SECONDS)
                .assertNoErrors()
                .assertComplete()
                .assertValue(new TokenResponse("fake.jwt.token", 3600L));

        verify(passwordEncoder, never()).encode(anyString());
    }

    private User storedUser() {
        return User.builder()
                .id("user-1")
                .username(USERNAME)
                .password(HASHED_PASSWORD)
                .role(Role.CUSTOMER)
                .build();
    }
}
