package capstone.capstoneproject.member.config;

import capstone.capstoneproject.member.entity.Member;
import capstone.capstoneproject.member.service.GoogleAccountService;
import capstone.capstoneproject.member.service.TokenService;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

@Component
public class GoogleOAuthSuccessHandler implements AuthenticationSuccessHandler {
    private final GoogleAccountService accountService;
    private final TokenService tokenService;
    private final GoogleOAuthConfig properties;

    public GoogleOAuthSuccessHandler(GoogleAccountService accountService, TokenService tokenService,
                                     GoogleOAuthConfig properties) {
        this.accountService = accountService;
        this.tokenService = tokenService;
        this.properties = properties;
    }

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response,
                                        Authentication authentication) throws IOException, ServletException {
        OAuth2User user = (OAuth2User) authentication.getPrincipal();
        String email = user.getAttribute("email");
        String subject = user.getAttribute("sub");
        String nickname = user.getAttribute("name");
        if (email == null || subject == null) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Google 계정 이메일을 확인할 수 없습니다.");
            return;
        }
        Member member = accountService.linkOrCreate(subject, email, nickname);
        String access = URLEncoder.encode(tokenService.accessToken(member), StandardCharsets.UTF_8);
        String refresh = URLEncoder.encode(tokenService.createRefreshToken(member), StandardCharsets.UTF_8);
        response.sendRedirect(properties.getSuccessRedirect() + "?accessToken=" + access + "&refreshToken=" + refresh);
    }
}
