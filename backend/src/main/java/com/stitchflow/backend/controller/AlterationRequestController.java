
package com.stitchflow.backend.controller;

import com.stitchflow.backend.dto.AlterationRequestForm;
import com.stitchflow.backend.service.AlterationRequestService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.List;

@RestController
public class AlterationRequestController {

    private final AlterationRequestService service;

    public AlterationRequestController(
            AlterationRequestService service) {
        this.service = service;
    }

    @PostMapping(
        path = "/api/customer/requests",
        consumes = "multipart/form-data"
    )
    @ResponseStatus(HttpStatus.CREATED)
    public AlterationRequestService.RequestView create(
            Principal principal,
            @Valid @ModelAttribute AlterationRequestForm form) {

        return service.create(
            principal.getName(),
            form.getClothingType(),
            form.getInstructions(),
            form.getImages()
        );
    }

    @GetMapping("/api/customer/requests")
    public List<AlterationRequestService.RequestView> myRequests(
            Principal principal) {

        return service.mine(principal.getName());
    }

    @GetMapping("/api/customer/requests/{id}")
    public AlterationRequestService.RequestView myRequest(
            Principal principal,
            @PathVariable Long id) {

        return service.myDetails(principal.getName(), id);
    }

    @GetMapping({
        "/api/tailor/requests",
        "/api/admin/requests"
    })
    public List<AlterationRequestService.RequestView> staffRequests() {
        return service.staffQueue();
    }

    @GetMapping({
        "/api/tailor/requests/{id}",
        "/api/admin/requests/{id}"
    })
    public AlterationRequestService.RequestView staffRequest(
            @PathVariable Long id) {

        return service.staffDetails(id);
    }
}
