package com.merchantplatform.merchant.service;

import java.util.Locale;
import java.util.Set;

import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.merchantplatform.common.exception.BusinessValidationException;
import com.merchantplatform.common.response.PageResponse;
import com.merchantplatform.merchant.dto.MerchantCustomerResponse;
import com.merchantplatform.wallet.repository.CustomerMerchantCustomerRepository;

@Service
public class MerchantCustomerQueryService {

    private static final String CUSTOMER_VIEW = "CUSTOMER_VIEW";
    private static final Set<String> SORT_FIELDS = Set.of("name", "mobileNumber", "walletBalance", "registrationDate");

    private final MerchantAccessService accessService;
    private final CustomerMerchantCustomerRepository relationshipRepository;

    public MerchantCustomerQueryService(MerchantAccessService accessService,
                                        CustomerMerchantCustomerRepository relationshipRepository) {
        this.accessService = accessService;
        this.relationshipRepository = relationshipRepository;
    }

    @Transactional(readOnly = true)
    public PageResponse<MerchantCustomerResponse> listCustomers(
            Long merchantId, int page, int size, String sortBy, String sortDirection) {
        accessService.requirePermission(merchantId, CUSTOMER_VIEW);
        String normalizedSortBy = sortBy == null ? "registrationDate" : sortBy.strip();
        if (!SORT_FIELDS.contains(normalizedSortBy)) {
            throw new BusinessValidationException(
                    "sortBy must be one of: name, mobileNumber, walletBalance, registrationDate");
        }
        String normalizedDirection = sortDirection == null
                ? "DESC" : sortDirection.strip().toUpperCase(Locale.ROOT);
        if (!normalizedDirection.equals("ASC") && !normalizedDirection.equals("DESC")) {
            throw new BusinessValidationException("sortDirection must be ASC or DESC");
        }

        return PageResponse.from(relationshipRepository.findCustomersByMerchantId(merchantId,
                        normalizedSortBy, normalizedDirection, PageRequest.of(page, size)),
                customer -> new MerchantCustomerResponse(customer.getCustomerId(), customer.getCustomerUserId(),
                        customer.getName(), customer.getMobileNumber(), customer.getWalletBalance(),
                        customer.getRegistrationDate()));
    }
}
