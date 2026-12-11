package com.skillswap.backend.admin;

import com.skillswap.backend.admin.dto.AdminDtos.BlockView;
import com.skillswap.backend.admin.dto.AdminDtos.ReportView;
import com.skillswap.backend.admin.dto.AdminDtos.ResolveBody;
import com.skillswap.backend.admin.dto.AdminDtos.ResolveResult;
import com.skillswap.backend.admin.dto.AdminDtos.UnblockBody;
import com.skillswap.backend.admin.dto.AdminDtos.UnblockResult;
import com.skillswap.backend.request.CurrentUserService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Administrator API (SecurityConfig already limits /api/admin/** to the ADMIN role).
 *   GET  /api/admin/reports?status=OPEN|RESOLVED        reports to review (default OPEN)
 *   POST /api/admin/reports/{id}/resolve  {action, note}  DISMISSED, OFFER_HIDDEN or USER_BLOCKED
 *   GET  /api/admin/blocks                               active blocks
 *   POST /api/admin/blocks/{id}/unblock   {reason}       reverse a block
 */
@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final AdminService service;
    private final CurrentUserService currentUser;

    public AdminController(AdminService service, CurrentUserService currentUser) {
        this.service = service;
        this.currentUser = currentUser;
    }

    @GetMapping("/reports")
    public List<ReportView> reports(@RequestParam(required = false) String status) {
        return service.reports(currentUser.currentUserId(), status);
    }

    @PostMapping("/reports/{id}/resolve")
    public ResolveResult resolve(@PathVariable Integer id, @Valid @RequestBody ResolveBody body) {
        Integer me = currentUser.currentUserId();
        ReportView report = service.resolve(me, id, body.action(), body.note());
        return new ResolveResult(messageFor(body.action()), report);
    }

    @GetMapping("/blocks")
    public List<BlockView> blocks() {
        return service.blocks(currentUser.currentUserId());
    }

    @PostMapping("/blocks/{id}/unblock")
    public UnblockResult unblock(@PathVariable Integer id, @Valid @RequestBody UnblockBody body) {
        service.unblock(currentUser.currentUserId(), id, body.reason());
        return new UnblockResult("The user is unblocked. Offers hidden by the block are shown again.");
    }

    private static String messageFor(String action) {
        return switch (action) {
            case "OFFER_HIDDEN" -> "The offer is hidden and its pending requests are cancelled.";
            case "USER_BLOCKED" -> "The user is blocked. Active requests are cancelled and offers are hidden.";
            default -> "The report is dismissed.";
        };
    }
}
