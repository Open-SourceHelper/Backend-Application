package com.neurosync.kinemo.child.interfaces.rest;

import com.neurosync.kinemo.iam.infrastructure.authorization.sfs.model.IamAuthentication;
import com.neurosync.kinemo.infrastructure.integration.CareAccountLinksService;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.*;
import java.util.List;

/** Lists pending invitations for the authenticated caregiver. */
@RestController
@RequestMapping("/api/v1/care-invitations")
@Tag(name = "Care Networks", description = "BC02: child care network invitations, members and permissions")
public class CareInvitationsController {
    private final CareAccountLinksService links;

    public CareInvitationsController(CareAccountLinksService links) {
        this.links = links;
    }

    @GetMapping
    public List<CareAccountLinksService.Invitation> list(IamAuthentication actor) {
        return links.invitations(actor);
    }
}
