package com.merchantplatform.customer.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.List;

public record AddFamilyMembersRequest(
        @NotEmpty @Size(max = 50) List<@Valid FamilyMemberRequest> members
) {

}

