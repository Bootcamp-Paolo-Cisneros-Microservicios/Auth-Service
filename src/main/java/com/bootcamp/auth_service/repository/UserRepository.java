package com.bootcamp.auth_service.repository;

import com.bootcamp.auth_service.model.document.User;
import io.reactivex.rxjava3.core.Maybe;
import io.reactivex.rxjava3.core.Single;
import org.springframework.data.repository.reactive.RxJava3CrudRepository;

public interface UserRepository extends RxJava3CrudRepository<User, String> {
    Maybe<User> findByUsername(String username);
    Single<Boolean> existsByUsername(String username);
}
