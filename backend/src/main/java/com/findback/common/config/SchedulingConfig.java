package com.findback.common.config;

import java.time.Clock;
import java.time.ZoneId;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

@Configuration
@EnableScheduling
public class SchedulingConfig {

	@Bean
	public Clock clock(@Value("${app.timezone:Asia/Kolkata}") String timezone) {
		return Clock.system(ZoneId.of(timezone));
	}
}
