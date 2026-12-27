package com.claimwise.identity.web;

import com.claimwise.security.UserPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/customer")
@Tag(name = "Customer workspace")
public class CustomerWorkspaceController {

    @GetMapping("/home")
    @PreAuthorize("hasRole('CUSTOMER')")
    @Operation(summary = "Customer workspace summary")
    public WorkspaceHomeResponse home(@AuthenticationPrincipal UserPrincipal principal) {
        return new WorkspaceHomeResponse(
                "Customer workspace",
                "Your customer workspace is ready. Policy and claim tools will appear here as those modules are delivered.",
                principal.getRole()
        );
    }
}
