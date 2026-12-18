package com.carati.web.form;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** "Change my password", used by both customers and staff. */
public class PasswordForm {

    /** At least one letter and one digit. */
    public static final String STRONG = "^(?=.*[A-Za-z])(?=.*\\d).+$";

    @NotBlank(message = "Enter your current password")
    private String currentPassword;

    @NotBlank(message = "Choose a new password")
    @Size(min = 8, max = 72, message = "Password must be 8 to 72 characters")
    @Pattern(regexp = STRONG, message = "Use at least one letter and one number")
    private String newPassword;

    @NotBlank(message = "Type the new password again")
    private String confirmPassword;

    @AssertTrue(message = "The two new passwords are not the same")
    public boolean isPasswordsMatch() {
        return newPassword == null || newPassword.equals(confirmPassword);
    }

    public String getCurrentPassword() { return currentPassword; }
    public void setCurrentPassword(String currentPassword) { this.currentPassword = currentPassword; }
    public String getNewPassword() { return newPassword; }
    public void setNewPassword(String newPassword) { this.newPassword = newPassword; }
    public String getConfirmPassword() { return confirmPassword; }
    public void setConfirmPassword(String confirmPassword) { this.confirmPassword = confirmPassword; }
}
