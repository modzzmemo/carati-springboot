package com.carati.web.form;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

/** "Find your reservation": the private code is 10 letters and digits. */
public class LookupForm {

    @NotBlank(message = "Enter the code from your reservation")
    @Pattern(regexp = "^[A-Za-z0-9]{10}$", message = "The code is 10 letters and numbers, for example ABCD234XYZ")
    private String code;

    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }
}
