package com.tonybro.taskmanagement.util;

import com.tonybro.taskmanagement.dto.UserDTO;
import com.tonybro.taskmanagement.entity.User;

public class UserMapper {

    public static User toUserEntity(UserDTO.CreateUser createUser){
        User user = new User();

        user.setName(createUser.name());
        user.setEmail(createUser.email());

        return user;
    }

    public static UserDTO.Response toUserResponse(User user) {

        return new UserDTO.Response(
                user.getUser_id(),
                user.getName(),
                user.getEmail(),
                user.getCreatedAt(),
                user.getUpdatedAt(),
                user.getEnabled());
    }
}
