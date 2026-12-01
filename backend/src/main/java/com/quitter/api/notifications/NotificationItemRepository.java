package com.quitter.api.notifications;

import com.quitter.api.user.AppUser;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface NotificationItemRepository extends JpaRepository<NotificationItem, Long> {
    List<NotificationItem> findByUserOrderByCreatedAtDesc(AppUser user);
}
