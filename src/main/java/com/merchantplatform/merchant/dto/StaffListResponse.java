package com.merchantplatform.merchant.dto;

import java.util.List;

import org.springframework.data.domain.Page;

import com.merchantplatform.common.response.PageResponse;

/**
 * Paginated staff details for one merchant, without exposing merchant information.
 */
public record StaffListResponse(
        boolean present,
        List<StaffResponse> content,
        int page,
        int size,
        long totalElements,
        int totalPages,
        boolean first,
        boolean last) {

    public static StaffListResponse from(Page<StaffResponse> page) {
        PageResponse<StaffResponse> pagination = PageResponse.from(page);
        return new StaffListResponse(page.getTotalElements() > 0, pagination.content(), pagination.page(),
                pagination.size(), pagination.totalElements(), pagination.totalPages(), pagination.first(),
                pagination.last());
    }
}
