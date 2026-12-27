package com.claimwise.identity.repository;

import com.claimwise.identity.domain.Role;
import com.claimwise.identity.domain.RoleName;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RoleRepository extends JpaRepository<Role, UUID> {

    Optional<Role> findByName(RoleName name);
}
