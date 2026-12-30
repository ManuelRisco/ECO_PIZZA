package com.ecopizza.notifications.application.port.out;

import java.util.List;

public interface EmailSenderPort {

    boolean isOperational();

    String resolveFromAddress();

    void sendHtml(List<String> toAddresses, String fromDisplayName, String subject, String htmlBody) throws Exception;

    void sendHtmlWithAttachment(
            List<String> toAddresses,
            String fromDisplayName,
            String subject,
            String htmlBody,
            String attachmentFilename,
            byte[] attachmentBytes,
            String contentType
    ) throws Exception;
}
