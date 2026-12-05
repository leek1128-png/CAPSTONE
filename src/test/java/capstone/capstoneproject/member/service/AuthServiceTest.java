package capstone.capstoneproject.member.service;

import capstone.capstoneproject.member.dto.AuthDtos;
import capstone.capstoneproject.member.entity.Member;
import capstone.capstoneproject.member.repository.MemberRepository;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {
    @Mock MemberRepository memberRepository;
    @Mock PasswordEncoder passwordEncoder;
    @Mock TokenService tokenService;
    private AuthService service;

    @BeforeEach
    void setUp() {
        service = new AuthService(memberRepository, passwordEncoder, tokenService);
        lenient().when(memberRepository.save(any(Member.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        lenient().when(passwordEncoder.encode("password")).thenReturn("hashed");
        lenient().when(tokenService.accessToken(any())).thenReturn("access");
        lenient().when(tokenService.createRefreshToken(any())).thenReturn("refresh");
        lenient().when(tokenService.accessTokenTtlSeconds()).thenReturn(900L);
    }

    @Test
    void signupNormalizesEmailAndDeduplicatesAllergies() {
        when(memberRepository.findByEmail("user@example.com")).thenReturn(Optional.empty());

        AuthDtos.TokenResponse response = service.signup(new AuthDtos.SignupRequest(
                " User@Example.COM ", "password", "tester", List.of(" 우유 ", "우유", "대두")));

        assertThat(response.accessToken()).isEqualTo("access");
        var captor = org.mockito.ArgumentCaptor.forClass(Member.class);
        verify(memberRepository).save(captor.capture());
        Member saved = captor.getValue();
        assertThat(saved.getEmail()).isEqualTo("user@example.com");
        assertThat(saved.getPasswordHash()).isEqualTo("hashed");
        assertThat(saved.allergyValues()).containsExactly("우유", "대두");
    }

    @Test
    void rejectsDuplicateEmail() {
        when(memberRepository.findByEmail("user@example.com"))
                .thenReturn(Optional.of(new Member("user@example.com", "tester")));

        assertThatThrownBy(() -> service.signup(new AuthDtos.SignupRequest(
                "USER@example.com", "password", "tester", List.of())))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("이미 가입된 이메일입니다.");
        verify(memberRepository, never()).save(any());
    }

    @Test
    void rejectsWrongPassword() {
        Member member = new Member("user@example.com", "tester", "hashed");
        when(memberRepository.findByEmail("user@example.com")).thenReturn(Optional.of(member));
        when(passwordEncoder.matches("wrong", "hashed")).thenReturn(false);

        assertThatThrownBy(() -> service.login(new AuthDtos.LoginRequest("user@example.com", "wrong")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("이메일 또는 비밀번호가 올바르지 않습니다.");
    }
}
