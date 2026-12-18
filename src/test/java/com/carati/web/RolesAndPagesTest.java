package com.carati.web;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * The two roles through real HTTP requests: each role has its own pages, and neither can open the other's.
 * Also checks that the Register form shows a validation message for every bad field.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class RolesAndPagesTest {

    @Autowired MockMvc mvc;

    @Test
    void pagesOfEachRoleNeedTheRightSignIn() throws Exception {
        mvc.perform(get("/account")).andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?next=%2Faccount"));
        mvc.perform(get("/admin/profile")).andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/login"));
        mvc.perform(get("/register")).andExpect(status().isOk());
        mvc.perform(get("/login")).andExpect(status().isOk());
    }

    @Test
    void registerWithBadDataShowsAMessageForEachField() throws Exception {
        mvc.perform(post("/register")
                        .param("name", "")
                        .param("email", "not-an-email")
                        .param("phone", "12345")
                        .param("password", "short")
                        .param("confirmPassword", "different"))
                .andExpect(status().isOk())
                .andExpect(view().name("account/register"))
                .andExpect(model().attributeHasFieldErrors("registerForm",
                        "name", "email", "phone", "password", "passwordsMatch", "accepted"));
    }

    @Test
    void aNewCustomerReachesTheirOwnPagesButNotTheStaffPanel() throws Exception {
        MvcResult registered = mvc.perform(post("/register")
                        .param("name", "Mona Fathy")
                        .param("email", "mona@example.com")
                        .param("phone", "01055556666")
                        .param("password", "Secret123")
                        .param("confirmPassword", "Secret123")
                        .param("accepted", "true"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/account"))
                .andReturn();
        MockHttpSession session = (MockHttpSession) registered.getRequest().getSession(false);

        mvc.perform(get("/account").session(session)).andExpect(status().isOk())
                .andExpect(view().name("account/home"));
        mvc.perform(get("/account/history").session(session)).andExpect(status().isOk());
        mvc.perform(get("/account/profile").session(session)).andExpect(status().isOk());
        // A customer is not staff.
        mvc.perform(get("/admin").session(session)).andExpect(redirectedUrl("/admin/login"));

        // Changing the password needs the right current password.
        mvc.perform(post("/account/password").session(session)
                        .param("currentPassword", "WrongOne1")
                        .param("newPassword", "Another123")
                        .param("confirmPassword", "Another123"))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors("passwordForm", "currentPassword"));

        mvc.perform(post("/logout").session(session)).andExpect(redirectedUrl("/login"));
        mvc.perform(get("/account").session(session)).andExpect(status().is3xxRedirection());
    }

    @Test
    void staffPasswordChangeNeedsTheCurrentPassword() throws Exception {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute(com.carati.web.admin.StaffSession.ATTRIBUTE,
                new com.carati.web.admin.StaffSession(staffId(), "owner@carati.local", "OWNER"));
        mvc.perform(get("/admin/profile").session(session)).andExpect(status().isOk());
        mvc.perform(post("/admin/profile/password").session(session)
                        .param("currentPassword", "WrongOne1")
                        .param("newPassword", "Another123")
                        .param("confirmPassword", "Another123"))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors("passwordForm", "currentPassword"));
    }

    @Autowired com.carati.repository.StaffUserRepository staffUsers;

    private Long staffId() {
        return staffUsers.findAll().get(0).getId();
    }
}
