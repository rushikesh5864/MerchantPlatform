package com.merchantplatform.qr.controller;

import com.merchantplatform.merchant.dto.ApiResponse;
import com.merchantplatform.merchant.dto.MerchantWebsiteSectionResponse;
import com.merchantplatform.qr.dto.MerchantWebsiteResponse;
import jakarta.validation.constraints.Positive;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import org.springframework.core.io.Resource;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import com.merchantplatform.common.constants.ApiPaths;
import com.merchantplatform.qr.service.QrCodeService;
import com.merchantplatform.security.SecurityUtils;

@Tag(name = "QR codes")
@RestController
@RequestMapping(ApiPaths.API_V1 + "/qr-codes")
public class QrCodeController {

    private final QrCodeService qrCodeService;

    public QrCodeController(QrCodeService qrCodeService) {
        this.qrCodeService = qrCodeService;
    }

    @Operation(summary = "Retrieve the authenticated customer's QR code")
    @GetMapping("/customer")
    public ResponseEntity<Resource> getCustomerQrCode() {
        return image(qrCodeService.getCustomerQrCode(SecurityUtils.currentUserId()));
    }

    @Operation(summary = "Retrieve an owned merchant's QR code")
    @GetMapping("/merchants/{merchantId}")
    public ResponseEntity<Resource> getMerchantQrCode(@PathVariable @Positive Long merchantId) {
        return image(qrCodeService.getMerchantQrCode(merchantId, SecurityUtils.currentUserId()));
    }

    private static ResponseEntity<Resource> image(QrCodeService.DownloadPhoto qrCode) {
        return ResponseEntity.ok()
                .contentType(MediaType.IMAGE_PNG)
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline")
                .body(qrCode.resource());
    }

    @Operation(summary = "Open merchant website from QR-code")
    @GetMapping("/merchant-website")
    public ResponseEntity<ApiResponse<MerchantWebsiteResponse>> getMerchantWebsiteFromQrCode(
            @RequestParam String merchantCode) {
        return ResponseEntity.status(HttpStatus.CREATED).body(
                ApiResponse.success("Explore merchant website successfully",
                        qrCodeService.getMerchantWebsiteFromQrCode(merchantCode)));
    }

}
