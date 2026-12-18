package com.carati.web.form;

import com.carati.validation.ValidPhone;
import jakarta.validation.constraints.*;

/** The Register page. Every field has its own rules; @AssertTrue checks the two passwords match. */
public class RegisterForm {

    @NotBlank(message = "Please enter your full name")
    @Size(min = 2, max = 120, message = "Name must be 2 to 120 characters")
    private String name;

    @NotBlank(message = "Please enter your email")
    @Email(message = "Enter a valid email address")
    @Size(max = 160, message = "Email is too long")
    private String email;

    @NotBlank(message = "Please enter your mobile number")
    @ValidPhone
    private String phone;

    @NotBlank(message = "Please choose a password")
    @Size(min = 8, max = 72, message = "Password must be 8 to 72 characters")
    @Pattern(regexp = PasswordForm.STRONG, message = "Use at least one letter and one number")
    private String password;

    @NotBlank(message = "Please type the password again")
    private String confirmPassword;

    @AssertTrue(message = "Please accept the terms to create an account")
    private boolean accepted;

    @AssertTrue(message = "The two passwords are not the same")
    public boolean isPasswordsMatch() {
        return password == null || password.equals(confirmPassword);
    }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
    public String getConfirmPassword() { return confirmPassword; }
    public void setConfirmPassword(String confirmPassword) { this.confirmPassword = confirmPassword; }
    public boolean isAccepted() { return accepted; }
    public void setAccepted(boolean accepted) { this.accepted = accepted; }
}
