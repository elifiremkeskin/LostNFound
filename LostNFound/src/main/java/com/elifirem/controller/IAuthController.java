package com.elifirem.controller;

import com.elifirem.dto.request.LoginRequest;
import com.elifirem.dto.response.AuthResponse;
import org.springframework.http.ResponseEntity;

public interface IAuthController {
    ResponseEntity<AuthResponse> login(LoginRequest request);
}
