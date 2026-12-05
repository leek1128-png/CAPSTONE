package capstone.capstoneproject.member.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "member_allergy", uniqueConstraints = @UniqueConstraint(
        name = "uk_member_allergy", columnNames = {"member_id", "allergy_value"}))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class MemberAllergy {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "member_id", nullable = false)
    private Member member;

    @Column(name = "allergy_value", nullable = false, length = 100)
    private String value;

    public MemberAllergy(Member member, String value) {
        this.member = member;
        this.value = value;
    }
}
