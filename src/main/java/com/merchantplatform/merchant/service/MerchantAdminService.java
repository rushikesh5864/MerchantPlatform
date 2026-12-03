package com.merchantplatform.merchant.service;

import lombok.extern.slf4j.Slf4j;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.merchantplatform.audit.AuditAction;
import com.merchantplatform.audit.service.AuditService;
import com.merchantplatform.audit.service.AuditService.AuditEntry;
import com.merchantplatform.common.exception.BusinessValidationException;
import com.merchantplatform.common.exception.ResourceNotFoundException;
import com.merchantplatform.common.response.PageResponse;
import com.merchantplatform.merchant.dto.MerchantResponse;
import com.merchantplatform.merchant.dto.MerchantStatusChangeRequest;
import com.merchantplatform.merchant.entity.Merchant;
import com.merchantplatform.merchant.enums.MerchantStatus;
import com.merchantplatform.merchant.repository.MerchantRepository;
import com.merchantplatform.security.SecurityUtils;
import com.merchantplatform.wallet.service.MerchantWalletService;

/**
 * Platform-administrator merchant review. Callers are restricted to MERCHANT_APPROVE at the controller.
 * Approval opens the merchant's collection ledger ({@code merchant_wallets}).
 */
@Slf4j
@Service
public class MerchantAdminService {

    private static final int MAX_PAGE_SIZE = 100;

    private final MerchantRepository merchantRepository;
    private final MerchantQueryService queryService;
    private final MerchantWalletService merchantWalletService;
    private final AuditService auditService;

    public MerchantAdminService(MerchantRepository merchantRepository, MerchantQueryService queryService,
                                MerchantWalletService merchantWalletService, AuditService auditService) {
        this.merchantRepository = merchantRepository;
        this.queryService = queryService;
        this.merchantWalletService = merchantWalletService;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public PageResponse<MerchantResponse> list(MerchantStatus status, int page, int size) {
        PageRequest pageRequest = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), MAX_PAGE_SIZE),
                Sort.by(Sort.Direction.ASC, "createdAt").and(Sort.by("id")));
        Page<Merchant> merchants = merchantRepository.findByStatus(status, pageRequest);
        return PageResponse.from(merchants, queryService::toResponse);
    }

    @Transactional
    public MerchantResponse changeStatus(Long merchantId, MerchantStatusChangeRequest request) {
        Merchant merchant = merchantRepository.findByIdForUpdate(merchantId)
                .orElseThrow(() -> new ResourceNotFoundException(MerchantAccessService.MERCHANT_NOT_FOUND));
        MerchantStatus from = merchant.getStatus();
        MerchantStatus to = request.status();
        if (!from.canMoveTo(to)) {
            throw new BusinessValidationException("A merchant cannot move from " + from + " to " + to);
        }
        merchant.setStatus(to);
        boolean walletOpened = to == MerchantStatus.ACTIVE && merchantWalletService.openIfAbsent(merchant.getId());
        auditService.record(new AuditEntry(SecurityUtils.currentUserId(), merchant.getId(),
                AuditAction.MERCHANT_STATUS_CHANGED, AuditAction.ENTITY_MERCHANT, merchant.getId(),
                "{\"status\":\"" + from + "\"}", "{\"status\":\"" + to + "\",\"walletOpened\":" + walletOpened + "}"));
        log.info("Merchant {} moved from {} to {} by user {}", merchant.getId(), from, to, SecurityUtils.currentUserId());
        return queryService.toResponse(merchant);
    }
}
