
package com.stitchflow.backend;

import com.stitchflow.backend.model.AlterationRequest;
import com.stitchflow.backend.model.AppUser;
import com.stitchflow.backend.model.Role;
import com.stitchflow.backend.repository.AlterationOrderRepository;
import com.stitchflow.backend.repository.AlterationQuoteRepository;
import com.stitchflow.backend.repository.AlterationRequestRepository;
import com.stitchflow.backend.repository.PasswordResetTokenRepository;
import com.stitchflow.backend.repository.UserRepository;
import com.stitchflow.backend.service.CloudinaryGarmentStorage;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
    "GMAIL_ADDRESS=testing@example.invalid",
    "GMAIL_APP_PASSWORD=testing-only-placeholder",
    "STITCHFLOW_FRONTEND_URL=http://localhost:5173"
})
@AutoConfigureMockMvc
class StitchFlowCoreFeatureTests {

    @Autowired private MockMvc mvc;
    @Autowired private UserRepository users;
    @Autowired private AlterationRequestRepository requests;
    @Autowired private AlterationQuoteRepository quotes;
    @Autowired private AlterationOrderRepository orders;
    @Autowired private PasswordResetTokenRepository resetTokens;
    @Autowired private PasswordEncoder passwordEncoder;

    // Mock external services to avoid real uploads and emails.
    @MockitoBean
    private CloudinaryGarmentStorage cloudinary;

    @MockitoBean
    private JavaMailSender mailSender;

    @BeforeEach
    void cleanDatabase() {
        orders.deleteAll();
        quotes.deleteAll();
        requests.deleteAll();
        resetTokens.deleteAll();
        users.deleteAll();
    }

    private AppUser saveUser(String email, Role role) {
        AppUser account = new AppUser();
        account.setFullName("Test " + role.name());
        account.setEmail(email);
        account.setPasswordHash(
            passwordEncoder.encode("Password123!")
        );
        account.setRole(role);
        return users.saveAndFlush(account);
    }

    private AlterationRequest saveRequest(AppUser owner) {
        AlterationRequest request = new AlterationRequest();
        request.setCustomer(owner);
        request.setClothingType("Polo shirt");
        request.setInstructions(
            "Shorten both sleeves by two inches."
        );
        return requests.saveAndFlush(request);
    }

    private MockMultipartFile garmentImage() {
        return new MockMultipartFile(
            "images",
            "garment.png",
            "image/png",
            new byte[] {
                (byte) 0x89, 'P', 'N', 'G',
                13, 10, 26, 10, 0
            }
        );
    }

