package com.citu.ojt.auth.service;

import com.citu.ojt.common.error.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
public class PasswordPolicy {

    public static final int MIN_LENGTH = 10;
    public static final int MAX_LENGTH = 72;

    public void validate(String password) {
        List<String> missing = new ArrayList<>();

        if (password == null || password.length() < MIN_LENGTH) {
            missing.add("at least " + MIN_LENGTH + " characters");
        }
        if (password != null && password.length() > MAX_LENGTH) {
            missing.add("at most " + MAX_LENGTH + " characters");
        }
        if (password == null || !password.matches(".*[a-z].*")) {
            missing.add("a lowercase letter");
        }
        if (password == null || !password.matches(".*[A-Z].*")) {
            missing.add("an uppercase letter");
        }
        if (password == null || !password.matches(".*[0-9].*")) {
            missing.add("a number");
        }
        if (password == null || !password.matches(".*[^A-Za-z0-9].*")) {
            missing.add("a special character");
        }

        if (!missing.isEmpty()) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "WEAK_PASSWORD",
                    "Password must contain " + String.join(", ", missing) + "."
            );
        }
    }
}
