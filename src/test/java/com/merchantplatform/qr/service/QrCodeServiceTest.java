package com.merchantplatform.qr.service;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.core.io.FileSystemResource;

import com.merchantplatform.common.exception.ResourceNotFoundException;
import com.merchantplatform.customer.entity.Customer;
import com.merchantplatform.customer.repository.CustomerRepository;
import com.merchantplatform.merchant.entity.Merchant;
import com.merchantplatform.merchant.repository.MerchantRepository;
import com.merchantplatform.qr.config.QrCodeProperties;
import com.merchantplatform.qr.repository.MerchantQrCodeRepository;

import org.mockito.Mockito;

class QrCodeServiceTest {

    @TempDir
    Path temporaryDirectory;

    private CustomerRepository customerRepository;
    private MerchantRepository merchantRepository;
    private MerchantQrCodeRepository merchantQrCodeRepository;
    private QrCodeService service;

    @BeforeEach
    void setUp() {
        customerRepository = Mockito.mock(CustomerRepository.class);
        merchantRepository = Mockito.mock(MerchantRepository.class);
        merchantQrCodeRepository = Mockito.mock(MerchantQrCodeRepository.class);
        service = new QrCodeService(customerRepository, merchantRepository, merchantQrCodeRepository,
                new QrCodeProperties(temporaryDirectory));
    }

    @Test
    void createsUniqueCustomerAndMerchantQrImagesAndReusesThemOnRetry() throws Exception {
        Customer customer = Customer.create(10L, "Customer", "CUS-10", null, null, null, null);
        customer.setId(1L);
        Merchant merchant = Merchant.register(20L, 3L, "Merchant", null, "9000000000", null, "MER-20");
        merchant.setId(1L);
        when(merchantQrCodeRepository.existsByMerchantId(1L)).thenReturn(false, true);

        service.createForCustomer(customer);
        service.createForMerchant(merchant);
        byte[] customerImage = Files.readAllBytes(temporaryDirectory.resolve(customer.getQrCodePath()));
        byte[] merchantImage = Files.readAllBytes(temporaryDirectory.resolve(merchant.getQrCodePath()));

        service.createForCustomer(customer);
        service.createForMerchant(merchant);

        assertEquals("customers/1.png", customer.getQrCodePath());
        assertEquals("merchants/1.png", merchant.getQrCodePath());
        assertTrue(customerImage.length > 8);
        assertTrue(merchantImage.length > 8);
        assertArrayEquals(new byte[] {(byte) 0x89, 0x50, 0x4e, 0x47},
                new byte[] {customerImage[0], customerImage[1], customerImage[2], customerImage[3]});
        verify(merchantQrCodeRepository).saveAndFlush(Mockito.any());
    }

    @Test
    void retrievesCustomerImageUsingItsStoredPath() throws Exception {
        Customer customer = Customer.create(10L, "Customer", "CUS-10", null, null, null, null);
        customer.setId(1L);
        service.createForCustomer(customer);
        when(customerRepository.findByUserId(10L)).thenReturn(Optional.of(customer));

        QrCodeService.DownloadPhoto result = service.getCustomerQrCode(10L);

        assertTrue(result.resource() instanceof FileSystemResource);
        assertTrue(result.resource().getFile().isFile());
    }

    @Test
    void rejectsPathsOutsideTheQrStorageRoot() {
        Customer customer = Customer.create(10L, "Customer", "CUS-10", null, null, null, null);
        customer.setQrCodePath("../outside.png");
        when(customerRepository.findByUserId(10L)).thenReturn(Optional.of(customer));

        assertThrows(ResourceNotFoundException.class, () -> service.getCustomerQrCode(10L));
    }

    @Test
    void rejectsMissingQrCodeFiles() {
        Customer customer = Customer.create(10L, "Customer", "CUS-10", null, null, null, null);
        customer.setQrCodePath("customers/1.png");
        when(customerRepository.findByUserId(10L)).thenReturn(Optional.of(customer));

        assertThrows(ResourceNotFoundException.class, () -> service.getCustomerQrCode(10L));
    }
}
