package capstone.capstoneproject.member.service;

import capstone.capstoneproject.member.config.JwtProperties;
import capstone.capstoneproject.member.entity.Member;
import capstone.capstoneproject.member.entity.RefreshToken;
import capstone.capstoneproject.member.repository.RefreshTokenRepository;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtEncoder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TokenServiceTest {
    @Mock JwtEncoder jwtEncoder;
    @Mock RefreshTokenRepository refreshTokenRepository;

    @Test
    void createsHashedRefreshTokenAndRotatesIt() {
        Member member = new Member("user@example.com", "tester");
        TokenService service = new TokenService(jwtEncoder,
                new JwtProperties("secret", Duration.ofMinutes(15), Duration.ofDays(30)),
                refreshTokenRepository);

        String raw = service.createRefreshToken(member);
        var captor = org.mockito.ArgumentCaptor.forClass(RefreshToken.class);
        verify(refreshTokenRepository).save(captor.capture());
        assertThat(raw).contains(".");
        assertThat(captor.getValue().getTokenHash()).hasSize(64).doesNotContain(raw);

        when(refreshTokenRepository.findByTokenHash(any())).thenReturn(Optional.of(captor.getValue()));
        assertThat(service.rotate(raw)).isSameAs(member);
        assertThat(captor.getValue().isUsable(Instant.now())).isFalse();
    }

    @Test
    void rejectsUnknownRefreshToken() {
        when(refreshTokenRepository.findByTokenHash(any())).thenReturn(Optional.empty());
        TokenService service = new TokenService(jwtEncoder,
                new JwtProperties("secret", Duration.ofMinutes(15), Duration.ofDays(30)),
                refreshTokenRepository);

        assertThatThrownBy(() -> service.rotate("missing"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("유효하지 않은 refresh token");
    }
}
