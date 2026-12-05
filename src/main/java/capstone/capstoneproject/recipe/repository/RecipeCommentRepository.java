package capstone.capstoneproject.recipe.repository;

import capstone.capstoneproject.recipe.entity.RecipeComment;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RecipeCommentRepository extends JpaRepository<RecipeComment, Long> {
    List<RecipeComment> findAllByRecipeIdOrderByCreatedAtAsc(Long recipeId);
    long countByRecipeId(Long recipeId);
}
