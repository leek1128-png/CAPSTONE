package capstone.capstoneproject.config;

import capstone.capstoneproject.member.entity.Member;
import capstone.capstoneproject.member.repository.MemberRepository;
import capstone.capstoneproject.recipe.entity.Recipe;
import capstone.capstoneproject.recipe.repository.RecipeRepository;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.List;
import java.util.regex.Pattern;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class RecipeDataImportRunner implements CommandLineRunner {
    private static final String SYSTEM_EMAIL = "system@capstone.local";
    private static final String SYSTEM_NICKNAME = "SYSTEM";
    private static final String SOURCE = "school-meal";
    private static final Pattern NUMBERED_STEP = Pattern.compile("(?=\\d+\\.\\s*)");

    private final RecipeDataImportProperties properties;
    private final MemberRepository memberRepository;
    private final RecipeRepository recipeRepository;
    private final ResourceLoader resourceLoader;

    public RecipeDataImportRunner(RecipeDataImportProperties properties,
                                  MemberRepository memberRepository,
                                  RecipeRepository recipeRepository,
                                  ResourceLoader resourceLoader) {
        this.properties = properties;
        this.memberRepository = memberRepository;
        this.recipeRepository = recipeRepository;
        this.resourceLoader = resourceLoader;
    }

    @Override
    @Transactional
    public void run(String... args) throws Exception {
        if (!properties.enabled()) {
            return;
        }
        if (properties.path() == null || properties.path().isBlank()) {
            throw new IllegalStateException("recipe-data.import.path가 설정되지 않았습니다.");
        }

        Member systemMember = findOrCreateSystemMember();
        ImportResult result = importResource(systemMember);
        System.out.printf("레시피 CSV 적재 완료: created=%d, skipped=%d, invalid=%d%n",
                result.created(), result.skipped(), result.invalid());
    }

    private Member findOrCreateSystemMember() {
        return memberRepository.findByEmail(SYSTEM_EMAIL).orElseGet(() -> {
            if (memberRepository.findByNickname(SYSTEM_NICKNAME).isPresent()) {
                throw new IllegalStateException("SYSTEM 닉네임이 일반 회원에게 이미 사용 중입니다.");
            }
            return memberRepository.save(Member.system(SYSTEM_EMAIL, SYSTEM_NICKNAME));
        });
    }

    private ImportResult importResource(Member systemMember) throws IOException {
        Charset charset = Charset.forName(properties.charset() == null || properties.charset().isBlank()
                ? StandardCharsets.UTF_8.name() : properties.charset());
        Resource resource = resourceLoader.getResource(properties.path());
        if (!resource.exists()) {
            throw new IllegalStateException("레시피 CSV를 찾을 수 없습니다: " + properties.path());
        }

        int created = 0;
        int skipped = 0;
        int invalid = 0;
        try (Reader reader = new BufferedReader(new InputStreamReader(resource.getInputStream(), charset));
             CSVParser parser = CSVFormat.DEFAULT.builder()
                     .setHeader()
                     .setSkipHeaderRecord(true)
                     .setIgnoreEmptyLines(true)
                     .setTrim(true)
                     .build()
                     .parse(reader)) {
            for (CSVRecord record : parser) {
                ParsedRecipe parsed = parse(record);
                if (parsed == null) {
                    invalid++;
                    continue;
                }
                if (recipeRepository.findBySeedSourceKey(parsed.sourceKey()).isPresent()) {
                    skipped++;
                    continue;
                }
                recipeRepository.save(new Recipe(systemMember, parsed.title(), parsed.description(), null,
                        "정보 없음", parsed.calories(), parsed.tags(), parsed.steps(), parsed.sourceKey()));
                created++;
            }
        }
        return new ImportResult(created, skipped, invalid);
    }

    private ParsedRecipe parse(CSVRecord record) {
        if (record.size() < 3) {
            return null;
        }
        String title = clean(record.get(0));
        String instruction = clean(record.get(1));
        String calories = clean(record.get(2));
        if (title.isBlank()) {
            return null;
        }
        String description = instruction.isBlank()
                ? "학교급식 식품 데이터로 제공되는 기본 조리 정보입니다."
                : limit(instruction, 500);
        List<String> steps = splitSteps(instruction);
        if (steps.isEmpty()) {
            steps = List.of(description);
        }
        String normalizedCalories = calories.isBlank() ? "정보 없음" : limit(calories + " kcal", 30);
        String sourceKey = sourceKey(title, instruction);
        List<String> tags = new ArrayList<>(List.of("학교급식", "초기데이터", "식품정보"));
        if (!instruction.isBlank()) {
            tags.add("조리법있음");
        }
        return new ParsedRecipe(limit(title, 100), description, normalizedCalories, tags, steps, sourceKey);
    }

    private List<String> splitSteps(String instruction) {
        if (instruction.isBlank()) {
            return List.of();
        }
        String[] candidates = NUMBERED_STEP.split(instruction);
        return Arrays.stream(candidates)
                .map(String::trim)
                .filter(step -> !step.isBlank())
                .map(step -> step.replaceFirst("^\\d+\\.\\s*", "").trim())
                .map(step -> limit(step, 500))
                .toList();
    }

    private String sourceKey(String title, String instruction) {
        String input = SOURCE + "|" + title.toLowerCase() + "|" + instruction.toLowerCase();
        try {
            return SOURCE + "-" + HexFormat.of().formatHex(
                    MessageDigest.getInstance("SHA-256").digest(input.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256을 사용할 수 없습니다.", exception);
        }
    }

    private String clean(String value) {
        return value == null ? "" : value.replaceAll("\\s+", " ").trim();
    }

    private String limit(String value, int maxLength) {
        return value.length() <= maxLength ? value : value.substring(0, maxLength);
    }

    record ParsedRecipe(String title, String description, String calories, List<String> tags,
                        List<String> steps, String sourceKey) {
    }

    record ImportResult(int created, int skipped, int invalid) {
    }
}
