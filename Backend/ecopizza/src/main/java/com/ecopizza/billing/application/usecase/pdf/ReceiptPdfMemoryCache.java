package com.ecopizza.billing.application.usecase.pdf;

import java.util.concurrent.ConcurrentHashMap;

public class ReceiptPdfMemoryCache {

    private final ConcurrentHashMap<Integer, byte[]> receiptPdfBytes = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<Integer, byte[]> creditNotePdfBytes = new ConcurrentHashMap<>();

    public byte[] getReceiptPdf(Integer orderId) {
        return receiptPdfBytes.get(orderId);
    }

    public void putReceiptPdf(Integer orderId, byte[] bytes) {
        if (orderId != null && bytes != null) {
            receiptPdfBytes.put(orderId, bytes);
        }
    }

    public void evictReceiptPdf(Integer orderId) {
        if (orderId != null) {
            receiptPdfBytes.remove(orderId);
        }
    }

    public byte[] getCreditNotePdf(Integer orderId) {
        return creditNotePdfBytes.get(orderId);
    }

    public void putCreditNotePdf(Integer orderId, byte[] bytes) {
        if (orderId != null && bytes != null) {
            creditNotePdfBytes.put(orderId, bytes);
        }
    }

    public void evictCreditNotePdf(Integer orderId) {
        if (orderId != null) {
            creditNotePdfBytes.remove(orderId);
        }
    }
}
