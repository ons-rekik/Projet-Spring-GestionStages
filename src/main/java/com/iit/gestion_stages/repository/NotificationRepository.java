package com.iit.gestion_stages.repository;

import com.iit.gestion_stages.entity.Notification;
import com.iit.gestion_stages.entity.enums.Role;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface NotificationRepository extends JpaRepository<Notification, Long> {

    List<Notification> findByDestinataireIdOrderByDateCreationDesc(Long destinataireId);

    List<Notification> findByDestinataireRoleOrderByDateCreationDesc(Role role);

    long countByDestinataireIdAndLueFalse(Long destinataireId);

    long countByDestinataireRoleAndLueFalse(Role role);
}