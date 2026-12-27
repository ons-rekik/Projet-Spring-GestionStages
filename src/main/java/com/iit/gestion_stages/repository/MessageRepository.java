package com.iit.gestion_stages.repository;

import com.iit.gestion_stages.entity.Message;
import com.iit.gestion_stages.entity.enums.Role;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface MessageRepository extends JpaRepository<Message, Long> {
    List<Message> findByStageIdOrderByDateEnvoiAsc(Long stageId);
    long countByStageIdAndLuFalseAndAuteurRoleNot(Long stageId, Role role);
}