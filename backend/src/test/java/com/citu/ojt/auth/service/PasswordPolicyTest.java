package com.citu.ojt.auth.service;

import com.citu.ojt.common.error.ApiException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PasswordPolicyTest {

    private final PasswordPolicy policy = new PasswordPolicy();

    @Test
    void acceptsStrongPassword() {
        assertThatCode(() -> policy.validate("Password123!")).doesNotThrowAnyException();
        assertThatCode(() -> policy.validate("A-long-passphrase-9!")).doesNotThrowAnyException();
    }

    @Test
    void rejectsShortPassword() {
        assertThatThrownBy(() -> policy.validate("Aa1!aaaa"))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> {
                    assertThat(((ApiException) ex).getCode()).isEqualTo("WEAK_PASSWORD");
                    assertThat(((ApiException) ex).getMessage()).contains("at least 10 characters");
                });
    }

    @Test
    void rejectsMissingCharacterClasses() {
        assertThatThrownBy(() -> policy.validate("alllowercase1!"))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getMessage()).contains("an uppercase letter"));

        assertThatThrownBy(() -> policy.validate("ALLUPPERCASE1!"))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getMessage()).contains("a lowercase letter"));

        assertThatThrownBy(() -> policy.validate("NoNumbers!!"))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getMessage()).contains("a number"));

        assertThatThrownBy(() -> policy.validate("NoSpecial123"))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getMessage()).contains("a special character"));
    }
}
