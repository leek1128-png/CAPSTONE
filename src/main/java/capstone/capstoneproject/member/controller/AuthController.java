package capstone.capstoneproject.member.controller;

import capstone.capstoneproject.member.dto.AuthDtos;
import capstone.capstoneproject.member.service.AuthService;
import capstone.capstoneproject.member.service.TokenService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final AuthService authService;
    private final TokenService tokenService;

    public AuthController(AuthService authService, TokenService tokenService) {
        this.authService = authService;
        this.tokenService = tokenService;
    }

    @PostMapping("/signup")
    @ResponseStatus(HttpStatus.CREATED)
    public AuthDtos.TokenResponse signup(@Valid @RequestBody AuthDtos.SignupRequest request) {
        return authService.signup(request);
    }

    @PostMapping("/login")
    public AuthDtos.TokenResponse login(@Valid @RequestBody AuthDtos.LoginRequest request) {
        return authService.login(request);
    }

    @PostMapping("/refresh")
    public AuthDtos.TokenResponse refresh(@Valid @RequestBody AuthDtos.RefreshRequest request) {
        var member = tokenService.rotate(request.refreshToken());
        return new AuthDtos.TokenResponse(tokenService.accessToken(member), tokenService.createRefreshToken(member),
                tokenService.accessTokenTtlSeconds());
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(@Valid @RequestBody AuthDtos.RefreshRequest request) {
        tokenService.revoke(request.refreshToken());
    }

    @GetMapping("/me")
    public AuthDtos.MemberResponse me(Authentication authentication) {
        return authService.profile(Long.valueOf(authentication.getName()));
    }

    @PatchMapping("/me")
    public AuthDtos.MemberResponse update(Authentication authentication,
                                          @Valid @RequestBody AuthDtos.ProfileUpdateRequest request) {
        return authService.update(Long.valueOf(authentication.getName()), request);
    }
}
