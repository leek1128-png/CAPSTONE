package capstone.capstoneproject.recipe.service;

import capstone.capstoneproject.member.entity.Member;
import capstone.capstoneproject.member.repository.MemberRepository;
import capstone.capstoneproject.recipe.dto.RecipeDtos;
import capstone.capstoneproject.recipe.entity.Recipe;
import capstone.capstoneproject.recipe.repository.RecipeCommentRepository;
import capstone.capstoneproject.recipe.repository.RecipeRepository;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional(readOnly = true)
public class RecipeService {
    private final RecipeRepository recipeRepository;
    private final RecipeCommentRepository commentRepository;
    private final MemberRepository memberRepository;

    public RecipeService(RecipeRepository recipeRepository, RecipeCommentRepository commentRepository,
                         MemberRepository memberRepository) {
        this.recipeRepository = recipeRepository;
        this.commentRepository = commentRepository;
        this.memberRepository = memberRepository;
    }

    public List<RecipeDtos.Response> findAll() {
        return recipeRepository.findAllByOrderByCreatedAtDesc().stream().map(this::toResponse).toList();
    }

    public RecipeDtos.Response findOne(Long id) {
        return toResponse(find(id));
    }

    @Transactional
    public RecipeDtos.Response create(Long memberId, RecipeDtos.Request request) {
        Recipe recipe = new Recipe(member(memberId), request.title(), request.description(), request.image(),
                request.time(), request.calories(), request.tags(), request.steps());
        return toResponse(recipeRepository.save(recipe));
    }

    @Transactional
    public RecipeDtos.Response update(Long memberId, Long id, RecipeDtos.Request request) {
        Recipe recipe = owned(memberId, id);
        recipe.update(request.title(), request.description(), request.image(), request.time(),
                request.calories(), request.tags(), request.steps());
        return toResponse(recipe);
    }

    @Transactional
    public void delete(Long memberId, Long id) {
        recipeRepository.delete(owned(memberId, id));
    }

    public Recipe find(Long id) {
        return recipeRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "레시피를 찾을 수 없습니다."));
    }

    private Recipe owned(Long memberId, Long id) {
        Recipe recipe = find(id);
        if (recipe.getAuthor().isSystemAccount() || !recipe.getAuthor().getId().equals(memberId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "레시피 작성자만 수정하거나 삭제할 수 있습니다.");
        }
        return recipe;
    }

    private Member member(Long id) {
        return memberRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "회원을 찾을 수 없습니다."));
    }

    private RecipeDtos.Response toResponse(Recipe recipe) {
        return new RecipeDtos.Response(recipe.getId(), recipe.getAuthor().getId(), recipe.getAuthor().getNickname(),
                recipe.getTitle(), recipe.getDescription(), recipe.getImage(), recipe.getTime(), recipe.getCalories(),
                0, recipe.getTags(), recipe.getSteps(), commentRepository.countByRecipeId(recipe.getId()),
                recipe.getCreatedAt());
    }
}
