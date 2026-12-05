package capstone.capstoneproject.recipe.service;

import capstone.capstoneproject.member.entity.Member;
import capstone.capstoneproject.member.repository.MemberRepository;
import capstone.capstoneproject.recipe.dto.RecipeDtos;
import capstone.capstoneproject.recipe.entity.RecipeComment;
import capstone.capstoneproject.recipe.repository.RecipeCommentRepository;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional(readOnly = true)
public class RecipeCommentService {
    private final RecipeService recipeService;
    private final RecipeCommentRepository commentRepository;
    private final MemberRepository memberRepository;

    public RecipeCommentService(RecipeService recipeService, RecipeCommentRepository commentRepository,
                                MemberRepository memberRepository) {
        this.recipeService = recipeService;
        this.commentRepository = commentRepository;
        this.memberRepository = memberRepository;
    }

    public List<RecipeDtos.CommentResponse> findAll(Long recipeId) {
        recipeService.findOne(recipeId);
        return commentRepository.findAllByRecipeIdOrderByCreatedAtAsc(recipeId).stream().map(this::toResponse).toList();
    }

    @Transactional
    public RecipeDtos.CommentResponse create(Long memberId, Long recipeId, RecipeDtos.CommentRequest request) {
        RecipeComment comment = new RecipeComment(recipeService.find(recipeId), member(memberId), request.text());
        return toResponse(commentRepository.save(comment));
    }

    @Transactional
    public RecipeDtos.CommentResponse update(Long memberId, Long commentId, RecipeDtos.CommentRequest request) {
        RecipeComment comment = owned(memberId, commentId);
        comment.update(request.text());
        return toResponse(comment);
    }

    @Transactional
    public void delete(Long memberId, Long commentId) {
        commentRepository.delete(owned(memberId, commentId));
    }

    private RecipeComment owned(Long memberId, Long commentId) {
        RecipeComment comment = commentRepository.findById(commentId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "댓글을 찾을 수 없습니다."));
        if (!comment.getAuthor().getId().equals(memberId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "댓글 작성자만 수정하거나 삭제할 수 있습니다.");
        }
        return comment;
    }

    private Member member(Long id) {
        return memberRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "회원을 찾을 수 없습니다."));
    }

    private RecipeDtos.CommentResponse toResponse(RecipeComment comment) {
        return new RecipeDtos.CommentResponse(comment.getId(), comment.getAuthor().getId(),
                comment.getAuthor().getNickname(), comment.getText(), comment.getCreatedAt());
    }
}
