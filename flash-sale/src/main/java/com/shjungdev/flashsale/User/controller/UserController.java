package com.shjungdev.flashsale.User.controller;

import com.shjungdev.flashsale.User.dto.AuthResponse;
import com.shjungdev.flashsale.User.dto.LoginRequest;
import com.shjungdev.flashsale.User.dto.SignupRequest;
import com.shjungdev.flashsale.User.service.UserService;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/user")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @PostMapping("/signup")
    public AuthResponse signup(@RequestBody SignupRequest request) {
        return userService.signup(request);
    }

    @PostMapping("/login")
    public AuthResponse login(@RequestBody LoginRequest request) {
        return userService.login(request);
    }

}
