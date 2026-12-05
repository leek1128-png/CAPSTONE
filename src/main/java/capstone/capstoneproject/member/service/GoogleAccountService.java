package capstone.capstoneproject.member.service;

import capstone.capstoneproject.member.entity.AuthProvider;
import capstone.capstoneproject.member.entity.Member;
import capstone.capstoneproject.member.entity.OAuthIdentity;
import capstone.capstoneproject.member.repository.MemberRepository;
import capstone.capstoneproject.member.repository.OAuthIdentityRepository;
import java.util.Locale;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class GoogleAccountService {
    private final MemberRepository memberRepository;
    private final OAuthIdentityRepository identityRepository;

    public GoogleAccountService(MemberRepository memberRepository, OAuthIdentityRepository identityRepository) {
        this.memberRepository = memberRepository;
        this.identityRepository = identityRepository;
    }

    @Transactional
    public Member linkOrCreate(String subject, String email, String suggestedNickname) {
        return identityRepository.findByProviderAndProviderSubject(AuthProvider.GOOGLE, subject)
                .map(OAuthIdentity::getMember)
                .orElseGet(() -> memberRepository.findByEmail(email.trim().toLowerCase(Locale.ROOT))
                        .map(member -> {
                            identityRepository.save(new OAuthIdentity(member, AuthProvider.GOOGLE, subject));
                            return member;
                        })
                        .orElseGet(() -> {
                            String nickname = suggestedNickname == null || suggestedNickname.isBlank()
                                    ? email.substring(0, email.indexOf('@')) : suggestedNickname;
                            Member member = memberRepository.save(new Member(
                                    email.trim().toLowerCase(Locale.ROOT), nickname.trim(), null));
                            identityRepository.save(new OAuthIdentity(member, AuthProvider.GOOGLE, subject));
                            return member;
                        }));
    }
}
