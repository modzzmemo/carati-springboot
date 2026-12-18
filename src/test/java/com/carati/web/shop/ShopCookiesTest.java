package com.carati.web.shop;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import jakarta.servlet.http.Cookie;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** The cookie rules: tampered values are ignored, and "recently viewed" needs consent. */
class ShopCookiesTest {

    private final ShopCookies cookies = new ShopCookies();

    @Test
    void tamperedCookieValuesAreIgnored() {
        assertThat(ShopCookies.parseIds("3-7-x-7--12-<script>")).containsExactly(3L, 7L, 12L);
        assertThat(ShopCookies.parseIds(null)).isEmpty();
    }

    @Test
    void recentlyViewedIsNotStoredWithoutConsent() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();

        cookies.rememberViewed(request, response, 5L);

        assertThat(response.getHeaders("Set-Cookie")).isEmpty();
    }

    @Test
    void recentlyViewedKeepsNewestFirstAfterConsent() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setCookies(new Cookie(ShopCookies.CONSENT, ShopCookies.ACCEPTED),
                new Cookie(ShopCookies.RECENT, "2-5-9"));
        MockHttpServletResponse response = new MockHttpServletResponse();

        cookies.rememberViewed(request, response, 9L);

        String header = response.getHeader("Set-Cookie");
        assertThat(header).startsWith("carati_recent=9-2-5").contains("HttpOnly").contains("SameSite=Lax");
    }

    @Test
    void decliningDeletesTheOptionalCookie() {
        MockHttpServletResponse response = new MockHttpServletResponse();

        cookies.saveConsent(response, false);

        List<String> headers = response.getHeaders("Set-Cookie");
        assertThat(headers).anyMatch(h -> h.startsWith("carati_consent=declined"));
        assertThat(headers).anyMatch(h -> h.startsWith("carati_recent=;") && h.contains("Max-Age=0"));
    }
}
