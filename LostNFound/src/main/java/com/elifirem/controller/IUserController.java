package com.elifirem.controller;

import com.elifirem.dto.request.CreateUserRequest;
import com.elifirem.dto.response.UserResponse;
import com.elifirem.entity.User;
import org.springframework.http.ResponseEntity;

import java.util.List;

public interface IUserController {
    ResponseEntity<UserResponse> createUser(CreateUserRequest request, User currentUser);
    ResponseEntity<List<UserResponse>> getAllUsers(User currentUser);
    ResponseEntity<Void> deleteUser(Long id, User currentUser);
}