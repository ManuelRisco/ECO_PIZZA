package com.ecopizza.notifications.application.port.out;

import java.util.List;

public interface NotificationRecipientPort {

    List<String> findActiveAdminEmails();
}
