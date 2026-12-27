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
@RequestMapping("/api/v1/officer")
@Tag(name = "Claim officer workspace")
public class OfficerWorkspaceController {

    @GetMapping("/home")
    @PreAuthorize("hasRole('CLAIM_OFFICER')")
    @Operation(summary = "Claim officer workspace summary")
    public WorkspaceHomeResponse home(@AuthenticationPrincipal UserPrincipal principal) {
        return new WorkspaceHomeResponse(
                "Claim officer workspace",
                "Your claim officer workspace is ready. Assigned claim queues will appear here in the next phase.",
                principal.getRole()
        );
    }
}
