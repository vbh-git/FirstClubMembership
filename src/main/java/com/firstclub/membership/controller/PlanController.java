package com.firstclub.membership.controller;

import com.firstclub.membership.server.HttpRouter;
import com.firstclub.membership.server.Response;
import com.firstclub.membership.service.PlanService;

public final class PlanController {

    public PlanController(HttpRouter router, PlanService plans) {
        router.get("/api/v1/plans", ctx -> Response.ok(plans.listPlans()));
        router.get("/api/v1/plans/{planId}", ctx -> Response.ok(plans.getPlan(ctx.pathParamLong("planId"))));
        router.get("/api/v1/tiers", ctx -> Response.ok(plans.listTiers()));
    }
}
