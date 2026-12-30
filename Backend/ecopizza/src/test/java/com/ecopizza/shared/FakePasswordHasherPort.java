package com.ecopizza.shared;

import com.ecopizza.shared.domain.port.out.PasswordHasherPort;

public class FakePasswordHasherPort implements PasswordHasherPort {

    @Override
    public String encode(String rawPassword) {
        return "$2a$10$" + (rawPassword != null ? rawPassword : "");
    }

    @Override
    public boolean matches(String rawPassword, String encodedPassword) {
        return encodedPassword != null && encodedPassword.equals("$2a$10$" + (rawPassword != null ? rawPassword : ""));
    }
}
