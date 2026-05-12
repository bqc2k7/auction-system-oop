package com.auction.server.validator;

import com.auction.exception.ValidationException;
import com.auction.model.User;
import com.auction.util.AppConstant;

public final class UserValidator {

    private UserValidator() {
    }

    public static void validateRegister(User user) {
        if (user == null) {
            throw new ValidationException(AppConstant.ERR_USER_NULL);
        }

        validateUsername(user.getUsername());
        validatePassword(user.getPassword());
        validateEmail(user.getEmail());
    }

    public static void validateLogin(String username, String password) {
        if (username == null || username.isBlank()) {
            throw new ValidationException("Username cannot be empty");
        }

        if (password == null || password.isBlank()) {
            throw new ValidationException("Password cannot be empty");
        }
    }

    public static void validateUpdate(Long id,
                                      String name,
                                      String password,
                                      String email,
                                      String address) {

        if (id == null) {
            throw new ValidationException("Id cannot be null");
        }

        if (name == null || name.isBlank()) {
            throw new ValidationException("Name cannot be empty");
        }

        validatePassword(password);
        validateEmail(email);

        if (address == null || address.isBlank()) {
            throw new ValidationException("Address cannot be empty");
        }
    }

    public static void validateUsername(String username) {
        if (username == null || username.isBlank()) {
            throw new ValidationException(AppConstant.ERR_USERNAME_EMPTY);
        }

        if (username.length() < AppConstant.USERNAME_MIN_LENGTH) {
            throw new ValidationException(
                "Username phải có ít nhất "
                    + AppConstant.USERNAME_MIN_LENGTH
                    + " ký tự"
            );
        }
    }

    public static void validatePassword(String password) {
        if (password == null
            || password.length() < AppConstant.PASSWORD_MIN_LENGTH) {

            throw new ValidationException(
                AppConstant.ERR_PASSWORD_INVALID
                    + " (ít nhất "
                    + AppConstant.PASSWORD_MIN_LENGTH
                    + " ký tự)"
            );
        }
    }

    public static void validateEmail(String email) {
        if (email == null || !email.contains("@")) {
            throw new ValidationException(AppConstant.ERR_EMAIL_INVALID);
        }
    }
}
