package com.findback.common.mail;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

@Service
@Profile("!prod")
public class ConsoleEmailService implements EmailService {

	private static final Logger log = LoggerFactory.getLogger(ConsoleEmailService.class);

	@Override
	public void sendEmail(String to, String subject, String body) {
		log.info("[DEV EMAIL]\nTo: {}\nSubject: {}\n{}", to, subject, body);
	}
}
