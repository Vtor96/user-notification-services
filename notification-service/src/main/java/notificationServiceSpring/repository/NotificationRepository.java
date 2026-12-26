package notificationServiceSpring.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import notificationServiceSpring.model.Notification;

public interface NotificationRepository extends JpaRepository<Notification, Long> {
}
