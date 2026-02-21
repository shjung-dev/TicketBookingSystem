package com.shjungdev.flashsale.User.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.UUID;

@Data
@AllArgsConstructor
public class AuthResponse {
    private String accessToken;
    private Long expiresIn;
    private String tokenType;
    private UserInfo user;


    @Data
    @AllArgsConstructor
    public static class UserInfo{
        private UUID id;
        private String name;
        private String email;
        private String role;
    }

}
