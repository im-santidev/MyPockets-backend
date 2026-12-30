package io.github.imsantidev.mypockets.category.controller;

import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import io.github.imsantidev.mypockets.category.dto.CategoryNameRequest;
import io.github.imsantidev.mypockets.category.dto.CategoryStatusRequest;
import io.github.imsantidev.mypockets.category.dto.SubcategoryDto;
import io.github.imsantidev.mypockets.category.entity.SubcategoryEntity;
import io.github.imsantidev.mypockets.category.service.ICategoryCommandService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

/**
 * Manages the subcategories of a category of the current user. They are read through the category.
 */
@RestController
@RequestMapping("/categories/{categoryOid}/subcategories")
@RequiredArgsConstructor
public class SubcategoryController {

    private final ICategoryCommandService categoryCommandService;

    @PostMapping
    public ResponseEntity<SubcategoryDto> create(@AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID categoryOid, @Valid @RequestBody CategoryNameRequest request) {
        SubcategoryEntity subcategory = categoryCommandService.addSubcategory(
                currentUserOid(jwt), categoryOid, request.name());
        return ResponseEntity.status(HttpStatus.CREATED).body(SubcategoryDto.fromEntity(subcategory));
    }

    @PutMapping("/{subcategoryOid}")
    public ResponseEntity<SubcategoryDto> rename(@AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID categoryOid, @PathVariable UUID subcategoryOid,
            @Valid @RequestBody CategoryNameRequest request) {
        SubcategoryEntity subcategory = categoryCommandService.renameSubcategory(
                currentUserOid(jwt), categoryOid, subcategoryOid, request.name());
        return ResponseEntity.ok(SubcategoryDto.fromEntity(subcategory));
    }

    @PatchMapping("/{subcategoryOid}/status")
    public ResponseEntity<SubcategoryDto> changeStatus(@AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID categoryOid, @PathVariable UUID subcategoryOid,
            @Valid @RequestBody CategoryStatusRequest request) {
        SubcategoryEntity subcategory = categoryCommandService.changeSubcategoryStatus(
                currentUserOid(jwt), categoryOid, subcategoryOid, request.active());
        return ResponseEntity.ok(SubcategoryDto.fromEntity(subcategory));
    }

    private static UUID currentUserOid(Jwt jwt) {
        return UUID.fromString(jwt.getSubject());
    }
}
