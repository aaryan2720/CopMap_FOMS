package com.copmap.foms.iam.internal;

import com.copmap.foms.iam.Role;
import com.copmap.foms.shared.exception.ResourceNotFoundException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/auth")
class AuthController {

    private final UserRepository userRepository;
    private final JwtService jwtService;

    AuthController(UserRepository userRepository, JwtService jwtService) {
        this.userRepository = userRepository;
        this.jwtService = jwtService;
    }

    @PostMapping("/token")
    TokenResponse issueToken(@Valid @RequestBody TokenRequest request) {
        UserEntity user = userRepository.findByEmailAndActiveTrue(request.email())
                .orElseThrow(() -> new ResourceNotFoundException("Active user not found for email: " + request.email()));

        String token = jwtService.generateToken(user);
        return new TokenResponse(
                token,
                "Bearer",
                user.getId(),
                user.getEmail(),
                user.getFullName(),
                user.getRole(),
                user.getPrimaryZoneId()
        );
    }

    record TokenRequest(@NotBlank @Email String email) {}

    record TokenResponse(
            String accessToken,
            String tokenType,
            UUID userId,
            String email,
            String fullName,
            Role role,
            UUID primaryZoneId
    ) {}
}
