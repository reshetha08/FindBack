package com.findback;

import java.util.TimeZone;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class FindbackApplication {

	// Runs once when the class loads, before Spring connects to the database.
	// Postgres does not accept the old name "Asia/Calcutta" that Windows reports.
	static {
		TimeZone.setDefault(TimeZone.getTimeZone("Asia/Kolkata"));
	}

	public static void main(String[] args) {
		SpringApplication.run(FindbackApplication.class, args);
	}

}
