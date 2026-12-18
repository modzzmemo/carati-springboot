package com.carati.web.shop;

import java.io.Serializable;

/** Which customer is signed in. Kept in the HTTP session under the name "customer". */
public record CustomerSession(Long id, String name, String email) implements Serializable {

    public static final String ATTRIBUTE = "customer";
}
