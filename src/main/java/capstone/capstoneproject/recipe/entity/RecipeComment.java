package capstone.capstoneproject.recipe.entity;

import capstone.capstoneproject.member.entity.Member;
import jakarta.persistence.*;
import java.time.Instant;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "recipe_comment")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class RecipeComment {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "recipe_id", nullable = false)
    private Recipe recipe;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "member_id", nullable = false)
    private Member author;

    @Column(nullable = false, length = 1000)
    private String text;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    public RecipeComment(Recipe recipe, Member author, String text) {
        this.recipe = recipe;
        this.author = author;
        this.text = text.trim();
    }

    public void update(String text) {
        this.text = text.trim();
    }
}
