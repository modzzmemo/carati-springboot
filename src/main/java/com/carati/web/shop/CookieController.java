package com.carati.web.shop;

import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

/** The cookie banner's Accept / Decline buttons, and the /cookies page that explains every cookie. */
@Controller
public class CookieController {

    private final ShopCookies cookies;

    public CookieController(ShopCookies cookies) {
        this.cookies = cookies;
    }

    @GetMapping("/cookies")
    public String page() {
        return "shop/cookies";
    }

    @PostMapping("/cookies/consent")
    public String consent(@RequestParam String choice,
                          @RequestParam(required = false, defaultValue = "/") String back,
                          HttpServletResponse response) {
        cookies.saveConsent(response, "accept".equals(choice));
        return "redirect:" + safeBack(back);
    }

    /** Only go back to a page of this site, never to another website ("open redirect"). */
    private static String safeBack(String back) {
        if (back == null || !back.startsWith("/") || back.startsWith("//") || back.contains("\\")
                || back.contains("\r") || back.contains("\n")) {
            return "/";
        }
        return back;
    }
}
