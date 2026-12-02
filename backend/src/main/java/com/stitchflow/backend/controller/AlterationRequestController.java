package com.stitchflow.backend.controller;

import com.stitchflow.backend.service.AlterationRequestService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import java.security.Principal;
import java.util.List;

@RestController
public class AlterationRequestController {
    private final AlterationRequestService service;

    public AlterationRequestController(AlterationRequestService service) {
        this.service = service;
    }

    @PostMapping(path = "/api/customer/requests", consumes = "multipart/form-data")
    @ResponseStatus(HttpStatus.CREATED)
    public AlterationRequestService.RequestView create(
            Principal principal,
            @RequestParam("clothingType") String clothingType,
            @RequestParam("instructions") String instructions,
            @RequestParam("images") List<MultipartFile> images) {
        return service.create(principal.getName(), clothingType, instructions, images);
    }

    @GetMapping("/api/customer/requests")
    public List<AlterationRequestService.RequestView> myRequests(Principal principal) {
        return service.mine(principal.getName());
    }

    @GetMapping("/api/customer/requests/{id}")
    public AlterationRequestService.RequestView myRequest(
            Principal principal, @PathVariable Long id) {
        return service.myDetails(principal.getName(), id);
    }

    // Staff lists are protected by /api/tailor/** and /api/admin/** in SecurityConfig.
    @GetMapping({"/api/tailor/requests", "/api/admin/requests"})
    public List<AlterationRequestService.RequestView> staffRequests() {
        return service.staffQueue();
    }

    @GetMapping({"/api/tailor/requests/{id}", "/api/admin/requests/{id}"})
    public AlterationRequestService.RequestView staffRequest(@PathVariable Long id) {
        return service.staffDetails(id);
    }
}
