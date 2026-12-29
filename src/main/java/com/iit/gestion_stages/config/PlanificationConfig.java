package com.iit.gestion_stages.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/** Active les tâches planifiées (@Scheduled) : rappels de soutenance. */
@Configuration
@EnableScheduling
public class PlanificationConfig {
}
