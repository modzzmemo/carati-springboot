package com.carati.web.shop;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

/**
 * COOKIES: every cookie the shop sets, in one place.
 *
 *   JSESSIONID       necessary  set by Spring/Tomcat: keeps the session (basket, admin login) while the browser is open
 *   carati_consent   necessary  remembers the shopper's Accept / Decline choice (6 months)
 *   carati_basket    necessary  the piece ids in the basket, so it survives closing the browser (30 days)
 *   carati_recent    optional   the last pieces the shopper opened; ONLY set after "Accept" (30 days)
 *
 * None of them holds personal data: only piece ids and the word "accepted" / "declined".
 * All are HttpOnly (JavaScript cannot read them) and SameSite=Lax (not sent by other sites' forms).
 */
@Component
public class ShopCookies {

    public static final String CONSENT = "carati_consent";
    public static final String BASKET = "carati_basket";
    public static final String RECENT = "carati_recent";

    public static final String ACCEPTED = "accepted";
    public static final String DECLINED = "declined";

    private static final int RECENT_LIMIT = 4;

    /** "accepted", "declined", or null when the shopper has not chosen yet (the banner shows). */
    public String consent(HttpServletRequest request) {
        String value = read(request, CONSENT);
        return ACCEPTED.equals(value) || DECLINED.equals(value) ? value : null;
    }

    public boolean accepted(HttpServletRequest request) {
        return ACCEPTED.equals(consent(request));
    }

    public void saveConsent(HttpServletResponse response, boolean accepted) {
        write(response, CONSENT, accepted ? ACCEPTED : DECLINED, Duration.ofDays(180));
        if (!accepted) {
            delete(response, RECENT);   // declining removes the optional cookie at once
        }
    }

    // ---------- basket (necessary) ----------

    public List<Long> basketIds(HttpServletRequest request) {
        return parseIds(read(request, BASKET));
    }

    public void saveBasket(HttpServletResponse response, List<Long> ids) {
        if (ids.isEmpty()) delete(response, BASKET);
        else write(response, BASKET, join(ids), Duration.ofDays(30));
    }

    // ---------- recently viewed (optional, needs consent) ----------

    public List<Long> recentIds(HttpServletRequest request) {
        return accepted(request) ? parseIds(read(request, RECENT)) : List.of();
    }

    /** Puts the piece first in the list. Does nothing unless the shopper accepted cookies. */
    public void rememberViewed(HttpServletRequest request, HttpServletResponse response, Long pieceId) {
        if (!accepted(request)) return;
        List<Long> ids = new ArrayList<>(parseIds(read(request, RECENT)));
        ids.remove(pieceId);
        ids.add(0, pieceId);
        while (ids.size() > RECENT_LIMIT) ids.remove(ids.size() - 1);
        write(response, RECENT, join(ids), Duration.ofDays(30));
    }

    // ---------- helpers ----------

    private static String read(HttpServletRequest request, String name) {
        Cookie[] cookies = request.getCookies();
        if (cookies == null) return null;
        for (Cookie c : cookies) {
            if (name.equals(c.getName())) return c.getValue();
        }
        return null;
    }

    private static void write(HttpServletResponse response, String name, String value, Duration maxAge) {
        ResponseCookie cookie = ResponseCookie.from(name, value)
                .path("/")
                .maxAge(maxAge)
                .httpOnly(true)
                .sameSite("Lax")
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }

    private static void delete(HttpServletResponse response, String name) {
        write(response, name, "", Duration.ZERO);
    }

    /** "3-7-12" -> [3, 7, 12]. Anything that is not a number is ignored, so a tampered cookie is harmless. */
    static List<Long> parseIds(String value) {
        List<Long> ids = new ArrayList<>();
        if (value == null || value.isBlank()) return ids;
        for (String part : value.split("-")) {
            try {
                long id = Long.parseLong(part.trim());
                if (id > 0 && !ids.contains(id) && ids.size() < 10) ids.add(id);
            } catch (NumberFormatException ignored) {
                // skip it
            }
        }
        return ids;
    }

    private static String join(List<Long> ids) {
        return String.join("-", ids.stream().map(String::valueOf).toList());
    }
}
