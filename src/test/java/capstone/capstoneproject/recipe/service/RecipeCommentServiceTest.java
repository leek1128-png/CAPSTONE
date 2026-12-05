package capstone.capstoneproject.recipe.service;

import capstone.capstoneproject.member.entity.Member;
import capstone.capstoneproject.member.repository.MemberRepository;
import capstone.capstoneproject.recipe.dto.RecipeDtos;
import capstone.capstoneproject.recipe.entity.Recipe;
import capstone.capstoneproject.recipe.entity.RecipeComment;
import capstone.capstoneproject.recipe.repository.RecipeCommentRepository;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RecipeCommentServiceTest {
    @Mock RecipeService recipeService;
    @Mock RecipeCommentRepository commentRepository;
    @Mock MemberRepository memberRepository;

    @Test
    void onlyCommentOwnerCanUpdate() {
        Member owner = new Member("owner@example.com", "owner");
        Member other = new Member("other@example.com", "other");
        setId(owner, 1L);
        setId(other, 2L);
        Recipe recipe = new Recipe(owner, "레시피", "설명", null, "10분", "100", null, null);
        RecipeComment comment = new RecipeComment(recipe, owner, "원문");
        when(commentRepository.findById(7L)).thenReturn(Optional.of(comment));
        RecipeCommentService service = new RecipeCommentService(recipeService, commentRepository, memberRepository);

        assertThatThrownBy(() -> service.update(2L, 7L, new RecipeDtos.CommentRequest("변경")))
                .isInstanceOf(ResponseStatusException.class);
        service.update(1L, 7L, new RecipeDtos.CommentRequest("변경"));
        org.assertj.core.api.Assertions.assertThat(comment.getText()).isEqualTo("변경");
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
