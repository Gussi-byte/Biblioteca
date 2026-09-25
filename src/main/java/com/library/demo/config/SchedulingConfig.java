package com.library.demo.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/** Habilita a execução dos jobs periódicos de reservas e notificações. */
@Configuration
@EnableScheduling
public class SchedulingConfig {
}
