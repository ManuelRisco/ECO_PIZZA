package com.ecopizza.billing.infrastructure.config;

import com.ecopizza.billing.application.port.in.ElectronicBillingUseCase;
import com.ecopizza.billing.application.port.in.IdentityDocumentLookupUseCase;
import com.ecopizza.billing.application.port.out.BillingCustomerPort;
import com.ecopizza.billing.application.port.out.BillingOrderPort;
import com.ecopizza.billing.application.port.out.BillingSequencePort;
import com.ecopizza.billing.application.port.out.DniExternalProviderPort;
import com.ecopizza.billing.application.port.out.ElectronicBillingProviderPort;
import com.ecopizza.billing.application.port.out.FallbackReceiptPdfGeneratorPort;
import com.ecopizza.billing.application.port.out.IdentityDocumentCachePort;
import com.ecopizza.billing.application.port.out.RucExternalProviderPort;
import com.ecopizza.billing.application.usecase.ElectronicBillingFacade;
import com.ecopizza.billing.application.usecase.creditnote.EmitCreditNoteUseCase;
import com.ecopizza.billing.application.usecase.identitylookup.LookupIdentityDocumentUseCase;
import com.ecopizza.billing.application.usecase.pdf.DownloadReceiptPdfUseCase;
import com.ecopizza.billing.application.usecase.pdf.ReceiptPdfMemoryCache;
import com.ecopizza.billing.application.usecase.receipt.EmitElectronicReceiptUseCase;
import com.ecopizza.billing.domain.valueobject.BillingSeriesConfig;
import com.ecopizza.shared.domain.port.out.CachePort;
import com.ecopizza.shared.domain.port.out.TransactionPort;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class BillingModuleConfig {

    @Bean
    public BillingSeriesConfig billingSeriesConfig(
            @Value("${nubefact.factura.serie:FFF1}") String facturaSerie,
            @Value("${nubefact.nc.serie:FFF1}") String ncSerie) {
        return new BillingSeriesConfig(BillingSeriesConfig.DEFAULT_BOLETA_SERIE, facturaSerie, ncSerie);
    }

    @Bean
    public ReceiptPdfMemoryCache receiptPdfMemoryCache() {
        return new ReceiptPdfMemoryCache();
    }

    @Bean
    public IdentityDocumentLookupUseCase identityDocumentLookupUseCase(
            BillingCustomerPort customerPort,
            DniExternalProviderPort dniExternalProvider,
            RucExternalProviderPort rucExternalProvider,
            IdentityDocumentCachePort documentCachePort,
            TransactionPort transactionPort,
            CachePort cachePort) {
        return new LookupIdentityDocumentUseCase(
                customerPort, dniExternalProvider, rucExternalProvider, documentCachePort, transactionPort, cachePort);
    }

    @Bean
    public EmitElectronicReceiptUseCase emitElectronicReceiptUseCase(
            BillingOrderPort orderPort,
            BillingCustomerPort customerPort,
            IdentityDocumentLookupUseCase identityLookup,
            ElectronicBillingProviderPort billingProvider,
            BillingSequencePort billingSequencePort,
            TransactionPort transactionPort,
            CachePort cachePort,
            ReceiptPdfMemoryCache pdfMemoryCache,
            BillingSeriesConfig seriesConfig) {
        return new EmitElectronicReceiptUseCase(
                orderPort, customerPort, identityLookup, billingProvider,
                billingSequencePort, transactionPort, cachePort, pdfMemoryCache, seriesConfig);
    }

    @Bean
    public EmitCreditNoteUseCase emitCreditNoteUseCase(
            BillingOrderPort orderPort,
            ElectronicBillingProviderPort billingProvider,
            BillingSequencePort billingSequencePort,
            TransactionPort transactionPort,
            ReceiptPdfMemoryCache pdfMemoryCache,
            BillingSeriesConfig seriesConfig) {
        return new EmitCreditNoteUseCase(
                orderPort, billingProvider, billingSequencePort, transactionPort, pdfMemoryCache, seriesConfig);
    }

    @Bean
    public DownloadReceiptPdfUseCase downloadReceiptPdfUseCase(
            BillingOrderPort orderPort,
            ElectronicBillingProviderPort billingProvider,
            FallbackReceiptPdfGeneratorPort fallbackPdfGenerator,
            EmitElectronicReceiptUseCase emitReceiptUseCase,
            ReceiptPdfMemoryCache pdfMemoryCache) {
        return new DownloadReceiptPdfUseCase(
                orderPort, billingProvider, fallbackPdfGenerator, emitReceiptUseCase, pdfMemoryCache);
    }

    @Bean
    public ElectronicBillingUseCase electronicBillingUseCase(
            EmitElectronicReceiptUseCase emitReceiptUseCase,
            EmitCreditNoteUseCase emitCreditNoteUseCase,
            DownloadReceiptPdfUseCase downloadPdfUseCase) {
        return new ElectronicBillingFacade(emitReceiptUseCase, emitCreditNoteUseCase, downloadPdfUseCase);
    }
}
