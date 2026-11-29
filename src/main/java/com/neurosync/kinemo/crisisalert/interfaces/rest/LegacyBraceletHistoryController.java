package com.neurosync.kinemo.crisisalert.interfaces.rest;

import com.neurosync.kinemo.crisisalert.application.handler.BraceletHistoryService;
import com.neurosync.kinemo.crisisalert.infrastructure.persistence.BraceletEventEntity;
import io.swagger.v3.oas.annotations.Hidden;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import java.security.Principal;
import java.util.List;

/** Compatibility route for clients predating the bracelet-events resource. */
@Hidden
@RestController
@RequestMapping("/api/v1/crisis-alerts/bracelet-history")
public class LegacyBraceletHistoryController {
    private final BraceletHistoryService service;

    public LegacyBraceletHistoryController(BraceletHistoryService service) {
        this.service = service;
    }

    @PostMapping
    public BraceletEventEntity.View record(
            @Valid @RequestBody BraceletEventsController.EventRequest input, Principal principal) {
        return service.record(input.eventId(), input.childId(), input.type(), principal.getName());
    }

    @GetMapping
    public List<BraceletEventEntity.View> list(@RequestParam String childId, Principal principal) {
        return service.history(childId, principal.getName());
    }
}
