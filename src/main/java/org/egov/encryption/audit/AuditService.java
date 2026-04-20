package org.egov.encryption.audit;

import com.fasterxml.jackson.databind.JsonNode;
import org.egov.common.contract.request.RequestInfo;
import org.springframework.stereotype.Service;

/**
 * Stub replacement for enc-client's AuditService.
 * No-op: all audit calls are silently discarded for demo deployment.
 */
@Service
public class AuditService {
    public void audit(JsonNode data, String tenantId, String key, RequestInfo requestInfo) {
        // No-op for demo
    }
}
