package com.carati.web.admin;

import java.io.Serializable;

/** Who is signed in to the admin panel. Kept in the HTTP session under the name "staff". */
public record StaffSession(Long id, String email, String role) implements Serializable {

    public static final String ATTRIBUTE = "staff";
}
