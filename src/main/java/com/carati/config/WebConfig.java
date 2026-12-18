package com.carati.config;

import com.carati.web.admin.AdminAuthInterceptor;
import com.carati.web.shop.CustomerAuthInterceptor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Puts the sign-in checks in front of the pages of each role:
 *   STAFF    -> every /admin page except the staff login page
 *   CUSTOMER -> every /account page
 */
@Configuration
public class WebConfig implements WebMvcConfigurer {

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new AdminAuthInterceptor())
                .addPathPatterns("/admin", "/admin/**")
                .excludePathPatterns("/admin/login");
        registry.addInterceptor(new CustomerAuthInterceptor())
                .addPathPatterns("/account", "/account/**");
    }
}
