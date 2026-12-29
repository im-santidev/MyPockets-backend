package io.github.imsantidev.mypockets.user.controller;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import io.github.imsantidev.mypockets.core.dto.PageResponse;
import io.github.imsantidev.mypockets.user.dto.UserDto;
import io.github.imsantidev.mypockets.user.service.IUserQueryService;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/users")
@RequiredArgsConstructor
public class UserQueryController {
    
    private final IUserQueryService userQueryService;

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<PageResponse<UserDto>> getAll(@PageableDefault(size = 20, sort = "createdAt",direction=Sort.Direction.DESC) Pageable pageable) {
        Page<UserDto> users = userQueryService.getAll(pageable).map(UserDto::fromEntity);
        return ResponseEntity.ok(PageResponse.from(users));
    }
}
