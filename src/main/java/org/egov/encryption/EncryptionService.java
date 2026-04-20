package org.egov.encryption;

import com.fasterxml.jackson.databind.JsonNode;
import org.egov.common.contract.request.RequestInfo;

import java.io.IOException;
import java.util.List;

/**
 * Stub replacement for enc-client's EncryptionService interface.
 * All operations are pass-through (no actual encryption) for demo deployment.
 */
public interface EncryptionService {
    JsonNode encryptJson(Object plaintextJson, String key, String tenantId) throws IOException;
    <E, P> P encryptJson(Object plaintextJson, String key, String tenantId, Class<E> valueType) throws IOException;
    JsonNode decryptJson(RequestInfo requestInfo, Object ciphertextJson, String key, String purpose) throws IOException;
    <E, P> P decryptJson(RequestInfo requestInfo, Object ciphertextJson, String key, String purpose, Class<E> valueType) throws IOException;
    String encryptValue(Object value, String key) throws IOException;
    String encryptValue(Object value, String key, String tenantId) throws IOException;
    List<String> encryptValue(List<Object> values, String key, String tenantId) throws IOException;
}
