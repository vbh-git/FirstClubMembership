package com.firstclub.membership.controller;

import com.firstclub.membership.dto.CreateUserRequest;
import com.firstclub.membership.dto.EvaluationDto;
import com.firstclub.membership.dto.MembershipDto;
import com.firstclub.membership.dto.UserDto;
import com.firstclub.membership.server.Handler;
import com.firstclub.membership.server.HttpRouter;
import com.firstclub.membership.server.Response;
import com.firstclub.membership.service.MembershipService;
import com.firstclub.membership.service.TierService;
import com.firstclub.membership.service.UserService;
import com.firstclub.membership.validator.EvaluateValidator;

public final class UserController {

    public UserController(HttpRouter router, UserService users, MembershipService memberships,
                          TierService tierService, EvaluateValidator evaluateValidator) {
        router.post("/api/v1/users", ctx -> {
            CreateUserRequest request = ctx.body(CreateUserRequest.class);
            return Response.created(users.create(request));
        });
        router.get("/api/v1/users/{userId}", ctx -> {
            long userId = ctx.pathParamLong("userId");
            return Response.ok(users.get(userId));
        });
        router.get("/api/v1/users/{userId}/membership", ctx -> {
            long userId = ctx.pathParamLong("userId");
            return Response.ok(memberships.currentForUser(userId));
        });
        router.post("/api/v1/users/{userId}/tier/evaluate", ctx -> {
            long userId = ctx.pathParamLong("userId");
            evaluateValidator.validate(userId);
            EvaluationDto evaluation = tierService.evaluate(userId);
            return Response.ok(evaluation);
        });
    }
}