    @Test
    void validRegistrationCreatesCustomerWithHashedPassword()
            throws Exception {

        mvc.perform(post("/api/auth/register")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "fullName": "New Customer",
                      "email": "new@example.com",
                      "password": "Password123!"
                    }
                    """))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.role").value("CUSTOMER"))
            .andExpect(jsonPath("$.email")
                .value("new@example.com"));

        AppUser created = users
            .findByEmailIgnoreCase("new@example.com")
            .orElseThrow();

        assertEquals(Role.CUSTOMER, created.getRole());
        assertFalse(
            "Password123!".equals(created.getPasswordHash())
        );
        assertTrue(passwordEncoder.matches(
            "Password123!",
            created.getPasswordHash()
        ));
    }

    @Test
    void invalidRegistrationEmailReturns400()
            throws Exception {

        mvc.perform(post("/api/auth/register")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "fullName": "New Customer",
                      "email": "not-an-email",
                      "password": "Password123!"
                    }
                    """))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.status").value(400))
            .andExpect(
                jsonPath("$.fieldErrors.email").exists()
            );

        assertEquals(0, users.count());
    }

    @Test
    void duplicateRegistrationEmailReturns409()
            throws Exception {

        saveUser(
            "registered@example.com",
            Role.CUSTOMER
        );

        mvc.perform(post("/api/auth/register")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "fullName": "Other Person",
                      "email": "registered@example.com",
                      "password": "Password123!"
                    }
                    """))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.status").value(409));

        assertEquals(1, users.count());
    }

    @Test
    void unauthenticatedUserReceives401()
            throws Exception {

        mvc.perform(get("/api/auth/me"))
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.status").value(401))
            .andExpect(jsonPath("$.message")
                .value("Authentication required"));
    }

    @Test
    void customerCannotAccessAdminDashboard()
            throws Exception {

        mvc.perform(get("/api/admin/dashboard")
                .with(user("customer@example.com")
                    .roles("CUSTOMER")))
            .andExpect(status().isForbidden())
            .andExpect(jsonPath("$.status").value(403));
    }

    @Test
    void customerCannotSeeAnotherCustomersRequest()
            throws Exception {

        AppUser owner = saveUser(
            "owner@example.com",
            Role.CUSTOMER
        );

        saveUser(
            "someoneelse@example.com",
            Role.CUSTOMER
        );

        AlterationRequest request = saveRequest(owner);

        mvc.perform(get(
                "/api/customer/requests/{id}",
                request.getId()
            )
                .with(user("someoneelse@example.com")
                    .roles("CUSTOMER")))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void incompleteAlterationRequestReturns400()
            throws Exception {

        saveUser(
            "customer@example.com",
            Role.CUSTOMER
        );

        mvc.perform(multipart("/api/customer/requests")
                .file(garmentImage())
                .param("clothingType", "")
                .param("instructions", "Too short")
                .with(user("customer@example.com")
                    .roles("CUSTOMER"))
                .with(csrf()))
            .andExpect(status().isBadRequest())
            .andExpect(
                jsonPath("$.fieldErrors.clothingType")
                    .exists()
            );

        assertEquals(0, requests.count());
    }

    @Test
    void validAlterationRequestCreatesRecordAndImage()
            throws Exception {

        saveUser(
            "customer@example.com",
            Role.CUSTOMER
        );

        when(cloudinary.upload(any(MultipartFile.class)))
            .thenReturn(
                new CloudinaryGarmentStorage.UploadedImage(
                    "test/garment-1",
                    "https://res.cloudinary.com/test/image/upload/garment.png"
                )
            );

        mvc.perform(multipart("/api/customer/requests")
                .file(garmentImage())
                .param("clothingType", "Polo shirt")
                .param(
                    "instructions",
                    "Shorten the sleeves by two inches."
                )
                .with(user("customer@example.com")
                    .roles("CUSTOMER"))
                .with(csrf()))
            .andExpect(status().isCreated())
            .andExpect(
                jsonPath("$.status").value("SUBMITTED")
            )
            .andExpect(
                jsonPath("$.images[0].publicId")
                    .value("test/garment-1")
            );

        assertEquals(1, requests.count());
        verify(cloudinary)
            .upload(any(MultipartFile.class));
    }

    @Test
    void cloudinaryOutageReturns502WithoutSavingRequest()
            throws Exception {

        saveUser(
            "customer@example.com",
            Role.CUSTOMER
        );

        when(cloudinary.upload(any(MultipartFile.class)))
            .thenThrow(
                new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Image upload failed. Try again."
                )
            );

        mvc.perform(multipart("/api/customer/requests")
                .file(garmentImage())
                .param("clothingType", "Polo shirt")
                .param(
                    "instructions",
                    "Shorten the sleeves by two inches."
                )
                .with(user("customer@example.com")
                    .roles("CUSTOMER"))
                .with(csrf()))
            .andExpect(status().isBadGateway())
            .andExpect(jsonPath("$.status").value(502));

        assertEquals(0, requests.count());
    }

    @Test
    void quotationCannotBeAcceptedTwice()
            throws Exception {

        AppUser customer = saveUser(
            "customer@example.com",
            Role.CUSTOMER
        );

        saveUser(
            "tailor@example.com",
            Role.TAILOR
        );

        AlterationRequest request = saveRequest(customer);

        // Tailor issues a quotation.
        mvc.perform(post(
                "/api/tailor/requests/{id}/quote",
                request.getId()
            )
                .with(user("tailor@example.com")
                    .roles("TAILOR"))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "amount": 250.00,
                      "notes": "Sleeve alteration"
                    }
                    """))
            .andExpect(status().isCreated());

        // Customer accepts the quotation.
        mvc.perform(post(
                "/api/customer/requests/{id}/quote-decision",
                request.getId()
            )
                .with(user("customer@example.com")
                    .roles("CUSTOMER"))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"decision": "ACCEPTED"}
                    """))
            .andExpect(status().isOk())
            .andExpect(
                jsonPath("$.requestStatus").value("ACCEPTED")
            );

        // A second acceptance must be rejected.
        mvc.perform(post(
                "/api/customer/requests/{id}/quote-decision",
                request.getId()
            )
                .with(user("customer@example.com")
                    .roles("CUSTOMER"))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"decision": "ACCEPTED"}
                    """))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.status").value(409));

        assertEquals(1, orders.count());
        assertEquals(1, quotes.count());
    }

    @Test
    void gmailOutageDoesNotRevealAccountOrLeaveResetToken()
            throws Exception {

        saveUser(
            "customer@example.com",
            Role.CUSTOMER
        );

        doThrow(new MailSendException(
            "Simulated Gmail outage"
        ))
            .when(mailSender)
            .send(any(SimpleMailMessage.class));

        mvc.perform(post("/api/auth/forgot-password")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"email": "customer@example.com"}
                    """))
            .andExpect(status().isAccepted())
            .andExpect(
                jsonPath("$.message").value(
                    "If an account exists with that email, a password reset link will be sent shortly."
                )
            );

        assertEquals(0, resetTokens.count());
    }
}
