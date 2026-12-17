package com.sam.evaluation.controller;

import com.sam.evaluation.common.Result;
import com.sam.evaluation.common.Role;
import com.sam.evaluation.dto.AdvisorClassesRequest;
import com.sam.evaluation.dto.PasswordResetRequest;
import com.sam.evaluation.dto.UserCreateRequest;
import com.sam.evaluation.dto.UserUpdateRequest;
import com.sam.evaluation.dto.UserView;
import com.sam.evaluation.service.UserService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Admin endpoints for user accounts, roles, passwords and advisor-class assignments.
 */
@RestController
@RequestMapping("/api/admin/users")
@PreAuthorize("hasRole('ADMIN')")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping
    public Result<List<UserView>> list(@RequestParam(required = false) Role role,
                                       @RequestParam(required = false) Long classId,
                                       @RequestParam(required = false) String keyword) {
        return Result.ok(userService.list(role, classId, keyword));
    }

    @PostMapping
    public Result<UserView> create(@Valid @RequestBody UserCreateRequest request) {
        return Result.ok(userService.create(request));
    }

    @PutMapping("/{id}")
    public Result<UserView> update(@PathVariable Long id, @Valid @RequestBody UserUpdateRequest request) {
        return Result.ok(userService.update(id, request));
    }

    @PutMapping("/{id}/password")
    public Result<Void> resetPassword(@PathVariable Long id, @Valid @RequestBody PasswordResetRequest request) {
        userService.resetPassword(id, request.password());
        return Result.ok();
    }

    @PutMapping("/{id}/classes")
    public Result<UserView> assignClasses(@PathVariable Long id, @Valid @RequestBody AdvisorClassesRequest request) {
        return Result.ok(userService.assignClasses(id, request));
    }
}
