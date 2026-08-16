package com.firstclub.membership.controller;

import com.firstclub.membership.dto.SubscribeRequest;
import com.firstclub.membership.dto.TierChangeRequest;
import com.firstclub.membership.server.HttpRouter;
import com.firstclub.membership.server.Response;
import com.firstclub.membership.service.BenefitService;
import com.firstclub.membership.service.MembershipService;

public final class MembershipController {

    public MembershipController(HttpRouter router, MembershipService memberships, BenefitService benefits) {
        router.post("/api/v1/memberships", ctx -> {
            SubscribeRequest request = ctx.body(SubscribeRequest.class);
            String key = ctx.header("Idempotency-Key");
            return Response.created(memberships.subscribe(request, key));
        });
        router.patch("/api/v1/memberships/{membershipId}/tier", ctx -> {
            TierChangeRequest request = ctx.body(TierChangeRequest.class);
            return Response.ok(memberships.changeTier(ctx.pathParamLong("membershipId"), request));
        });
        router.post("/api/v1/memberships/{membershipId}/cancel", ctx ->
                Response.ok(memberships.cancel(ctx.pathParamLong("membershipId"))));
        router.get("/api/v1/memberships/{membershipId}/benefits", ctx ->
                Response.ok(benefits.forMembership(ctx.pathParamLong("membershipId"))));
    }
}
