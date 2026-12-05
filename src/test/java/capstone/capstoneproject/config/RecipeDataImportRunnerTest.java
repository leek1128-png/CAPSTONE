package capstone.capstoneproject.config;

import capstone.capstoneproject.member.entity.Member;
import capstone.capstoneproject.member.repository.MemberRepository;
import capstone.capstoneproject.recipe.entity.Recipe;
import capstone.capstoneproject.recipe.repository.RecipeRepository;
import java.nio.charset.Charset;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.ResourceLoader;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RecipeDataImportRunnerTest {
    @Mock MemberRepository memberRepository;
    @Mock RecipeRepository recipeRepository;
    @Mock ResourceLoader resourceLoader;

    @Test
    void importsKoreanCsvAndMapsNumberedSteps() throws Exception {
        String csv = "식품명,조리법,열량,중량,단위\n"
                + "김치볶음밥,\"1. 밥을 볶는다. 2. 김치를 넣는다.\",350.5,100,g\n";
        configure(csv);
        RecipeDataImportRunner runner = runner(true);

        runner.run();

        var captor = org.mockito.ArgumentCaptor.forClass(Recipe.class);
        verify(recipeRepository).save(captor.capture());
        Recipe saved = captor.getValue();
        assertThat(saved.getTitle()).isEqualTo("김치볶음밥");
        assertThat(saved.getSteps()).containsExactly("밥을 볶는다.", "김치를 넣는다.");
        assertThat(saved.getCalories()).isEqualTo("350.5 kcal");
        assertThat(saved.getTags()).contains("학교급식", "초기데이터", "조리법있음");
        assertThat(saved.getAuthor().isSystemAccount()).isTrue();
    }

    @Test
    void skipsExistingSeedAndInvalidRows() throws Exception {
        String csv = "식품명,조리법,열량\n,설명,100\n두부,설명,80\n";
        configure(csv);
        when(recipeRepository.findBySeedSourceKey(any())).thenReturn(Optional.of(mock(Recipe.class)));

        runner(true).run();

        verify(recipeRepository, never()).save(any());
    }

    @Test
    void disabledImportDoesNothing() throws Exception {
        runner(false).run();

        verifyNoInteractions(resourceLoader, memberRepository, recipeRepository);
    }

    private RecipeDataImportRunner runner(boolean enabled) {
        return new RecipeDataImportRunner(
                new RecipeDataImportProperties(enabled, "classpath:test-recipes.csv", "CP949"),
                memberRepository, recipeRepository, resourceLoader);
    }

    private void configure(String csv) {
        Member system = Member.system("system@capstone.local", "SYSTEM");
        when(memberRepository.findByEmail("system@capstone.local")).thenReturn(Optional.of(system));
        when(resourceLoader.getResource("classpath:test-recipes.csv"))
                .thenReturn(new ByteArrayResource(csv.getBytes(Charset.forName("CP949"))));
    }
}
