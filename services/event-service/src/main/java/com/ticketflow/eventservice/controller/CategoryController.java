package com.ticketflow.eventservice.controller;

import com.ticketflow.eventservice.domain.Category;
import com.ticketflow.eventservice.repo.CategoryRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import java.util.List;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/categories")
public class CategoryController {

    private final CategoryRepository repo;

    public CategoryController(CategoryRepository repo) {
        this.repo = repo;
    }

    public record CategoryRequest(@NotBlank String name) {}

    @GetMapping
    public List<Category> all() {
        return repo.findAll(Sort.by("name"));
    }

    // TODO étape sécurité : réserver la création aux administrateurs
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Category create(@Valid @RequestBody CategoryRequest request) {
        String name = request.name().trim();
        if (repo.existsByNameIgnoreCase(name)) {
            throw new IllegalStateException("Cette catégorie existe déjà");
        }
        return repo.save(new Category(name));
    }
}
