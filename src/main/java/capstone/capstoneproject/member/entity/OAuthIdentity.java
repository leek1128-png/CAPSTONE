package capstone.capstoneproject.member.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "oauth_identity", uniqueConstraints = @UniqueConstraint(
        name = "uk_oauth_provider_subject", columnNames = {"provider", "provider_subject"}))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class OAuthIdentity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "member_id", nullable = false)
    private Member member;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private AuthProvider provider;

    @Column(name = "provider_subject", nullable = false, length = 255)
    private String providerSubject;

    public OAuthIdentity(Member member, AuthProvider provider, String providerSubject) {
        this.member = member;
        this.provider = provider;
        this.providerSubject = providerSubject;
    }
}
