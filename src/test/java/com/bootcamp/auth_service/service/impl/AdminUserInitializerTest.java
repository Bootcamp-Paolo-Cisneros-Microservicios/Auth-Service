package com.bootcamp.auth_service.service.impl;

import com.bootcamp.auth_service.config.AdminProperties;
import com.bootcamp.auth_service.model.enums.Role;
import com.bootcamp.auth_service.model.document.User;
import com.bootcamp.auth_service.repository.UserRepository;
import io.reactivex.rxjava3.core.Single;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdminUserInitializerTest {

    private static final String ADMIN_USERNAME = "admin";
    private static final String ADMIN_PASSWORD = "admin-password-for-tests";
    private static final String HASHED_PASSWORD = "$2a$10$fakeAdminHashForTestsOnly";

    private final ApplicationArguments args = new DefaultApplicationArguments();

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Captor
    private ArgumentCaptor<User> userCaptor;

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void run_whenUsernameIsBlank_doesNothing(String username) {
        initializer(username, ADMIN_PASSWORD).run(args);

        verifyNoInteractions(userRepository, passwordEncoder);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void run_whenPasswordIsBlank_doesNothing(String password) {
        initializer(ADMIN_USERNAME, password).run(args);

        verifyNoInteractions(userRepository, passwordEncoder);
    }

    @Test
    void run_whenAdminAlreadyExists_doesNotSave() {
        when(userRepository.existsByUsername(ADMIN_USERNAME)).thenReturn(Single.just(true));

        initializer(ADMIN_USERNAME, ADMIN_PASSWORD).run(args);

        verify(userRepository, never()).save(any(User.class));
        verifyNoInteractions(passwordEncoder);
    }

    @Test
    void run_whenAdminDoesNotExist_savesAdminWithEncodedPassword() {
        when(userRepository.existsByUsername(ADMIN_USERNAME)).thenReturn(Single.just(false));
        when(passwordEncoder.encode(ADMIN_PASSWORD)).thenReturn(HASHED_PASSWORD);
        when(userRepository.save(any(User.class)))
                .thenAnswer(invocation -> Single.just(invocation.getArgument(0)));

        initializer(ADMIN_USERNAME, ADMIN_PASSWORD).run(args);

        verify(userRepository).save(userCaptor.capture());
        User saved = userCaptor.getValue();
        assertThat(saved.getUsername()).isEqualTo(ADMIN_USERNAME);
        assertThat(saved.getRole()).isEqualTo(Role.ADMIN);
        assertThat(saved.getPassword())
                .isEqualTo(HASHED_PASSWORD)
                .isNotEqualTo(ADMIN_PASSWORD);
    }

    private AdminUserInitializer initializer(String username, String password) {
        return new AdminUserInitializer(new AdminProperties(username, password), userRepository, passwordEncoder);
    }
}
