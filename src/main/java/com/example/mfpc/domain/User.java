package com.example.mfpc.domain;

import com.example.mfpc.domain.enums.UserType;
import lombok.*;

import java.util.UUID;

@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
@Builder
public class User {
    private UUID id;
    private String fullName;
    private String email;
    private String password;
    private UserType userType;

    public User(String fullName, String email, String password, UserType userType) {
        this.fullName = fullName;
        this.email = email;
        this.password = password;
        this.userType = userType;
    }

    public User(UUID id, String fullName, String email, UserType userType) {
        this.id = id;
        this.fullName = fullName;
        this.email = email;
        this.userType = userType;
    }
}
