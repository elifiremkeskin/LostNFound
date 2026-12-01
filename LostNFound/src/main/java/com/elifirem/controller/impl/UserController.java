package com.elifirem.controller.impl;

import com.elifirem.controller.IUserController;
import com.elifirem.dto.request.CreateUserRequest;
import com.elifirem.dto.request.UpdateProfileRequest;
import com.elifirem.dto.request.UpdateUserRequest;
import com.elifirem.dto.response.UserResponse;
import com.elifirem.entity.User;
import com.elifirem.entity.enums.ERole;
import com.elifirem.exception.BusinessException;
import com.elifirem.service.IUserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController implements IUserController {

    private final IUserService userService;

    @PostMapping
    @Override
    public ResponseEntity<UserResponse> createUser(
            @Valid @RequestBody CreateUserRequest request,
            @AuthenticationPrincipal User currentUser
    ) {
        return new ResponseEntity<>(userService.createUser(request, currentUser), HttpStatus.CREATED);
    }

    @GetMapping
    @Override
    public ResponseEntity<List<UserResponse>> getAllUsers(
            @AuthenticationPrincipal User currentUser
    ) {
        if (currentUser.getRole() == ERole.USER) {
            throw new BusinessException("Kullanıcı listesini görüntüleme yetkiniz yok.");
        }
        return ResponseEntity.ok(userService.getAllUsers());
    }

    @PutMapping("/me")
    @Override
    public ResponseEntity<UserResponse> updateOwnProfile(
            @Valid @RequestBody UpdateProfileRequest request,
            @AuthenticationPrincipal User currentUser
    ) {
        return ResponseEntity.ok(userService.updateOwnProfile(request, currentUser));
    }

    @PutMapping("/{id}")
    @Override
    public ResponseEntity<UserResponse> updateUser(
            @PathVariable Long id,
            @Valid @RequestBody UpdateUserRequest request,
            @AuthenticationPrincipal User currentUser
    ) {
        return ResponseEntity.ok(userService.updateUser(id, request, currentUser));
    }

    @DeleteMapping("/{id}")
    @Override
    public ResponseEntity<Void> deleteUser(
            @PathVariable Long id,
            @AuthenticationPrincipal User currentUser
    ) {
        userService.deleteUser(id, currentUser);
        return ResponseEntity.noContent().build();
    }
}
