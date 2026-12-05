package capstone.capstoneproject.recipe.controller;

import capstone.capstoneproject.recipe.dto.RecipeDtos;
import capstone.capstoneproject.recipe.service.RecipeCommentService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/recipes/{recipeId}/comments")
public class RecipeCommentController {
    private final RecipeCommentService service;

    public RecipeCommentController(RecipeCommentService service) { this.service = service; }

    @GetMapping
    public List<RecipeDtos.CommentResponse> findAll(@PathVariable Long recipeId) { return service.findAll(recipeId); }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public RecipeDtos.CommentResponse create(Authentication auth, @PathVariable Long recipeId,
                                             @Valid @RequestBody RecipeDtos.CommentRequest request) {
        return service.create(memberId(auth), recipeId, request);
    }

    @PatchMapping("/{commentId}")
    public RecipeDtos.CommentResponse update(Authentication auth, @PathVariable Long commentId,
                                             @Valid @RequestBody RecipeDtos.CommentRequest request) {
        return service.update(memberId(auth), commentId, request);
    }

    @DeleteMapping("/{commentId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(Authentication auth, @PathVariable Long commentId) {
        service.delete(memberId(auth), commentId);
    }

    private Long memberId(Authentication auth) { return Long.valueOf(auth.getName()); }
}
