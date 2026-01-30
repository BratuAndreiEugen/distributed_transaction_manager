package com.example.mfpc.domain;

import com.example.mfpc.domain.enums.UserType;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

@AllArgsConstructor
@Getter
@Setter
public class User {
    private Integer id;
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
}
