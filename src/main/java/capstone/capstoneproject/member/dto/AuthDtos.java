package capstone.capstoneproject.member.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;

public final class AuthDtos {
    private AuthDtos() {}

    public record SignupRequest(
            @NotBlank @Email String email,
            @NotBlank @Size(min = 6, max = 100) String password,
            @NotBlank @Size(max = 50) String nickname,
            List<String> allergies
    ) {}

    public record LoginRequest(@NotBlank @Email String email, @NotBlank String password) {}

    public record RefreshRequest(@NotBlank String refreshToken) {}

    public record TokenResponse(String accessToken, String refreshToken, long expiresInSeconds) {}

    public record MemberResponse(Long id, String email, String nickname, List<String> allergies) {}

    public record ProfileUpdateRequest(@NotBlank @Size(max = 50) String nickname, List<String> allergies) {}
}
