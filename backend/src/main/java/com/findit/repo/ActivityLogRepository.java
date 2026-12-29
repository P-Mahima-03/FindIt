package com.findit.repo;

import com.findit.model.ActivityLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface ActivityLogRepository extends JpaRepository<ActivityLog, Long> {
    List<ActivityLog> findTop15ByOrderByCreatedAtDesc();
    List<ActivityLog> findTop50ByOrderByCreatedAtDesc();
    List<ActivityLog> findTop50ByActionInOrderByCreatedAtDesc(Collection<String> actions);
}
