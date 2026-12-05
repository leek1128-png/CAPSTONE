package capstone.capstoneproject.recipe.controller;

import capstone.capstoneproject.recipe.dto.RecipeDtos;
import capstone.capstoneproject.recipe.service.RecipeService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/recipes")
public class RecipeController {
    private final RecipeService service;

    public RecipeController(RecipeService service) {
        this.service = service;
    }

    @GetMapping
    public List<RecipeDtos.Response> findAll() { return service.findAll(); }

    @GetMapping("/{id}")
    public RecipeDtos.Response findOne(@PathVariable Long id) { return service.findOne(id); }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public RecipeDtos.Response create(Authentication auth, @Valid @RequestBody RecipeDtos.Request request) {
        return service.create(memberId(auth), request);
    }

    @PutMapping("/{id}")
    public RecipeDtos.Response update(Authentication auth, @PathVariable Long id,
                                      @Valid @RequestBody RecipeDtos.Request request) {
        return service.update(memberId(auth), id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(Authentication auth, @PathVariable Long id) { service.delete(memberId(auth), id); }

    private Long memberId(Authentication auth) { return Long.valueOf(auth.getName()); }
}
