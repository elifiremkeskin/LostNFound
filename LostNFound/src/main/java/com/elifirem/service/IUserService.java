package com.elifirem.service;

import com.elifirem.dto.request.CreateUserRequest;
import com.elifirem.dto.response.UserResponse;
import com.elifirem.entity.User;

import java.util.List;

public interface IUserService {
    UserResponse createUser(CreateUserRequest request, User currentUser);
    List<UserResponse> getAllUsers();
    User getUserEntityByUsername(String username);
    void deleteUser(Long id, User currentUser);
}
