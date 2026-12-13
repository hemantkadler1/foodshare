package com.foodshare.audit;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuditService {
    private final AuditLogRepository auditLogRepository;

    public AuditService(AuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    @Transactional
    public void record(Long collegeId, Long actorUserId, String actorEmail, String action,
                       String entityType, String entityId, String details) {
        AuditLog log = new AuditLog();
        log.setCollegeId(collegeId);
        log.setActorUserId(actorUserId);
        log.setActorEmail(actorEmail);
        log.setAction(action);
        log.setEntityType(entityType);
        log.setEntityId(entityId);
        log.setDetails(details);
        auditLogRepository.save(log);
    }

    @Transactional(readOnly = true)
    public Page<AuditLog> getLogs(Long collegeId, Pageable pageable) {
        if (collegeId != null) {
            return auditLogRepository.findByCollegeIdOrderByCreatedAtDesc(collegeId, pageable);
        }
        return auditLogRepository.findAllByOrderByCreatedAtDesc(pageable);
    }
}
