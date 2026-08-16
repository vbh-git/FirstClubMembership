package com.firstclub.membership.server;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.firstclub.membership.dto.ErrorDto;
import com.firstclub.membership.exception.ApiException;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.Executors;

public final class RestServer {

    private final ObjectMapper mapper;
    private final HttpRouter router;
    private final int port;
    private HttpServer server;

    public RestServer(int port, ObjectMapper mapper, HttpRouter router) {
        this.port = port;
        this.mapper = mapper;
        this.router = router;
    }

    public void start() {
        try {
            server = HttpServer.create(new InetSocketAddress(port), 0);
            server.createContext("/", this::dispatch);
            server.setExecutor(Executors.newFixedThreadPool(16));
            server.start();
        } catch (java.net.BindException e) {
            throw new IllegalStateException("API port " + port + " is already in use. Stop the running "
                    + "instance first, or free the port (lsof -nP -iTCP:" + port + " -sTCP:LISTEN), "
                    + "or start with a different PORT env var.", e);
        } catch (IOException e) {
            throw new IllegalStateException("Failed to start HTTP server on port " + port, e);
        }
    }

    public void stop() {
        if (server != null) {
            server.stop(0);
            server = null;
        }
    }

    private void dispatch(HttpExchange exchange) {
        String method = exchange.getRequestMethod();
        String path = exchange.getRequestURI().getPath();
        try {
            if ("OPTIONS".equalsIgnoreCase(method)) {
                send(exchange, 204, null);
                return;
            }
            HttpRouter.Match match = router.match(method, path);
            if (match == null) {
                send(exchange, 404, new ErrorDto("No route for " + method + " " + path, 404));
                return;
            }
            RestContext context = new RestContext(exchange, match.pathParams(), parseQuery(exchange), mapper);
            Response response = match.handler().handle(context);
            send(exchange, response.status(), response.body());
        } catch (ApiException e) {
            send(exchange, e.status(), new ErrorDto(e.getMessage(), e.status()));
        } catch (Exception e) {
            e.printStackTrace();
            send(exchange, 500, new ErrorDto("Internal server error", 500));
        }
    }

    private Map<String, String> parseQuery(HttpExchange exchange) {
        Map<String, String> params = new HashMap<>();
        String query = exchange.getRequestURI().getQuery();
        if (query == null) {
            return params;
        }
        for (String pair : query.split("&")) {
            int eq = pair.indexOf('=');
            if (eq > 0) {
                params.put(pair.substring(0, eq), java.net.URLDecoder.decode(pair.substring(eq + 1), StandardCharsets.UTF_8));
            }
        }
        return params;
    }

    private void send(HttpExchange exchange, int status, Object body) {
        try {
            byte[] bytes = body == null ? new byte[0] : mapper.writeValueAsBytes(body);
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
            exchange.getResponseHeaders().set("Access-Control-Allow-Methods", "GET, POST, PATCH, DELETE, OPTIONS");
            exchange.getResponseHeaders().set("Access-Control-Allow-Headers", "Content-Type, Idempotency-Key");
            exchange.sendResponseHeaders(status, bytes.length == 0 ? -1 : bytes.length);
            if (bytes.length > 0) {
                try (OutputStream out = exchange.getResponseBody()) {
                    out.write(bytes);
                }
            }
        } catch (IOException e) {
            e.printStackTrace();
        } finally {
            exchange.close();
        }
    }
}
