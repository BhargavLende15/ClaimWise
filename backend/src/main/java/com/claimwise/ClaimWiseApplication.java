package com.claimwise;

import java.util.TimeZone;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
@ConfigurationPropertiesScan
public class ClaimWiseApplication {

    public static void main(String[] args) {
        // Pin the JVM time zone to UTC before anything connects to the database. The app is UTC-only
        // (see application.yml), and the PostgreSQL driver forwards this zone as the connection's
        // "TimeZone" parameter, where legacy Windows/JDK names such as Asia/Calcutta are rejected.
        TimeZone.setDefault(TimeZone.getTimeZone("UTC"));
        SpringApplication.run(ClaimWiseApplication.class, args);
    }
}
