package com.elifirem.service;

import com.elifirem.dto.request.LoginRequest;
import com.elifirem.dto.response.AuthResponse;

public interface IAuthService {
    AuthResponse login(LoginRequest request);
}
