package io.github.imsantidev.mypockets.category.controller;

import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import io.github.imsantidev.mypockets.category.dto.CategoryDto;
import io.github.imsantidev.mypockets.category.dto.CategoryNameRequest;
import io.github.imsantidev.mypockets.category.dto.CategoryStatusRequest;
import io.github.imsantidev.mypockets.category.dto.CreateCategoryRequest;
import io.github.imsantidev.mypockets.category.entity.CategoryEntity;
import io.github.imsantidev.mypockets.category.service.ICategoryCommandService;
import io.github.imsantidev.mypockets.category.service.ICategoryQueryService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

/**
 * Manages the categories of the current user, who is always taken from the token.
 */
@RestController
@RequestMapping("/categories")
@RequiredArgsConstructor
public class CategoryController {

    private final ICategoryQueryService categoryQueryService;
    private final ICategoryCommandService categoryCommandService;

    @PostMapping
    public ResponseEntity<CategoryDto> create(@AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody CreateCategoryRequest request) {
        CategoryEntity category = categoryCommandService.create(
                currentUserOid(jwt), request.name(), request.subcategories());
        return ResponseEntity.status(HttpStatus.CREATED).body(CategoryDto.fromEntity(category));
    }

    /**
     * Returns the active categories, or the archived ones if {@code active} is {@code false}.
     */
    @GetMapping
    public ResponseEntity<List<CategoryDto>> getAll(@AuthenticationPrincipal Jwt jwt,
            @RequestParam(defaultValue = "true") boolean active) {
        List<CategoryDto> categories = categoryQueryService.getAll(currentUserOid(jwt), active).stream()
                .map(CategoryDto::fromEntity)
                .toList();
        return ResponseEntity.ok(categories);
    }

    @GetMapping("/{categoryOid}")
    public ResponseEntity<CategoryDto> getByOid(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID categoryOid) {
        CategoryEntity category = categoryQueryService.findByOid(currentUserOid(jwt), categoryOid);
        return ResponseEntity.ok(CategoryDto.fromEntity(category));
    }

    @PutMapping("/{categoryOid}")
    public ResponseEntity<CategoryDto> rename(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID categoryOid,
            @Valid @RequestBody CategoryNameRequest request) {
        CategoryEntity category = categoryCommandService.rename(currentUserOid(jwt), categoryOid, request.name());
        return ResponseEntity.ok(CategoryDto.fromEntity(category));
    }

    @PatchMapping("/{categoryOid}/status")
    public ResponseEntity<CategoryDto> changeStatus(@AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID categoryOid, @Valid @RequestBody CategoryStatusRequest request) {
        CategoryEntity category = categoryCommandService.changeStatus(
                currentUserOid(jwt), categoryOid, request.active());
        return ResponseEntity.ok(CategoryDto.fromEntity(category));
    }

    private static UUID currentUserOid(Jwt jwt) {
        return UUID.fromString(jwt.getSubject());
    }
}
