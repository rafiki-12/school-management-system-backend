package com.auca.school_management_system.controller;

import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.auca.school_management_system.dto.CreateUserRequest;
import com.auca.school_management_system.dto.UserView;
import com.auca.school_management_system.service.UserAccountService;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/users")
public class UserAccountController {
    private final UserAccountService users;

    public UserAccountController(UserAccountService users) {
        this.users = users;
    }

    @GetMapping
    public List<UserView> findAll() {
        return users.findAll();
    }

    @PostMapping
    public ResponseEntity<UserView> create(@Valid @RequestBody CreateUserRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(users.create(request));
    }

    @PatchMapping("/{id}/enabled")
    public UserView setEnabled(@PathVariable UUID id, @RequestParam boolean enabled) {
        return users.setEnabled(id, enabled);
    }
}
