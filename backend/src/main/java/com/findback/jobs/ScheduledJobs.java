package com.findback.jobs;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "app.jobs.enabled", havingValue = "true", matchIfMissing = true)
public class ScheduledJobs {

	private static final Logger log = LoggerFactory.getLogger(ScheduledJobs.class);

	private final ScheduledJobsService jobsService;

	public ScheduledJobs(ScheduledJobsService jobsService) {
		this.jobsService = jobsService;
	}

	@Scheduled(cron = "${app.jobs.cron}", zone = "${app.timezone:Asia/Kolkata}")
	public void runNightlyJobs() {
		int pendingDrop = jobsService.runPendingDrop();
		int reminder = jobsService.runReminder();
		int notCollected = jobsService.runNotCollected();
		int openExpiry = jobsService.runOpenExpiry();
		int cleanup = jobsService.runCleanup();
		log.info(
				"Nightly jobs completed: pendingDrop={}, reminder={}, notCollected={}, openExpiry={}, cleanup={}",
				pendingDrop, reminder, notCollected, openExpiry, cleanup);
	}
}
