package com.stitchflow.backend.service;

import com.stitchflow.backend.model.*;
import com.stitchflow.backend.repository.AlterationRequestRepository;
import com.stitchflow.backend.repository.AlterationQuoteRepository;
import com.stitchflow.backend.repository.AlterationOrderRepository;
import com.stitchflow.backend.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.List;

@Service
public class AlterationRequestService {
    private static final long MAX_IMAGE_BYTES = 5L * 1024 * 1024;
    private final UserRepository users;
    private final AlterationRequestRepository requests;
    private final AlterationQuoteRepository quotes;
    private final AlterationOrderRepository orders;
    private final CloudinaryGarmentStorage images;

    public record ImageView(Long id, String publicId, String url) {}
    public record RequestView(Long id, String clothingType, String instructions,
                              String status, String createdAt, String customerName,
                              List<ImageView> images,
                              AlterationWorkflowService.QuoteView quote,
                              AlterationWorkflowService.OrderView order) {}

    public AlterationRequestService(UserRepository users,
            AlterationRequestRepository requests,
            AlterationQuoteRepository quotes,
            AlterationOrderRepository orders,
            CloudinaryGarmentStorage images) {
        this.users = users;
        this.requests = requests;
        this.quotes = quotes;
        this.orders = orders;
        this.images = images;
    }

    public RequestView create(String customerEmail, String clothingType,
                              String instructions, List<MultipartFile> files) {
        AppUser owner = currentUser(customerEmail);
        if (owner.getRole() != Role.CUSTOMER) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Customer access required");
        }
        String type = clothingType == null ? "" : clothingType.trim();
        String details = instructions == null ? "" : instructions.trim();
        if (type.isBlank() || type.length() > 120) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Clothing type is required (maximum 120 characters)");
        }
        if (details.length() < 10 || details.length() > 1000) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Instructions must be between 10 and 1000 characters");
        }
        if (files == null || files.isEmpty() || files.size() > 5) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Choose between 1 and 5 garment photos");
        }
        for (MultipartFile file : files) {
            if (file.isEmpty() || file.getSize() > MAX_IMAGE_BYTES) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Every photo must be nonempty and no larger than 5 MB");
            }
            if (!("image/jpeg".equals(file.getContentType())
                    || "image/png".equals(file.getContentType()))) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Only JPEG and PNG photos are accepted");
            }
        }

        List<CloudinaryGarmentStorage.UploadedImage> uploaded = new ArrayList<>();
        try {
            for (MultipartFile file : files) {
                uploaded.add(images.upload(file));
            }
            AlterationRequest request = new AlterationRequest();
            request.setCustomer(owner);
            request.setClothingType(type);
            request.setInstructions(details);
            for (var uploadedImage : uploaded) {
                GarmentImage photo = new GarmentImage();
                photo.setCloudinaryPublicId(uploadedImage.publicId());
                photo.setSecureUrl(uploadedImage.secureUrl());
                request.addImage(photo);
            }
            return toView(requests.saveAndFlush(request));
        } catch (RuntimeException ex) {
            for (var uploadedImage : uploaded) images.deleteQuietly(uploadedImage.publicId());
            throw ex;
        }
    }

    @Transactional(readOnly = true)
    public List<RequestView> mine(String customerEmail) {
        AppUser owner = currentUser(customerEmail);
        return requests.findByCustomer_IdOrderByCreatedAtDesc(owner.getId())
                .stream().map(this::toView).toList();
    }

    @Transactional(readOnly = true)
    public RequestView myDetails(String customerEmail, Long requestId) {
        AppUser owner = currentUser(customerEmail);
        return toView(requests.findByIdAndCustomer_Id(requestId, owner.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Request not found")));
    }

    @Transactional(readOnly = true)
    public List<RequestView> staffQueue() {
        return requests.findAllByOrderByCreatedAtDesc().stream().map(this::toView).toList();
    }

    @Transactional(readOnly = true)
    public RequestView staffDetails(Long id) {
        return toView(requests.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Request not found")));
    }

    private AppUser currentUser(String email) {
        return users.findByEmailIgnoreCase(email).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Account not found"));
    }

    private RequestView toView(AlterationRequest request) {
        AlterationWorkflowService.QuoteView quote = quotes.findByRequest_Id(request.getId())
                .map(AlterationWorkflowService::toQuoteView)
                .orElse(null);
        AlterationWorkflowService.OrderView order = orders.findByRequest_Id(request.getId())
                .map(AlterationWorkflowService::toOrderView)
                .orElse(null);

        return new RequestView(request.getId(), request.getClothingType(),
                request.getInstructions(), request.getStatus().name(),
                request.getCreatedAt().toString(), request.getCustomer().getFullName(),
                request.getImages().stream().map(image -> new ImageView(
                        image.getId(), image.getCloudinaryPublicId(), image.getSecureUrl()))
                    .toList(),
                quote,
                order);
    }
}
