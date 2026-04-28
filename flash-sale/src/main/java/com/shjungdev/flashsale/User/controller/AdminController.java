package com.shjungdev.flashsale.User.controller;

import com.shjungdev.flashsale.User.dto.AuthResponse;
import com.shjungdev.flashsale.User.dto.SignupRequest;
import com.shjungdev.flashsale.User.service.UserService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ROOT')")
public class AdminController {

    private final UserService userService;

    public AdminController(UserService userService) {
        this.userService = userService;
    }

    @PostMapping("/create")
    public AuthResponse createAdmin(@RequestBody SignupRequest request) {
        return userService.createAdmin(request);
    }
}
