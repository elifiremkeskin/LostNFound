package com.elifirem.controller;

import com.elifirem.dto.request.CreateUserRequest;
import com.elifirem.dto.request.UpdateProfileRequest;
import com.elifirem.dto.request.UpdateUserRequest;
import com.elifirem.dto.response.UserResponse;
import com.elifirem.entity.User;
import org.springframework.http.ResponseEntity;

import java.util.List;

public interface IUserController {
    ResponseEntity<UserResponse> createUser(CreateUserRequest request, User currentUser);
    ResponseEntity<List<UserResponse>> getAllUsers(User currentUser);
    ResponseEntity<UserResponse> updateOwnProfile(UpdateProfileRequest request, User currentUser);
    ResponseEntity<UserResponse> updateUser(Long id, UpdateUserRequest request, User currentUser);
    ResponseEntity<Void> deleteUser(Long id, User currentUser);
}