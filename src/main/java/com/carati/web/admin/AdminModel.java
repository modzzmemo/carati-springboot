package com.carati.web.admin;

import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.SessionAttribute;

/** Adds the signed-in staff member to every admin page, for the header. */
@ControllerAdvice(basePackages = "com.carati.web.admin")
public class AdminModel {

    @ModelAttribute("staff")
    public StaffSession staff(@SessionAttribute(name = StaffSession.ATTRIBUTE, required = false) StaffSession staff) {
        return staff;
    }
}
