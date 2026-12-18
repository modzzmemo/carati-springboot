package com.carati.web.shop;

import com.carati.service.ContactService;
import com.carati.web.form.ContactForm;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class ContactController {

    private final ContactService contactService;

    public ContactController(ContactService contactService) {
        this.contactService = contactService;
    }

    @GetMapping("/contact")
    public String contact(Model model) {
        model.addAttribute("contactForm", new ContactForm());
        return "shop/contact";
    }

    @PostMapping("/contact")
    public String send(@Valid @ModelAttribute("contactForm") ContactForm form, BindingResult result,
                       RedirectAttributes redirect) {
        if (result.hasErrors()) {
            return "shop/contact";
        }
        contactService.send(form);
        redirect.addFlashAttribute("success", "Thank you, " + form.getName().trim() + ". We will reply soon.");
        return "redirect:/contact";
    }
}
