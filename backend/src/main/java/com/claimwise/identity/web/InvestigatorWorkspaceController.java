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
@RequestMapping("/api/v1/investigator")
@Tag(name = "Investigator workspace")
public class InvestigatorWorkspaceController {

    @GetMapping("/home")
    @PreAuthorize("hasRole('INVESTIGATOR')")
    @Operation(summary = "Investigator workspace summary")
    public WorkspaceHomeResponse home(@AuthenticationPrincipal UserPrincipal principal) {
        return new WorkspaceHomeResponse(
                "Investigator workspace",
                "Your investigator workspace is ready. Investigation cases will appear here as that workflow is delivered.",
                principal.getRole()
        );
    }
}
