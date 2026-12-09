package com.campusconnect.common.port;

import com.campusconnect.common.audit.AuditEvent;

public interface AuditPort {

    void record(AuditEvent event);
}
