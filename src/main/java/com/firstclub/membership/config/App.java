package com.firstclub.membership.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.firstclub.membership.controller.MembershipController;
import com.firstclub.membership.controller.OrderController;
import com.firstclub.membership.controller.PlanController;
import com.firstclub.membership.controller.UserController;
import com.firstclub.membership.db.DbInitializer;
import com.firstclub.membership.infra.DataSourceFactory;
import com.firstclub.membership.infra.JdbcTemplate;
import com.firstclub.membership.infra.JdbcTransactionTemplate;
import com.firstclub.membership.infra.TransactionTemplate;
import com.firstclub.membership.repository.BenefitRepository;
import com.firstclub.membership.repository.JdbcBenefitRepository;
import com.firstclub.membership.repository.JdbcMembershipRepository;
import com.firstclub.membership.repository.JdbcOrderRepository;
import com.firstclub.membership.repository.JdbcPlanRepository;
import com.firstclub.membership.repository.JdbcTierRepository;
import com.firstclub.membership.repository.JdbcUserRepository;
import com.firstclub.membership.repository.MembershipRepository;
import com.firstclub.membership.repository.OrderRepository;
import com.firstclub.membership.repository.PlanRepository;
import com.firstclub.membership.repository.TierRepository;
import com.firstclub.membership.repository.UserRepository;
import com.firstclub.membership.scheduler.JobScheduler;
import com.firstclub.membership.scheduler.MembershipExpiryJob;
import com.firstclub.membership.scheduler.TierMaintenanceJob;
import com.firstclub.membership.server.HttpRouter;
import com.firstclub.membership.server.RestServer;
import com.firstclub.membership.service.BenefitService;
import com.firstclub.membership.service.MembershipService;
import com.firstclub.membership.service.OrderService;
import com.firstclub.membership.service.PlanService;
import com.firstclub.membership.service.TierService;
import com.firstclub.membership.service.UserService;
import com.firstclub.membership.tier.CohortEvaluator;
import com.firstclub.membership.tier.OrderCountEvaluator;
import com.firstclub.membership.tier.OrderValueEvaluator;
import com.firstclub.membership.tier.TierEvaluator;
import com.firstclub.membership.validator.CreateOrderValidator;
import com.firstclub.membership.validator.CreateUserValidator;
import com.firstclub.membership.validator.EvaluateValidator;
import com.firstclub.membership.validator.SubscribeValidator;
import com.firstclub.membership.validator.TierChangeValidator;

import javax.sql.DataSource;

public final class App {

    public static final int PORT = Integer.parseInt(System.getenv().getOrDefault("PORT", "8080"));
    public static final int H2_CONSOLE_PORT = Integer.parseInt(System.getenv().getOrDefault("H2_CONSOLE_PORT", "8082"));
    public static final long SCHEDULER_INTERVAL_SECONDS =
            Long.parseLong(System.getenv().getOrDefault("SCHEDULER_INTERVAL_SECONDS", "10"));
    public static final String JDBC_URL = com.firstclub.membership.infra.DataSourceFactory.JDBC_URL;
    public static final String JDBC_USER = com.firstclub.membership.infra.DataSourceFactory.USERNAME;
    public static final String JDBC_PASSWORD = com.firstclub.membership.infra.DataSourceFactory.PASSWORD;

    private final DataSource dataSource;
    private final JdbcTransactionTemplate tx;
    private final ObjectMapper mapper;
    private final RestServer server;
    private final org.h2.tools.Server h2Console;
    private JobScheduler scheduler;

    public App() {
        this.dataSource = DataSourceFactory.inMemory();
        this.tx = new JdbcTransactionTemplate(dataSource);
        this.mapper = new ObjectMapper()
                .findAndRegisterModules()
                .disable(com.fasterxml.jackson.databind.SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        DbInitializer.initialize(dataSource);
        this.h2Console = startH2Console();

        JdbcTemplate jdbc = new JdbcTemplate(tx);
        UserRepository users = new JdbcUserRepository(jdbc);
        PlanRepository plans = new JdbcPlanRepository(jdbc);
        TierRepository tiers = new JdbcTierRepository(jdbc);
        BenefitRepository benefits = new JdbcBenefitRepository(jdbc);
        MembershipRepository memberships = new JdbcMembershipRepository(jdbc);
        OrderRepository orders = new JdbcOrderRepository(jdbc);

        TierEvaluator tierEvaluator = new TierEvaluator(tiers, java.util.List.of(
                new OrderCountEvaluator(), new OrderValueEvaluator(), new CohortEvaluator()));

        CreateUserValidator createUserValidator = new CreateUserValidator();
        SubscribeValidator subscribeValidator = new SubscribeValidator(users, plans, tiers, memberships, orders, tierEvaluator);
        CreateOrderValidator createOrderValidator = new CreateOrderValidator(users);
        TierChangeValidator tierChangeValidator = new TierChangeValidator(tiers);
        EvaluateValidator evaluateValidator = new EvaluateValidator(users);

        TierService tierService = new TierService(tiers, users, orders, memberships, tierEvaluator, tx);
        UserService userService = new UserService(users, createUserValidator, tx);
        PlanService planService = new PlanService(plans, tiers, benefits, tx);
        MembershipService membershipService = new MembershipService(memberships, users, plans, tiers, orders,
                tierEvaluator, tierService, subscribeValidator, tierChangeValidator, tx);
        OrderService orderService = new OrderService(orders, createOrderValidator, tierService, tx);
        BenefitService benefitService = new BenefitService(memberships, benefits, tx);

        HttpRouter router = new HttpRouter();
        new UserController(router, userService, membershipService, tierService, evaluateValidator);
        new PlanController(router, planService);
        new MembershipController(router, membershipService, benefitService);
        new OrderController(router, orderService);

        this.server = new RestServer(PORT, mapper, router);

        this.scheduler = new JobScheduler(SCHEDULER_INTERVAL_SECONDS, java.util.List.of(
                new TierMaintenanceJob(memberships, users, orders, tiers, tierEvaluator, tx),
                new MembershipExpiryJob(memberships, tx)));
    }

    public void start() {
        server.start();
    }

    public void stop() {
        scheduler.stop();
        server.stop();
        if (h2Console != null) {
            h2Console.stop();
        }
    }

    private org.h2.tools.Server startH2Console() {
        try {
            return org.h2.tools.Server.createWebServer("-webPort", String.valueOf(H2_CONSOLE_PORT)).start();
        } catch (Exception e) {
            System.out.println("H2 console not started: " + e.getMessage()
                    + ". Free the port or set H2_CONSOLE_PORT to use it.");
            return null;
        }
    }
}
