package com.rms.restaurant_management_system.user.mapper;

import com.rms.restaurant_management_system.user.dto.UserResponse;
import com.rms.restaurant_management_system.user.model.User;
import org.mapstruct.Mapper;

import java.util.List;

@Mapper(componentModel = "spring")
public interface UserMapper {

    UserResponse toResponse(User user);

    List<UserResponse> toResponseList(List<User> users);
}
