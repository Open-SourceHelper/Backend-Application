package com.neurosync.kinemo.clinicalguidanceroutine.interfaces.rest;

import com.neurosync.kinemo.iam.infrastructure.authorization.sfs.model.IamAuthentication;
import com.neurosync.kinemo.infrastructure.integration.CareAccountLinksService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.util.List;

/** Manages professional assignments authorized by the child owner. */
@RestController
@RequestMapping("/api/v1/children/{childId}/professionals")
@Tag(name = "Child Professionals", description = "BC04: professional assignments authorized by the child owner")
public class ChildProfessionalsController {
    private final CareAccountLinksService links;

    public ChildProfessionalsController(CareAccountLinksService links) {
        this.links = links;
    }

    @GetMapping
    public List<CareAccountLinksService.Professional> list(IamAuthentication actor, @PathVariable Long childId) {
        return links.professionals(actor, childId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void link(IamAuthentication actor, @PathVariable Long childId,
            @Valid @RequestBody CareAccountLinksService.LinkRequest request) {
        links.link(actor, childId, request);
    }

    @DeleteMapping("/{accountId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void unlink(IamAuthentication actor, @PathVariable Long childId, @PathVariable Long accountId) {
        links.unlink(actor, childId, accountId);
    }
}
