package com.bootcamp.auth_service.mapper;

import com.bootcamp.auth_service.dto.response.UserResponse;
import com.bootcamp.auth_service.model.document.User;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface UserMapper {

    UserResponse toUserResponse(User user);
}
