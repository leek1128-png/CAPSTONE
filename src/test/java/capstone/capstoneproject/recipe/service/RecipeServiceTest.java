package capstone.capstoneproject.recipe.service;

import capstone.capstoneproject.member.entity.Member;
import capstone.capstoneproject.member.repository.MemberRepository;
import capstone.capstoneproject.recipe.dto.RecipeDtos;
import capstone.capstoneproject.recipe.entity.Recipe;
import capstone.capstoneproject.recipe.repository.RecipeCommentRepository;
import capstone.capstoneproject.recipe.repository.RecipeRepository;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RecipeServiceTest {
    @Mock RecipeRepository recipeRepository;
    @Mock RecipeCommentRepository commentRepository;
    @Mock MemberRepository memberRepository;

    @Test
    void systemRecipeCannotBeUpdatedOrDeleted() {
        Member system = Member.system("system@capstone.local", "SYSTEM");
        Recipe recipe = new Recipe(system, "초기 레시피", "설명", null, "정보 없음", "100 kcal",
                List.of("학교급식"), List.of("조리"));
        setId(system, 1L);
        when(recipeRepository.findById(10L)).thenReturn(Optional.of(recipe));
        RecipeService service = new RecipeService(recipeRepository, commentRepository, memberRepository);

        assertThatThrownBy(() -> service.update(1L, 10L,
                new RecipeDtos.Request("변경", "설명", null, "10분", "100", List.of(), List.of())))
                .isInstanceOf(ResponseStatusException.class);
        assertThatThrownBy(() -> service.delete(1L, 10L))
                .isInstanceOf(ResponseStatusException.class);
        verify(recipeRepository, never()).delete(any());
    }

    @Test
    void ownerCanUpdateRecipe() {
        Member owner = new Member("user@example.com", "owner");
        setId(owner, 1L);
        Recipe recipe = new Recipe(owner, "기존", "설명", null, "10분", "100", List.of(), List.of("1단계"));
        when(recipeRepository.findById(10L)).thenReturn(Optional.of(recipe));
        RecipeService service = new RecipeService(recipeRepository, commentRepository, memberRepository);

        service.update(1L, 10L, new RecipeDtos.Request("새 제목", "새 설명", null, "20분", "200",
                List.of("tag"), List.of("step")));

        org.assertj.core.api.Assertions.assertThat(recipe.getTitle()).isEqualTo("새 제목");
    }

    private static void setId(Object entity, Long id) {
        try {
            var field = entity.getClass().getDeclaredField("id");
            field.setAccessible(true);
            field.set(entity, id);
        } catch (ReflectiveOperationException exception) {
            throw new AssertionError(exception);
        }
    }
}
