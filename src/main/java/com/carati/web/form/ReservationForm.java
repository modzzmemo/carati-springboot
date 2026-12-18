package com.carati.web.form;

import com.carati.validation.ValidPhone;
import jakarta.validation.constraints.*;

/**
 * What the shopper types to reserve the basket. The annotations are the validation rules:
 * Spring checks them when the controller method has @Valid, and the page shows each message.
 */
public class ReservationForm {

    @NotBlank(message = "Please enter your full name")
    @Size(max = 120, message = "Name can be at most 120 characters")
    private String name;

    @NotBlank(message = "Please enter your mobile number")
    @ValidPhone
    private String phone;

    @Email(message = "Enter a valid email address")
    @Size(max = 160, message = "Email is too long")
    private String email;

    @AssertTrue(message = "Please accept the reservation terms")
    private boolean accepted;

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public boolean isAccepted() { return accepted; }
    public void setAccepted(boolean accepted) { this.accepted = accepted; }
}
