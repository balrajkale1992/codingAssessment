package com.wex.corporatepayments.service;

import com.wex.corporatepayments.api.ConvertedPurchaseResponse;
import com.wex.corporatepayments.api.CreatePurchaseRequest;
import com.wex.corporatepayments.api.PurchaseResponse;
import com.wex.corporatepayments.domain.PurchaseTransaction;
import com.wex.corporatepayments.exception.BadRequestException;
import com.wex.corporatepayments.exception.ConversionRateUnavailableException;
import com.wex.corporatepayments.exception.PurchaseNotFoundException;
import com.wex.corporatepayments.repository.PurchaseTransactionRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PurchaseService {

    private static final int CENT_SCALE = 2;

    private final PurchaseTransactionRepository repository;
    private final ExchangeRateProvider exchangeRateProvider;

    public PurchaseService(PurchaseTransactionRepository repository, ExchangeRateProvider exchangeRateProvider) {
        this.repository = repository;
        this.exchangeRateProvider = exchangeRateProvider;
    }

    @Transactional
    public PurchaseResponse create(CreatePurchaseRequest request) {
        BigDecimal roundedAmount = request.purchaseAmount().setScale(CENT_SCALE, RoundingMode.HALF_UP);
        if (roundedAmount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BadRequestException("purchaseAmount must round to a positive amount of at least 0.01");
        }

        PurchaseTransaction saved = repository.save(new PurchaseTransaction(
                request.description().trim(),
                request.transactionDate(),
                roundedAmount));

        return PurchaseResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public PurchaseResponse get(UUID id) {
        return PurchaseResponse.from(findPurchase(id));
    }

    @Transactional(readOnly = true)
    public ConvertedPurchaseResponse convert(UUID id, String country) {
        PurchaseTransaction purchase = findPurchase(id);
        ExchangeRate rate = exchangeRateProvider.findRate(country.trim(), purchase.getTransactionDate())
                .filter(candidate -> isWithinSixMonths(candidate.recordDate(), purchase.getTransactionDate()))
                .orElseThrow(() -> new ConversionRateUnavailableException(
                        "Purchase cannot be converted to the target currency because no Treasury exchange rate is available within six months on or before the transaction date."));

        BigDecimal convertedAmount = purchase.getPurchaseAmount()
                .multiply(rate.exchangeRate())
                .setScale(CENT_SCALE, RoundingMode.HALF_UP);

        return new ConvertedPurchaseResponse(
                purchase.getId(),
                purchase.getDescription(),
                purchase.getTransactionDate(),
                purchase.getPurchaseAmount(),
                rate.country(),
                rate.currency(),
                rate.recordDate(),
                rate.exchangeRate(),
                convertedAmount);
    }

    private PurchaseTransaction findPurchase(UUID id) {
        return repository.findById(id).orElseThrow(() -> new PurchaseNotFoundException(id));
    }

    private boolean isWithinSixMonths(LocalDate rateDate, LocalDate purchaseDate) {
        return !rateDate.isAfter(purchaseDate) && !rateDate.isBefore(purchaseDate.minusMonths(6));
    }
}
