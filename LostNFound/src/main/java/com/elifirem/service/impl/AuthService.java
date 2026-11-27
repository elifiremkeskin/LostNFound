package com.elifirem.service.impl;

import com.elifirem.dto.request.LoginRequest;
import com.elifirem.dto.response.AuthResponse;
import com.elifirem.entity.User;
import com.elifirem.exception.BusinessException;
import com.elifirem.repository.UserRepository;
import com.elifirem.security.JwtService;
import com.elifirem.service.IAuthService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthService implements IAuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    @Override
    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        User user = userRepository.findByUsernameAndIsDeletedFalse(request.username())
                .orElseThrow(() -> new BusinessException("Kullanıcı adı veya şifre hatalı."));

        if (!passwordEncoder.matches(request.password(), user.getPassword())) {
            throw new BusinessException("Kullanıcı adı veya şifre hatalı.");
        }

        String token = jwtService.generateToken(user);
        return AuthResponse.fromEntity(user, token);
    }
}
