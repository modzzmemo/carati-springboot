package com.carati.web.form;

import com.carati.model.Customer;
import com.carati.validation.ValidPhone;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** The customer's "My profile" form. */
public class ProfileForm {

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

    public static ProfileForm from(Customer customer) {
        ProfileForm form = new ProfileForm();
        form.name = customer.getName();
        form.email = customer.getEmail();
        form.phone = customer.getPhone();
        return form;
    }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
}
