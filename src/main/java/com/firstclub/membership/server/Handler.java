package com.firstclub.membership.server;

@FunctionalInterface
public interface Handler {
    Response handle(RestContext context) throws Exception;
}
