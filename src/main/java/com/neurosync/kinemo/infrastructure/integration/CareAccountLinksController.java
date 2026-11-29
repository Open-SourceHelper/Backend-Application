package com.neurosync.kinemo.infrastructure.integration;

import com.neurosync.kinemo.iam.infrastructure.authorization.sfs.model.IamAuthentication;
import com.neurosync.kinemo.iam.domain.model.aggregates.User;
import com.neurosync.kinemo.iam.domain.repositories.UserRepository;
import com.neurosync.kinemo.child.application.ChildProfiles;
import com.neurosync.kinemo.child.infrastructure.persistence.jpa.repositories.ChildPersistenceRepository;
import com.neurosync.kinemo.child.domain.model.valueobjects.InvitationStatus;
import com.neurosync.kinemo.clinicalguidanceroutine.infrastructure.access.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.util.*;

/** Connects authenticated IAM accounts with existing BC02 invitations and BC04 assignments. */
@RestController @RequestMapping("/api/v1") @Transactional
public class CareAccountLinksController {
    private final ChildProfiles children; private final ChildPersistenceRepository persistence;
    private final UserRepository users; private final SpringDataProfessionalAssignmentRepository assignments;
    public CareAccountLinksController(ChildProfiles children, ChildPersistenceRepository persistence, UserRepository users, SpringDataProfessionalAssignmentRepository assignments) {
        this.children = children; this.persistence = persistence; this.users = users; this.assignments = assignments;
    }
    public record Invitation(Long childId, Long invitationId, String childName) {}
    @GetMapping("/care-invitations") @Transactional(readOnly = true)
    public List<Invitation> invitations(IamAuthentication actor) {
        if (actor.account().getRole() != User.Role.CAREGIVER) return List.of();
        var now = LocalDateTime.now();
        return persistence.findInvitedChildren(actor.verifiedEmail(), now).stream().flatMap(child -> child.getCareNetwork().getInvitations().stream()
            .filter(i -> i.getInviteeEmail().equalsIgnoreCase(actor.verifiedEmail()) && i.getStatus() == InvitationStatus.PENDING && i.getExpiresAt().isAfter(now))
            .map(i -> new Invitation(child.getId(), i.getId(), child.getFirstName() + " " + child.getLastName()))).toList();
    }
    public record Professional(String id, String email, String name) {}
    public record LinkRequest(@NotBlank @Email @Size(max = 254) String email) {}
    private void owner(IamAuthentication actor, Long childId) {
        if (actor.account().getRole() != User.Role.PARENT) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        children.network(Long.valueOf(actor.getName()), childId);
    }
    @GetMapping("/children/{childId}/professionals") @Transactional(readOnly = true)
    public List<Professional> professionals(IamAuthentication actor, @PathVariable Long childId) {
        owner(actor, childId);
        return assignments.findByChildIdAndActiveTrue(childId.toString()).stream().flatMap(a -> users.findById(Long.valueOf(a.getProfessionalId())).stream())
            .map(u -> new Professional(u.getId().toString(), u.getEmail(), u.getFirstName() + " " + u.getLastName())).toList();
    }
    @PostMapping("/children/{childId}/professionals") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void link(IamAuthentication actor, @PathVariable Long childId, @Valid @RequestBody LinkRequest request) {
        owner(actor, childId);
        var professional = users.findByEmail(request.email().strip().toLowerCase(Locale.ROOT))
            .filter(u -> u.getRole() == User.Role.PSYCHOLOGIST).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No se encontró una cuenta de psicología con ese correo."));
        assignments.save(new ProfessionalAssignmentJpaEntity("iam-" + childId + "-" + professional.getId(), childId.toString(), professional.getId().toString(), true));
    }
    @DeleteMapping("/children/{childId}/professionals/{accountId}") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void unlink(IamAuthentication actor, @PathVariable Long childId, @PathVariable Long accountId) {
        owner(actor, childId);
        assignments.findByChildIdAndActiveTrue(childId.toString()).stream().filter(a -> a.getProfessionalId().equals(accountId.toString()))
            .forEach(a -> assignments.save(new ProfessionalAssignmentJpaEntity(a.getId(), a.getChildId(), a.getProfessionalId(), false)));
    }
}
