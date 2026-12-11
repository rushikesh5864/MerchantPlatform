package com.merchantplatform.merchant.service;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.merchantplatform.common.exception.BusinessValidationException;
import com.merchantplatform.common.exception.InvalidTransactionException;
import com.merchantplatform.common.exception.ResourceNotFoundException;
import com.merchantplatform.merchant.dto.GuestCheckoutRequest;
import com.merchantplatform.merchant.dto.GuestCheckoutResponse;
import com.merchantplatform.wallet.entity.MerchantWallet;
import com.merchantplatform.wallet.repository.MerchantWalletRepository;
import com.merchantplatform.wallet.repository.MerchantWalletTransactionRepository;
import com.merchantplatform.security.SecurityUtils;

@Service
public class GuestCheckoutService {

    private static final String WALLET_CREDIT = "WALLET_CREDIT";
    private static final String GUEST_CHECKOUT = "GUEST_CHECKOUT";
    private static final BigDecimal MAX_BALANCE = new BigDecimal("999999999999999.9999");

    private final MerchantAccessService accessService;
    private final MerchantWalletRepository merchantWalletRepository;
    private final MerchantWalletTransactionRepository transactionRepository;

    public GuestCheckoutService(MerchantAccessService accessService,
                                MerchantWalletRepository merchantWalletRepository,
                                MerchantWalletTransactionRepository transactionRepository) {
        this.accessService = accessService;
        this.merchantWalletRepository = merchantWalletRepository;
        this.transactionRepository = transactionRepository;
    }

    @Transactional
    public GuestCheckoutResponse checkout(Long merchantId, UUID idempotencyKey, GuestCheckoutRequest request) {
        MerchantAccessService.MerchantAccess access =
                accessService.requirePermissionOnActiveMerchant(merchantId, WALLET_CREDIT);
        Long actorId = SecurityUtils.currentUserId();
        BigDecimal amount = normalizedAmount(request.amount());
        String description = normalizeDescription(request.description());
        Long staffId = "MERCHANT_OWNER".equals(access.membership().getRole())
                ? null : access.membership().getId();

        MerchantWallet wallet = merchantWalletRepository.findByMerchantIdForUpdate(merchantId)
                .orElseThrow(() -> new ResourceNotFoundException("Merchant wallet not found"));
        if (!"ACTIVE".equals(wallet.getStatus())) {
            throw new BusinessValidationException("Merchant wallet is not active");
        }

        var existing = transactionRepository.findByPerformedByUserIdAndIdempotencyKey(actorId, idempotencyKey);
        if (existing.isPresent()) {
            MerchantWalletTransaction transaction = existing.get();
            if (!GUEST_CHECKOUT.equals(transaction.getReferenceType())
                    || !wallet.getId().equals(transaction.getMerchantWalletId())
                    || amount.compareTo(transaction.getAmount()) != 0
                    || !request.paymentMethod().name().equals(transaction.getPaymentMethod())
                    || !Objects.equals(description, transaction.getDescription())
                    || !Objects.equals(staffId, transaction.getStaffId())) {
                throw new InvalidTransactionException(HttpStatus.CONFLICT,
                        "Idempotency key was already used for a different payment");
            }
            return response(transaction, merchantId, wallet.getCurrency());
        }

        BigDecimal balanceBefore = wallet.getWalletBalance();
        if (wallet.getTotalSales().add(amount).compareTo(MAX_BALANCE) > 0) {
            throw new BusinessValidationException("Merchant total sales exceeds numeric(19,4)");
        }
        BigDecimal balanceAfter = balanceBefore;
        wallet.recordGuestSale(amount);

        String transactionNumber = "GST-" + merchantId + "-" + UUID.randomUUID();
        Instant transactionDate = Instant.now();
        MerchantWalletTransaction transaction = transactionRepository.save(
                MerchantWalletTransaction.guestCheckout(wallet.getId(), transactionNumber,
                        request.paymentMethod().name(), amount, balanceBefore, balanceAfter, actorId, staffId,
                        idempotencyKey, description, transactionDate));
        merchantWalletRepository.flush();
        transactionRepository.flush();
        return response(transaction, merchantId, wallet.getCurrency());
    }

    private static GuestCheckoutResponse response(MerchantWalletTransaction transaction, Long merchantId,
                                                  String currency) {
        return new GuestCheckoutResponse(transaction.getTransactionNumber(), merchantId, true,
                transaction.getAmount(), currency, transaction.getStatus(), transaction.getPaymentMethod(),
                transaction.getCreatedAt(), transaction.getStaffId(),
                transaction.getBalanceBefore(), transaction.getBalanceAfter());
    }

    private static BigDecimal normalizedAmount(BigDecimal amount) {
        if (amount == null || amount.signum() <= 0 || amount.scale() > 4 || amount.compareTo(MAX_BALANCE) > 0) {
            throw new BusinessValidationException("Amount must be positive and fit numeric(19,4)");
        }
        return amount.setScale(4);
    }

    private static String normalizeDescription(String value) {
        if (value == null || value.isBlank()) {
            return "Guest checkout";
        }
        return value.strip();
    }
}
