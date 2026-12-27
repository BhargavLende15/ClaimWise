package com.claimwise.identity.config;

import com.claimwise.identity.domain.Role;
import com.claimwise.identity.domain.RoleName;
import com.claimwise.identity.domain.User;
import com.claimwise.identity.repository.RoleRepository;
import com.claimwise.identity.repository.UserRepository;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Order(1)
@Profile("!prod")
public class DemoDataSeeder implements ApplicationRunner {

    public static final String PASSWORD = "ClaimWise#2026";
    public static final String CUSTOMER_EMAIL = "customer@claimwise.test";
    public static final String OFFICER_EMAIL = "officer@claimwise.test";
    public static final String INVESTIGATOR_EMAIL = "investigator@claimwise.test";
    public static final String ADMIN_EMAIL = "admin@claimwise.test";

    private static final Logger log = LoggerFactory.getLogger(DemoDataSeeder.class);

    private final RoleRepository roleRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public DemoDataSeeder(RoleRepository roleRepository, UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.roleRepository = roleRepository;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        Map<RoleName, String> descriptions = Map.of(
                RoleName.CUSTOMER, "Policyholder who submits and tracks insurance claims",
                RoleName.CLAIM_OFFICER, "Reviews claims, assigns work, and records decisions",
                RoleName.INVESTIGATOR, "Investigates claims that require additional scrutiny",
                RoleName.ADMIN, "Administers users and platform access"
        );
        descriptions.forEach((name, description) -> roleRepository.findByName(name)
                .orElseGet(() -> roleRepository.save(new Role(name, description))));

        seedUser(CUSTOMER_EMAIL, "Casey", "Customer", RoleName.CUSTOMER);
        seedUser(OFFICER_EMAIL, "Owen", "Officer", RoleName.CLAIM_OFFICER);
        seedUser(INVESTIGATOR_EMAIL, "Indira", "Investigator", RoleName.INVESTIGATOR);
        seedUser(ADMIN_EMAIL, "Avery", "Admin", RoleName.ADMIN);
        log.info("Demo identity data is ready for local development");
    }

    private void seedUser(String email, String firstName, String lastName, RoleName roleName) {
        if (userRepository.existsByEmail(email)) {
            return;
        }
        Role role = roleRepository.findByName(roleName)
                .orElseThrow(() -> new IllegalStateException(roleName + " role is not configured"));
        userRepository.save(new User(email, passwordEncoder.encode(PASSWORD), firstName, lastName, role));
    }
}
