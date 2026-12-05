package capstone.capstoneproject.recipe.repository;

import capstone.capstoneproject.recipe.entity.Recipe;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RecipeRepository extends JpaRepository<Recipe, Long> {
    List<Recipe> findAllByOrderByCreatedAtDesc();
    List<Recipe> findAllByAuthorIdOrderByCreatedAtDesc(Long memberId);

    Optional<Recipe> findBySeedSourceKey(String seedSourceKey);
}
