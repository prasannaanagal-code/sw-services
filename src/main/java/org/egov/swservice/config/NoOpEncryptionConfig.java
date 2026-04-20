package org.egov.swservice.config;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.egov.common.contract.request.RequestInfo;
import org.egov.encryption.EncryptionService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.io.IOException;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Provides a no-op EncryptionService bean.
 * All encrypt/decrypt are transparent pass-throughs for this demo deployment.
 */
@Slf4j
@Configuration
@RequiredArgsConstructor
public class NoOpEncryptionConfig {

    private final ObjectMapper objectMapper;

    @Bean
    public EncryptionService encryptionService() {
        log.warn("=== DEMO MODE: No-Op EncryptionService active. Data is NOT encrypted. ===");
        return new EncryptionService() {
            @Override
            public JsonNode encryptJson(Object obj, String key, String tenantId) {
                return objectMapper.valueToTree(obj);
            }
            @Override
            @SuppressWarnings("unchecked")
            public <E, P> P encryptJson(Object obj, String key, String tenantId, Class<E> type) throws IOException {
                return (P) objectMapper.readValue(objectMapper.writeValueAsString(obj), type);
            }
            @Override
            public JsonNode decryptJson(RequestInfo r, Object obj, String key, String purpose) {
                return objectMapper.valueToTree(obj);
            }
            @Override
            @SuppressWarnings("unchecked")
            public <E, P> P decryptJson(RequestInfo r, Object obj, String key, String purpose, Class<E> type) throws IOException {
                return (P) objectMapper.readValue(objectMapper.writeValueAsString(obj), type);
            }
            @Override
            public String encryptValue(Object v, String key) throws IOException {
                return objectMapper.writeValueAsString(v);
            }
            @Override
            public String encryptValue(Object v, String key, String tenantId) throws IOException {
                return objectMapper.writeValueAsString(v);
            }
            @Override
            public List<String> encryptValue(List<Object> values, String key, String tenantId) {
                return values.stream().map(v -> {
                    try { return objectMapper.writeValueAsString(v); }
                    catch (Exception e) { return String.valueOf(v); }
                }).collect(Collectors.toList());
            }
        };
    }
}
