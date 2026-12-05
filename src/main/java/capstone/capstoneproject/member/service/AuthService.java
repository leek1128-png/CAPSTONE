package capstone.capstoneproject.member.service;

import capstone.capstoneproject.member.dto.AuthDtos;
import capstone.capstoneproject.member.entity.Member;
import capstone.capstoneproject.member.repository.MemberRepository;
import java.util.Locale;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {
    private final MemberRepository memberRepository;
    private final PasswordEncoder passwordEncoder;
    private final TokenService tokenService;

    public AuthService(MemberRepository memberRepository, PasswordEncoder passwordEncoder, TokenService tokenService) {
        this.memberRepository = memberRepository;
        this.passwordEncoder = passwordEncoder;
        this.tokenService = tokenService;
    }

    @Transactional
    public AuthDtos.TokenResponse signup(AuthDtos.SignupRequest request) {
        String email = normalizeEmail(request.email());
        if (memberRepository.findByEmail(email).isPresent()) {
            throw new IllegalArgumentException("이미 가입된 이메일입니다.");
        }
        Member member = new Member(email, request.nickname().trim(), passwordEncoder.encode(request.password()));
        member.replaceAllergies(request.allergies());
        memberRepository.save(member);
        return issue(member);
    }

    @Transactional(readOnly = true)
    public AuthDtos.TokenResponse login(AuthDtos.LoginRequest request) {
        Member member = memberRepository.findByEmail(normalizeEmail(request.email()))
                .orElseThrow(() -> new IllegalArgumentException("이메일 또는 비밀번호가 올바르지 않습니다."));
        if (member.getPasswordHash() == null || !passwordEncoder.matches(request.password(), member.getPasswordHash())) {
            throw new IllegalArgumentException("이메일 또는 비밀번호가 올바르지 않습니다.");
        }
        return issue(member);
    }

    @Transactional(readOnly = true)
    public AuthDtos.MemberResponse profile(Long memberId) {
        return toResponse(find(memberId));
    }

    @Transactional
    public AuthDtos.MemberResponse update(Long memberId, AuthDtos.ProfileUpdateRequest request) {
        Member member = find(memberId);
        member.changeNickname(request.nickname().trim());
        member.replaceAllergies(request.allergies());
        return toResponse(member);
    }

    private AuthDtos.TokenResponse issue(Member member) {
        return new AuthDtos.TokenResponse(tokenService.accessToken(member), tokenService.createRefreshToken(member),
                tokenService.accessTokenTtlSeconds());
    }

    public Member find(Long id) {
        return memberRepository.findById(id).orElseThrow(() -> new IllegalArgumentException("회원을 찾을 수 없습니다."));
    }

    public AuthDtos.MemberResponse toResponse(Member member) {
        return new AuthDtos.MemberResponse(member.getId(), member.getEmail(), member.getNickname(), member.allergyValues());
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
