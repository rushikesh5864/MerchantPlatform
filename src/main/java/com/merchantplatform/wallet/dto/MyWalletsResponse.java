package com.merchantplatform.wallet.dto;

import java.util.List;

public record MyWalletsResponse(
        List<AccessibleWalletResponse> individualWallets,
        List<AccessibleWalletResponse> familyWallets) {
}
