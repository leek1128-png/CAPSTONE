package capstone.capstoneproject.member.repository;

import capstone.capstoneproject.member.entity.AuthProvider;
import capstone.capstoneproject.member.entity.OAuthIdentity;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OAuthIdentityRepository extends JpaRepository<OAuthIdentity, Long> {
    Optional<OAuthIdentity> findByProviderAndProviderSubject(AuthProvider provider, String providerSubject);
}
