package com.merchantplatform.common.exception;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.CannotAcquireLockException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

class GlobalExceptionHandlerTest {

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new ThrowingController())
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void resourceNotFoundReturns404Envelope() throws Exception {
        mockMvc.perform(get("/test/not-found"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Wallet not found"))
                .andExpect(jsonPath("$.data").doesNotExist())
                .andExpect(jsonPath("$.timestamp").exists());
    }

    @Test
    void insufficientBalanceReturns409() throws Exception {
        mockMvc.perform(get("/test/insufficient"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Insufficient wallet balance"));
    }

    @Test
    void unauthorizedAccessReturns403() throws Exception {
        mockMvc.perform(get("/test/forbidden"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    void methodSecurityDenialReturns403() throws Exception {
        mockMvc.perform(get("/test/access-denied"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value(GlobalExceptionHandler.ACCESS_DENIED));
    }

    @Test
    void invalidBodyReturns400WithFieldList() throws Exception {
        mockMvc.perform(post("/test/credit")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"method\":\"\",\"amount\":-5}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(GlobalExceptionHandler.VALIDATION_FAILED))
                .andExpect(jsonPath("$.data.length()").value(2))
                .andExpect(jsonPath("$.data[?(@.field == 'amount')]").exists())
                .andExpect(jsonPath("$.data[?(@.field == 'method')]").exists());
    }

    @Test
    void malformedJsonReturns400() throws Exception {
        mockMvc.perform(post("/test/credit")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{not json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Malformed or unreadable request body"));
    }

    @Test
    void dataIntegrityViolationReturns409WithoutDatabaseDetails() throws Exception {
        mockMvc.perform(get("/test/duplicate-key"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("The request conflicts with existing data"))
                .andExpect(content().string(not(containsString("9876543210"))));
    }

    @Test
    void lockTimeoutReturns409Retry() throws Exception {
        mockMvc.perform(get("/test/lock-timeout"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("The resource is busy. Please retry the request"));
    }

    @Test
    void unexpectedErrorReturnsGeneric500WithoutInternals() throws Exception {
        mockMvc.perform(get("/test/boom"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.message").value(GlobalExceptionHandler.UNEXPECTED_ERROR))
                .andExpect(content().string(not(containsString("secret"))));
    }

    public record CreditRequest(@NotBlank String method, @NotNull @Positive BigDecimal amount) {
    }

    @RestController
    public static class ThrowingController {

        @GetMapping("/test/not-found")
        public void notFound() {
            throw new ResourceNotFoundException("Wallet not found");
        }

        @GetMapping("/test/insufficient")
        public void insufficient() {
            throw new InsufficientBalanceException();
        }

        @GetMapping("/test/forbidden")
        public void forbidden() {
            throw new UnauthorizedAccessException("You cannot access this merchant");
        }

        @PostMapping("/test/credit")
        public void credit(@Valid @RequestBody CreditRequest request) {
            // validation only
        }

        @GetMapping("/test/duplicate-key")
        public void duplicateKey() {
            throw new DataIntegrityViolationException(
                    "duplicate key value violates unique constraint: Key (mobile_number)=(9876543210) already exists");
        }

        @GetMapping("/test/lock-timeout")
        public void lockTimeout() {
            throw new CannotAcquireLockException("could not obtain lock");
        }

        @GetMapping("/test/access-denied")
        public void accessDenied() {
            throw new AccessDeniedException("denied");
        }

        @GetMapping("/test/boom")
        public void boom() {
            throw new IllegalStateException("connection failed with password=secret");
        }
    }
}
