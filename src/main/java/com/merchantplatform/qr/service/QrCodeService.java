package com.merchantplatform.qr.service;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import javax.imageio.ImageIO;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.WriterException;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;
import com.merchantplatform.merchant.dto.*;
import com.merchantplatform.merchant.repository.MerchantAddressRepository;
import com.merchantplatform.merchant.repository.MerchantWebsiteSectionRepository;
import com.merchantplatform.qr.dto.MerchantWebsiteResponse;
import lombok.extern.slf4j.Slf4j;

import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import com.merchantplatform.common.exception.ResourceNotFoundException;
import com.merchantplatform.customer.entity.Customer;
import com.merchantplatform.customer.repository.CustomerRepository;
import com.merchantplatform.merchant.entity.Merchant;
import com.merchantplatform.merchant.repository.MerchantRepository;
import com.merchantplatform.qr.config.QrCodeProperties;
import com.merchantplatform.qr.entity.MerchantQrCode;
import com.merchantplatform.qr.repository.MerchantQrCodeRepository;

@Slf4j
@Service
public class QrCodeService {

    private static final int IMAGE_SIZE = 320;

    private final CustomerRepository customerRepository;
    private final MerchantRepository merchantRepository;
    private final MerchantQrCodeRepository merchantQrCodeRepository;
    private final Path storageRoot;
    private MerchantAddressRepository merchantAddressRepository;
    private final MerchantWebsiteSectionRepository websiteSectionrepository;

