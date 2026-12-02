package com.stitchflow.backend.service;

import com.stitchflow.backend.model.*;
import com.stitchflow.backend.repository.AlterationOrderRepository;
import com.stitchflow.backend.repository.AlterationQuoteRepository;
import com.stitchflow.backend.repository.AlterationRequestRepository;
import com.stitchflow.backend.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.Instant;

@Service
public class AlterationWorkflowService {

    private final UserRepository users;
    private final AlterationRequestRepository requests;
    private final AlterationQuoteRepository quotes;
    private final AlterationOrderRepository orders;

    public record QuoteView(
        Long id,
        BigDecimal amount,
        String notes,
        String decision,
        String issuedAt,
        String decisionAt
    ) {}

    public record OrderView(
        Long id,
        String status,
        String createdAt
    ) {}

    public record DecisionResult(
        String requestStatus,
        QuoteView quote,
        OrderView order
    ) {}

    public AlterationWorkflowService(
            UserRepository users,
            AlterationRequestRepository requests,
            AlterationQuoteRepository quotes,
            AlterationOrderRepository orders) {
        this.users = users;
        this.requests = requests;
        this.quotes = quotes;
        this.orders = orders;
    }

    @Transactional
    public QuoteView createQuote(
            String staffEmail,
            Long requestId,
            BigDecimal amount,
            String notes) {

        AppUser staff = currentUser(staffEmail);
        if (staff.getRole() != Role.TAILOR && staff.getRole() != Role.ADMIN) {
            throw new ResponseStatusException(
                HttpStatus.FORBIDDEN, "Only authorized staff can issue quotations");
        }

        AlterationRequest request = requests.findByIdForUpdate(requestId)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND, "Alteration request not found"));

        if (request.getStatus() != AlterationRequestStatus.SUBMITTED) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT, "A quotation can only be issued for a submitted request");
        }

        if (quotes.existsByRequest_Id(requestId)) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT, "A quotation already exists for this request");
        }

        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST, "Quotation amount must be greater than zero");
        }

        String cleanNotes = notes == null ? "" : notes.trim();
        if (cleanNotes.length() > 1000) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST, "Quotation notes cannot exceed 1000 characters");
        }

        AlterationQuote quote = new AlterationQuote();
        quote.setRequest(request);
        quote.setIssuedBy(staff);
        quote.setAmount(amount.setScale(2, java.math.RoundingMode.HALF_UP));
        quote.setNotes(cleanNotes.isBlank() ? null : cleanNotes);
        quote.setDecision(QuoteDecision.PENDING);

        AlterationQuote saved = quotes.saveAndFlush(quote);
        request.setStatus(AlterationRequestStatus.QUOTED);
        requests.save(request);

        return toQuoteView(saved);
    }

    @Transactional
    public DecisionResult decideQuote(
            String customerEmail,
            Long requestId,
            QuoteDecision decision) {

        AppUser customer = currentUser(customerEmail);
        if (customer.getRole() != Role.CUSTOMER) {
            throw new ResponseStatusException(
                HttpStatus.FORBIDDEN, "Only the request owner can decide on this quotation");
        }

        if (decision != QuoteDecision.ACCEPTED && decision != QuoteDecision.DECLINED) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST, "Choose either ACCEPTED or DECLINED");
        }

        AlterationRequest request = requests.findByIdForUpdate(requestId)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND, "Alteration request not found"));

        if (!request.getCustomer().getId().equals(customer.getId())) {
            throw new ResponseStatusException(
                HttpStatus.NOT_FOUND, "Alteration request not found");
        }

        AlterationQuote quote = quotes.findByRequest_Id(requestId)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND, "Quotation not found for this request"));

        if (request.getStatus() != AlterationRequestStatus.QUOTED
                || quote.getDecision() != QuoteDecision.PENDING) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT, "This quotation has already been decided");
        }

        quote.setDecision(decision);
        quote.setDecisionAt(Instant.now());
        request.setStatus(decision == QuoteDecision.ACCEPTED
                ? AlterationRequestStatus.ACCEPTED
                : AlterationRequestStatus.DECLINED);

        AlterationOrder savedOrder = null;
        if (decision == QuoteDecision.ACCEPTED) {
            if (orders.existsByRequest_Id(requestId)) {
                throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "An order already exists for this request");
            }

            AlterationOrder order = new AlterationOrder();
            order.setRequest(request);
            order.setQuote(quote);
            order.setStatus(AlterationOrderStatus.AWAITING_DROP_OFF);
            savedOrder = orders.saveAndFlush(order);
        }

        quotes.save(quote);
        requests.save(request);

        return new DecisionResult(
            request.getStatus().name(),
            toQuoteView(quote),
            savedOrder == null ? null : toOrderView(savedOrder)
        );
    }

    private AppUser currentUser(String email) {
        return users.findByEmailIgnoreCase(email).orElseThrow(() ->
            new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Account not found"));
    }

    public static QuoteView toQuoteView(AlterationQuote quote) {
        if (quote == null) return null;
        return new QuoteView(
            quote.getId(),
            quote.getAmount(),
            quote.getNotes(),
            quote.getDecision().name(),
            quote.getIssuedAt().toString(),
            quote.getDecisionAt() == null ? null : quote.getDecisionAt().toString()
        );
    }

    public static OrderView toOrderView(AlterationOrder order) {
        if (order == null) return null;
        return new OrderView(
            order.getId(),
            order.getStatus().name(),
            order.getCreatedAt().toString()
        );
    }
}
