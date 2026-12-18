package com.carati.service;

import com.carati.model.ActivityLog;
import com.carati.model.ActivityLog.Role;
import com.carati.repository.ActivityLogRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Writes and reads the operations history (see ActivityLog). */
@Service
public class ActivityService {

    private final ActivityLogRepository repository;

    public ActivityService(ActivityLogRepository repository) {
        this.repository = repository;
    }

    /** Joins the caller's transaction when there is one, so a failed operation leaves no history line. */
    @Transactional
    public void record(Role role, Long actorId, String actorName, String action, String details) {
        repository.save(new ActivityLog(role, actorId, actorName, action, details));
    }

    public void customer(Long customerId, String name, String action, String details) {
        record(Role.CUSTOMER, customerId, name, action, details);
    }

    public void staff(Long staffId, String email, String action, String details) {
        record(Role.STAFF, staffId, email, action, details);
    }

    @Transactional(readOnly = true)
    public List<ActivityLog> forCustomer(Long customerId) {
        return repository.findTop50ByActorRoleAndActorIdOrderByCreatedAtDescIdDesc(Role.CUSTOMER, customerId);
    }

    @Transactional(readOnly = true)
    public List<ActivityLog> forStaff(Long staffId) {
        return repository.findTop50ByActorRoleAndActorIdOrderByCreatedAtDescIdDesc(Role.STAFF, staffId);
    }

    /** The latest 200 lines, of one role or of everyone (role null). */
    @Transactional(readOnly = true)
    public List<ActivityLog> latest(Role role) {
        return role == null ? repository.findTop200ByOrderByCreatedAtDescIdDesc()
                : repository.findTop200ByActorRoleOrderByCreatedAtDescIdDesc(role);
    }
}
