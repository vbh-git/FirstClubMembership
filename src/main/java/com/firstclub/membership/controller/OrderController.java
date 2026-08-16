package com.firstclub.membership.controller;

import com.firstclub.membership.dto.CreateOrderRequest;
import com.firstclub.membership.server.HttpRouter;
import com.firstclub.membership.server.Response;
import com.firstclub.membership.service.OrderService;

public final class OrderController {

    public OrderController(HttpRouter router, OrderService orders) {
        router.post("/api/v1/orders", ctx -> {
            CreateOrderRequest request = ctx.body(CreateOrderRequest.class);
            String key = ctx.header("Idempotency-Key");
            return Response.created(orders.create(request, key));
        });
    }
}
