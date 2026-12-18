package com.carati.repository;

import com.carati.model.ActivityLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ActivityLogRepository extends JpaRepository<ActivityLog, Long> {

    List<ActivityLog> findTop200ByOrderByCreatedAtDescIdDesc();

    List<ActivityLog> findTop200ByActorRoleOrderByCreatedAtDescIdDesc(ActivityLog.Role role);

    List<ActivityLog> findTop50ByActorRoleAndActorIdOrderByCreatedAtDescIdDesc(ActivityLog.Role role, Long actorId);
}
