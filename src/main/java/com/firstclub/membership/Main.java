package com.firstclub.membership;

import com.firstclub.membership.config.App;

public final class Main {

    private Main() {
    }

    public static void main(String[] args) {
        App app = new App();
        app.start();
        System.out.println("FirstClub membership API running at http://localhost:" + App.PORT + "/api");
        System.out.println("H2 DB: url=" + App.JDBC_URL + " user=" + App.JDBC_USER + " password='" + App.JDBC_PASSWORD + "'");
        System.out.println("H2 console: http://localhost:" + App.H2_CONSOLE_PORT + "  (login with the JDBC url/user/password above)");
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            app.stop();
            System.out.println("Server stopped; ports " + App.PORT + " (API) and " + App.H2_CONSOLE_PORT + " (H2) released");
        }));
    }
}
