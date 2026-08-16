package com.firstclub.membership.server;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class HttpRouter {

    private record Route(String method, Pattern pattern, List<String> paramNames, Handler handler) {
    }

    private final List<Route> routes = new ArrayList<>();

    public HttpRouter get(String path, Handler handler) {
        return add("GET", path, handler);
    }

    public HttpRouter post(String path, Handler handler) {
        return add("POST", path, handler);
    }

    public HttpRouter patch(String path, Handler handler) {
        return add("PATCH", path, handler);
    }

    private HttpRouter add(String method, String path, Handler handler) {
        List<String> names = new ArrayList<>();
        Matcher matcher = Pattern.compile("\\{([^}]+)\\}").matcher(path);
        StringBuilder regex = new StringBuilder("^");
        int last = 0;
        while (matcher.find()) {
            regex.append(Pattern.quote(path.substring(last, matcher.start())));
            regex.append("([^/]+)");
            names.add(matcher.group(1));
            last = matcher.end();
        }
        regex.append(Pattern.quote(path.substring(last))).append("$");
        routes.add(new Route(method, Pattern.compile(regex.toString()), names, handler));
        return this;
    }

    public Match match(String method, String path) {
        for (Route route : routes) {
            if (!route.method().equals(method)) {
                continue;
            }
            Matcher matcher = route.pattern().matcher(path);
            if (matcher.matches()) {
                Map<String, String> params = new HashMap<>();
                for (int i = 0; i < route.paramNames().size(); i++) {
                    params.put(route.paramNames().get(i), matcher.group(i + 1));
                }
                return new Match(route.handler(), params);
            }
        }
        return null;
    }

    public record Match(Handler handler, Map<String, String> pathParams) {
    }
}
