package com.carati.service;

import com.carati.model.ContactMessage;
import com.carati.repository.ContactMessageRepository;
import com.carati.web.form.ContactForm;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Messages from the Contact page: saved, and emailed to the shop in the background. */
@Service
public class ContactService {

    private final ContactMessageRepository repository;
    private final ApplicationEventPublisher events;

    public ContactService(ContactMessageRepository repository, ApplicationEventPublisher events) {
        this.repository = repository;
        this.events = events;
    }

    @Transactional
    public ContactMessage send(ContactForm form) {
        ContactMessage saved = repository.save(new ContactMessage(form.getName().trim(), form.getEmail().trim(),
                form.getSubject().trim(), form.getMessage().trim()));
        events.publishEvent(new ContactMessageEvent(saved.getName(), saved.getEmail(), saved.getSubject(),
                saved.getMessage()));
        return saved;
    }

    @Transactional(readOnly = true)
    public List<ContactMessage> list() {
        return repository.findAllByOrderByCreatedAtDesc();
    }

    @Transactional
    public void toggleHandled(Long id) {
        repository.findById(id).ifPresent(m -> m.setHandled(!m.isHandled()));
    }
}
