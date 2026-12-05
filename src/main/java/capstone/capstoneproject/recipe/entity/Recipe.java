package capstone.capstoneproject.recipe.entity;

import capstone.capstoneproject.member.entity.Member;
import jakarta.persistence.*;
import java.util.ArrayList;
import java.util.List;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "recipe", indexes = @Index(name = "idx_recipe_created_at", columnList = "created_at"))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Recipe {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "member_id", nullable = false)
    private Member author;

    @Column(nullable = false, length = 100)
    private String title;

    @Column(nullable = false, length = 500)
    private String description;

    @Column(name = "image_url", length = 1000)
    private String image;

    @Column(nullable = false, length = 30)
    private String time;

    @Column(nullable = false, length = 30)
    private String calories;

    @ElementCollection
    @CollectionTable(name = "recipe_tag", joinColumns = @JoinColumn(name = "recipe_id"))
    @Column(name = "tag", nullable = false, length = 50)
    private List<String> tags = new ArrayList<>();

    @ElementCollection
    @CollectionTable(name = "recipe_step", joinColumns = @JoinColumn(name = "recipe_id"))
    @OrderColumn(name = "step_order")
    @Column(name = "step_text", nullable = false, length = 500)
    private List<String> steps = new ArrayList<>();

    @Column(name = "created_at", nullable = false)
    private java.time.Instant createdAt = java.time.Instant.now();

    @Column(name = "seed_source_key", unique = true, length = 128)
    private String seedSourceKey;

    public Recipe(Member author, String title, String description, String image, String time,
                  String calories, List<String> tags, List<String> steps) {
        this.author = author;
        update(title, description, image, time, calories, tags, steps);
    }

    public Recipe(Member author, String title, String description, String image, String time,
                  String calories, List<String> tags, List<String> steps, String seedSourceKey) {
        this(author, title, description, image, time, calories, tags, steps);
        this.seedSourceKey = seedSourceKey;
    }

    public void update(String title, String description, String image, String time,
                       String calories, List<String> tags, List<String> steps) {
        this.title = title.trim();
        this.description = description == null ? "" : description.trim();
        this.image = image;
        this.time = time == null ? "" : time.trim();
        this.calories = calories == null ? "" : calories.trim();
        this.tags = tags == null ? new ArrayList<>() : new ArrayList<>(tags);
        this.steps = steps == null ? new ArrayList<>() : new ArrayList<>(steps);
    }
}