    public QrCodeService(CustomerRepository customerRepository, MerchantRepository merchantRepository,
                         MerchantQrCodeRepository merchantQrCodeRepository, QrCodeProperties properties,
                         MerchantAddressRepository merchantAddressRepository, MerchantWebsiteSectionRepository websiteSectionrepository) {
        this.customerRepository = customerRepository;
        this.merchantRepository = merchantRepository;
        this.merchantQrCodeRepository = merchantQrCodeRepository;
        this.storageRoot = properties.storageDirectory().toAbsolutePath().normalize();
        this.merchantAddressRepository = merchantAddressRepository;
        this.websiteSectionrepository = websiteSectionrepository;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void createForCustomer(Customer customer) {
        customer.setQrCodePath(ensureStored("customers", customer.getId(), customer.getCustomerCode(),
                customer.getQrCodePath()));
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void createForMerchant(Merchant merchant) {
        merchant.setQrCodePath(ensureStored("merchants", merchant.getId(), merchant.getMerchantCode(),
                merchant.getQrCodePath()));
        if (!merchantQrCodeRepository.existsByMerchantId(merchant.getId())) {
            merchantQrCodeRepository.saveAndFlush(
                    MerchantQrCode.forMerchant(merchant.getId(), merchant.getMerchantCode()));
        }
    }

    @Transactional(readOnly = true)
    public DownloadPhoto getCustomerQrCode(Long userId) {
        Customer customer = customerRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Customer QR code not found"));
        return load(customer.getQrCodePath());
    }

    @Transactional(readOnly = true)
    public DownloadPhoto getMerchantQrCode(Long merchantId, Long ownerUserId) {
        Merchant merchant = merchantRepository.findById(merchantId)
                .filter(found -> ownerUserId.equals(found.getOwnerUserId()))
                .orElseThrow(() -> new ResourceNotFoundException("Merchant QR code not found"));
        return load(merchant.getQrCodePath());
    }

    private String ensureStored(String entityFolder, Long entityId, String code, String existingPath) {
        if (entityId == null || code == null || code.isBlank()) {
            throw new IllegalStateException("Cannot create a QR code without a persisted entity and unique code");
        }
        if (existingPath != null && !existingPath.isBlank()) {
            Path existingFile = resolveStoredPath(existingPath);
            try {
                if (Files.exists(existingFile)) {
                    Path realRoot = storageRoot.toRealPath();
                    Path realFile = existingFile.toRealPath();
                    if (!realFile.startsWith(realRoot) || !Files.isRegularFile(realFile)) {
                        throw new IllegalStateException("Stored QR code path is invalid");
                    }
                    return existingPath;
                }
            } catch (IOException ex) {
                throw new IllegalStateException("Could not validate the stored QR code path", ex);
            }
        }

        String relativePath = entityFolder + "/" + entityId + ".png";
        Path destination = resolveStoredPath(relativePath);
        try {
            Files.createDirectories(storageRoot);
            Path realRoot = storageRoot.toRealPath();
            Files.createDirectories(destination.getParent());
            Path realParent = destination.getParent().toRealPath();
            if (!realParent.startsWith(realRoot)) {
                throw new IllegalStateException("QR code directory is outside the configured storage directory");
            }
            if (Files.exists(destination)) {
                Path realDestination = destination.toRealPath();
                if (!realDestination.startsWith(realRoot)) {
                    throw new IllegalStateException("QR code image is outside the configured storage directory");
                }
                if (!Files.isRegularFile(realDestination)) {
                    throw new IOException("QR code path is not a regular file");
                }
                return relativePath;
            }

            String payload = ("customers".equals(entityFolder) ? "CUSTOMER:" : "MERCHANT:") + code;
            byte[] image = encode(payload);
            Path temporaryFile = Files.createTempFile(realParent, entityId + "-", ".tmp");
            boolean created;
            try {
                Files.write(temporaryFile, image);
                try {
                    Files.move(temporaryFile, destination);
                    created = true;
                } catch (FileAlreadyExistsException ex) {
                    verifyExistingImage(destination, realRoot);
                    created = false;
                }
            } finally {
                Files.deleteIfExists(temporaryFile);
            }
            if (created) {
                registerRollbackCleanup(destination);
            }
            return relativePath;
        } catch (IOException | WriterException ex) {
            throw new IllegalStateException("Could not generate or store QR code image", ex);
        }
    }

    private static void verifyExistingImage(Path destination, Path realRoot) throws IOException {
        Path realDestination = destination.toRealPath();
        if (!realDestination.startsWith(realRoot) || !Files.isRegularFile(realDestination)) {
            throw new IOException("Existing QR code path is invalid");
        }
    }

    private byte[] encode(String payload) throws WriterException, IOException {
        BitMatrix matrix = new QRCodeWriter().encode(payload, BarcodeFormat.QR_CODE, IMAGE_SIZE, IMAGE_SIZE,
                Map.of(EncodeHintType.ERROR_CORRECTION, ErrorCorrectionLevel.M,
                        EncodeHintType.MARGIN, 2));
        BufferedImage image = new BufferedImage(IMAGE_SIZE, IMAGE_SIZE, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < IMAGE_SIZE; y++) {
            for (int x = 0; x < IMAGE_SIZE; x++) {
                image.setRGB(x, y, matrix.get(x, y) ? 0x000000 : 0xFFFFFF);
            }
        }
        try (ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            if (!ImageIO.write(image, "PNG", output)) {
                throw new IOException("PNG image writer is not available");
            }
            return output.toByteArray();
        }
    }

    private DownloadPhoto load(String storedPath) {
        if (storedPath == null || storedPath.isBlank()) {
            throw new ResourceNotFoundException("QR code image not found");
        }
        Path imagePath = resolveStoredPath(storedPath);
        try {
            Path realRoot = storageRoot.toRealPath();
            Path realImage = imagePath.toRealPath();
            if (!realImage.startsWith(realRoot) || !Files.isRegularFile(realImage)) {
                throw new ResourceNotFoundException("QR code image not found");
            }
            return new DownloadPhoto(new FileSystemResource(realImage));
        } catch (IOException ex) {
            throw new ResourceNotFoundException("QR code image not found");
        }
    }

    private Path resolveStoredPath(String storedPath) {
        try {
            Path relativePath = Path.of(storedPath);
            if (relativePath.isAbsolute()) {
                throw new ResourceNotFoundException("QR code image not found");
            }
            Path resolved = storageRoot.resolve(relativePath).normalize();
            if (!resolved.startsWith(storageRoot) || resolved.equals(storageRoot)) {
                throw new ResourceNotFoundException("QR code image not found");
            }
            return resolved;
        } catch (InvalidPathException ex) {
            throw new ResourceNotFoundException("QR code image not found");
        }
    }

    private void registerRollbackCleanup(Path imagePath) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                if (status != STATUS_COMMITTED) {
                    try {
                        Files.deleteIfExists(imagePath);
                    } catch (IOException ex) {
                        log.warn("Could not remove QR code image after registration rollback: {}", imagePath, ex);
                    }
                }
            }
        });
    }

    public MerchantWebsiteResponse getMerchantWebsiteFromQrCode(String merchantCode) {
        Merchant merchantEntity = merchantRepository.findByMerchantCode(merchantCode)
                .orElseThrow(() -> new RuntimeException(
                        "Merchant not found for merchant code: " + merchantCode
                ));
        MerchantDto merchant = new MerchantDto(
                merchantEntity.getId(),
                merchantEntity.getCategoryId(),
                merchantEntity.getOwnerUserId(),
                merchantEntity.getMobileNumber(),
                merchantEntity.getBusinessName(),
                merchantEntity.getBusinessDescription(),
                merchantEntity.getEmail(),
                merchantEntity.getStatus(),
                merchantEntity.getMerchantCode(),
                merchantEntity.getQrCodePath(),
                merchantEntity.getReviewRatingLink()
        );

        AddressResponse addressResponse = merchantAddressRepository.findByMerchantIdAndPrimaryTrue(merchant.getMerchantId())
                .map(address -> new AddressResponse(
                        address.id(),
                        address.addressLine1(),
                        address.addressLine2(),
                        address.city(),
                        address.state(),
                        address.pincode(),
                        address.latitude(),
                        address.longitude(),
                        address.primary()
                ))
                .orElseThrow(() -> new RuntimeException("Address not found for merchantId: " + merchant.getMerchantId()));

        List<MerchantWebsiteSectionResponse> merchantWebsiteSectionList=
                websiteSectionrepository.findByMerchantId(merchant.getMerchantId());

        MerchantWebsiteResponse merchantWebsiteResponse = new MerchantWebsiteResponse();
        merchantWebsiteResponse.setMerchantDto((merchant));
        merchantWebsiteResponse.setAddressResponse(addressResponse);
        merchantWebsiteResponse.setMerchantWebsiteSectionList(merchantWebsiteSectionList);

        return merchantWebsiteResponse;
    }

    public record DownloadPhoto(Resource resource) {
    }
}
