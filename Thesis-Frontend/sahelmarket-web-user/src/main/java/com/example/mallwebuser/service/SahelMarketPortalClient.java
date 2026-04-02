package com.example.mallwebuser.service;

import java.net.URI;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import com.example.mallwebuser.config.SahelMarketApiProperties;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

@Service
public class SahelMarketPortalClient {

    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;
    private final SahelMarketApiProperties apiProperties;

    public SahelMarketPortalClient(RestTemplate restTemplate,
                                   ObjectMapper objectMapper,
                                   SahelMarketApiProperties apiProperties) {
        this.restTemplate = restTemplate;
        this.objectMapper = objectMapper;
        this.apiProperties = apiProperties;
    }

    public JsonNode get(String path, Map<String, Object> params, String authToken) {
        try {
            URI uri = buildUri(path, params);
            HttpHeaders headers = buildHeaders(authToken);
            HttpEntity<Void> entity = new HttpEntity<>(headers);
            ResponseEntity<String> response = restTemplate.exchange(uri, HttpMethod.GET, entity, String.class);
            return objectMapper.readTree(response.getBody());
        } catch (Exception e) {
            return objectMapper.createObjectNode();
        }
    }

    public JsonNode postForm(String path, Map<String, String> formData, String authToken) {
        try {
            URI uri = buildUri(path, null);
            HttpHeaders headers = buildHeaders(authToken);
            headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);
            MultiValueMap<String, String> body = new LinkedMultiValueMap<>();
            if (formData != null) {
                body.setAll(formData);
            }
            HttpEntity<MultiValueMap<String, String>> entity = new HttpEntity<>(body, headers);
            ResponseEntity<String> response = restTemplate.exchange(uri, HttpMethod.POST, entity, String.class);
            return objectMapper.readTree(response.getBody());
        } catch (Exception e) {
            return objectMapper.createObjectNode();
        }
    }

    public JsonNode postJson(String path, Object requestBody, String authToken) {
        try {
            URI uri = buildUri(path, null);
            HttpHeaders headers = buildHeaders(authToken);
            headers.setContentType(MediaType.APPLICATION_JSON);
            HttpEntity<Object> entity = new HttpEntity<>(requestBody, headers);
            ResponseEntity<String> response = restTemplate.exchange(uri, HttpMethod.POST, entity, String.class);
            return objectMapper.readTree(response.getBody());
        } catch (Exception e) {
            return objectMapper.createObjectNode();
        }
    }

    public Map<String, Object> asMap(JsonNode node) {
        try {
            if (node == null || node.isMissingNode() || node.isNull()) {
                return Collections.emptyMap();
            }
            return objectMapper.convertValue(node, new TypeReference<Map<String, Object>>() {});
        } catch (Exception e) {
            return Collections.emptyMap();
        }
    }

    public List<Map<String, Object>> asList(JsonNode node) {
        try {
            if (node == null || node.isMissingNode() || node.isNull()) {
                return Collections.emptyList();
            }
            return objectMapper.convertValue(node, new TypeReference<List<Map<String, Object>>>() {});
        } catch (Exception e) {
            return Collections.emptyList();
        }
    }

    public String getBaseUrl() {
        return apiProperties.getBaseUrl();
    }

    private URI buildUri(String path, Map<String, Object> params) {
        String baseUrl = apiProperties.getBaseUrl();
        if (baseUrl == null || baseUrl.trim().isEmpty()) {
            baseUrl = "http://localhost:8085";
        }
        String normalizedBase = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        String normalizedPath = path.startsWith("/") ? path : "/" + path;
        UriComponentsBuilder builder = UriComponentsBuilder.fromHttpUrl(normalizedBase + normalizedPath);
        if (params != null) {
            for (Map.Entry<String, Object> entry : params.entrySet()) {
                if (entry.getValue() != null) {
                    builder.queryParam(entry.getKey(), entry.getValue());
                }
            }
        }
        return builder.build(true).toUri();
    }

    private HttpHeaders buildHeaders(String authToken) {
        HttpHeaders headers = new HttpHeaders();
        headers.setAccept(Collections.singletonList(MediaType.APPLICATION_JSON));
        if (authToken != null && !authToken.trim().isEmpty()) {
            headers.set(apiProperties.getTokenHeader(), authToken);
        }
        return headers;
    }
}
