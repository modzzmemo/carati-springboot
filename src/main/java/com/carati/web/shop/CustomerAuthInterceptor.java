package com.carati.web.shop;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.web.servlet.HandlerInterceptor;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/**
 * Runs before every /account page (see config/WebConfig). A visitor who is not signed in as a
 * customer is sent to the sign-in page, which brings them back here afterwards.
 * Staff are not customers: the staff session does not open these pages.
 */
public class CustomerAuthInterceptor implements HandlerInterceptor {

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        HttpSession session = request.getSession(false);
        if (session != null && session.getAttribute(CustomerSession.ATTRIBUTE) instanceof CustomerSession) {
            return true;
        }
        String next = URLEncoder.encode(request.getRequestURI(), StandardCharsets.UTF_8);
        response.sendRedirect(request.getContextPath() + "/login?next=" + next);
        return false;
    }
}
