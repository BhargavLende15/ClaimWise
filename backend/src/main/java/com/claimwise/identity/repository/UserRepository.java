package com.claimwise.identity.repository;

import com.claimwise.identity.domain.RoleName;
import com.claimwise.identity.domain.User;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRepository extends JpaRepository<User, UUID> {

    Optional<User> findByEmail(String email);

    boolean existsByEmail(String email);

    List<User> findByRole_NameAndEnabledTrueOrderByFirstNameAscLastNameAsc(RoleName roleName);
}
