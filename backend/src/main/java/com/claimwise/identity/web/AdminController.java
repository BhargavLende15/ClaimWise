package com.claimwise.identity.web;

import com.claimwise.identity.service.UserService;
import com.claimwise.security.UserPrincipal;
import com.claimwise.shared.web.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin")
@Validated
@Tag(name = "Administration")
public class AdminController {

    private final UserService userService;

    public AdminController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/home")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Administrator workspace summary")
    public WorkspaceHomeResponse home(@AuthenticationPrincipal UserPrincipal principal) {
        return new WorkspaceHomeResponse(
                "Administrator workspace",
                "Your administrator workspace is ready. You can review registered users from this phase.",
                principal.getRole()
        );
    }

    @GetMapping("/users")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "List users")
    public PageResponse<UserResponse> users(
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size
    ) {
        return userService.list(PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt")));
    }
}
