package capstone.capstoneproject.recipe.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;

public final class RecipeDtos {
    private RecipeDtos() {}

    public record Request(
            @NotBlank @Size(max = 100) String title,
            @Size(max = 500) String description,
            @Size(max = 1000) String image,
            @Size(max = 30) String time,
            @Size(max = 30) String calories,
            List<String> tags,
            List<String> steps
    ) {}

    public record Response(Long id, Long authorId, String authorNickname, String title, String description,
                           String image, String time, String calories, int likes, List<String> tags,
                           List<String> steps, long commentCount, Instant createdAt) {}

    public record CommentRequest(@NotBlank @Size(max = 1000) String text) {}

    public record CommentResponse(Long id, Long authorId, String authorNickname, String text, Instant createdAt) {}
}
