package com.firstclub.membership.server;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpExchange;

import java.io.IOException;
import java.io.InputStream;
import java.util.Map;

public final class RestContext {

    private final HttpExchange exchange;
    private final Map<String, String> pathParams;
    private final Map<String, String> queryParams;
    private final ObjectMapper mapper;
    private String body;
    private boolean bodyRead;

    public RestContext(HttpExchange exchange, Map<String, String> pathParams,
                       Map<String, String> queryParams, ObjectMapper mapper) {
        this.exchange = exchange;
        this.pathParams = pathParams;
        this.queryParams = queryParams;
        this.mapper = mapper;
    }

    public String pathParam(String name) {
        return pathParams.get(name);
    }

    public long pathParamLong(String name) {
        return Long.parseLong(pathParams.get(name));
    }

    public String queryParam(String name) {
        return queryParams.get(name);
    }

    public String header(String name) {
        return exchange.getRequestHeaders().getFirst(name);
    }

    public String method() {
        return exchange.getRequestMethod();
    }

    public String body() {
        if (!bodyRead) {
            bodyRead = true;
            try (InputStream in = exchange.getRequestBody()) {
                body = new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
            } catch (IOException e) {
                throw new IllegalStateException("Failed to read request body", e);
            }
        }
        return body;
    }

    public <T> T body(Class<T> type) {
        try {
            String raw = body();
            return raw == null || raw.isBlank() ? null : mapper.readValue(raw, type);
        } catch (IOException e) {
            throw new com.firstclub.membership.exception.ValidationException("Invalid JSON body: " + e.getMessage());
        }
    }
}
