package com.claimwise.identity.web;

import com.claimwise.identity.domain.RoleName;
import com.claimwise.identity.repository.UserRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/staff")
@Tag(name = "Staff directory")
public class StaffController {

    private final UserRepository userRepository;

    public StaffController(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @GetMapping("/officers")
    @PreAuthorize("hasAnyRole('CLAIM_OFFICER', 'ADMIN')")
    @Transactional(readOnly = true)
    @Operation(summary = "List active claim officers for assignment")
    public List<UserSummaryResponse> listOfficers() {
        return userRepository.findByRole_NameAndEnabledTrueOrderByFirstNameAscLastNameAsc(RoleName.CLAIM_OFFICER)
                .stream()
                .map(UserSummaryResponse::from)
                .toList();
    }

    @GetMapping("/investigators")
    @PreAuthorize("hasAnyRole('CLAIM_OFFICER', 'ADMIN')")
    @Transactional(readOnly = true)
    @Operation(summary = "List active investigators for assignment")
    public List<UserSummaryResponse> listInvestigators() {
        return userRepository.findByRole_NameAndEnabledTrueOrderByFirstNameAscLastNameAsc(RoleName.INVESTIGATOR)
                .stream()
                .map(UserSummaryResponse::from)
                .toList();
    }

    @GetMapping("/customers")
    @PreAuthorize("hasRole('ADMIN')")
    @Transactional(readOnly = true)
    @Operation(summary = "List active customers for policy issuance")
    public List<UserSummaryResponse> listCustomers() {
        return userRepository.findByRole_NameAndEnabledTrueOrderByFirstNameAscLastNameAsc(RoleName.CUSTOMER)
                .stream()
                .map(UserSummaryResponse::from)
                .toList();
    }
}
