package com.elifirem.service;

import com.elifirem.dto.request.CreateUserRequest;
import com.elifirem.dto.request.UpdateProfileRequest;
import com.elifirem.dto.request.UpdateUserRequest;
import com.elifirem.dto.response.UserResponse;
import com.elifirem.entity.User;

import java.util.List;

public interface IUserService {
    UserResponse createUser(CreateUserRequest request, User currentUser);
    List<UserResponse> getAllUsers();
    User getUserEntityByUsername(String username);
    UserResponse updateOwnProfile(UpdateProfileRequest request, User currentUser);
    UserResponse updateUser(Long id, UpdateUserRequest request, User currentUser);
    void deleteUser(Long id, User currentUser);
}
