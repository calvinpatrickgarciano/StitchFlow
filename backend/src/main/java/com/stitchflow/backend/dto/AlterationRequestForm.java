
package com.stitchflow.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

public class AlterationRequestForm {

    @NotBlank(message = "Clothing type is required")
    @Size(max = 120, message = "Clothing type cannot exceed 120 characters")
    private String clothingType;

    @NotBlank(message = "Alteration instructions are required")
    @Size(
        min = 10,
        max = 1000,
        message = "Instructions must be between 10 and 1000 characters"
    )
    private String instructions;

    @NotEmpty(message = "At least one garment photo is required")
    @Size(
        min = 1,
        max = 5,
        message = "Choose between 1 and 5 garment photos"
    )
    private List<MultipartFile> images;

    public String getClothingType() {
        return clothingType;
    }

    public void setClothingType(String clothingType) {
        this.clothingType = clothingType;
    }

    public String getInstructions() {
        return instructions;
    }

    public void setInstructions(String instructions) {
        this.instructions = instructions;
    }

    public List<MultipartFile> getImages() {
        return images;
    }

    public void setImages(List<MultipartFile> images) {
        this.images = images;
    }
}
