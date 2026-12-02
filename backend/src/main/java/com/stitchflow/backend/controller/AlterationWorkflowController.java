package com.stitchflow.backend.controller;

import com.stitchflow.backend.model.QuoteDecision;
import com.stitchflow.backend.service.AlterationWorkflowService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.security.Principal;

@RestController
public class AlterationWorkflowController {

    private final AlterationWorkflowService workflow;

    public AlterationWorkflowController(AlterationWorkflowService workflow) {
        this.workflow = workflow;
    }

    public record CreateQuoteRequest(
        @NotNull(message = "Quotation amount is required")
        @DecimalMin(value = "0.01", message = "Quotation amount must be greater than zero")
        @Digits(integer = 8, fraction = 2, message = "Use up to 8 digits and 2 decimal places")
        BigDecimal amount,

        @Size(max = 1000, message = "Quotation notes cannot exceed 1000 characters")
        String notes
    ) {}

    public record QuoteDecisionRequest(
        @NotNull(message = "A quotation decision is required")
        QuoteDecision decision
    ) {}

    @PostMapping({
        "/api/tailor/requests/{requestId}/quote",
        "/api/admin/requests/{requestId}/quote"
    })
    @ResponseStatus(HttpStatus.CREATED)
    public AlterationWorkflowService.QuoteView createQuote(
            Principal principal,
            @PathVariable Long requestId,
            @Valid @RequestBody CreateQuoteRequest request) {
        return workflow.createQuote(
            principal.getName(), requestId, request.amount(), request.notes());
    }

    @PostMapping("/api/customer/requests/{requestId}/quote-decision")
    public AlterationWorkflowService.DecisionResult decideQuote(
            Principal principal,
            @PathVariable Long requestId,
            @Valid @RequestBody QuoteDecisionRequest request) {
        return workflow.decideQuote(
            principal.getName(), requestId, request.decision());
    }
}
