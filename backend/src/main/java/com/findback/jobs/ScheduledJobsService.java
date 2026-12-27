package com.findback.jobs;

import com.findback.claim.ClaimRepository;
import com.findback.common.exception.NotFoundException;
import com.findback.item.ItemRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class ScheduledJobsService {

	private static final Logger log = LoggerFactory.getLogger(ScheduledJobsService.class);

	private final ItemRepository itemRepository;
	private final ClaimRepository claimRepository;
	private final JobItemProcessor processor;
	private final Clock clock;
	private final int pendingDropDays;
	private final int acceptedReminderDays;
	private final int acceptedExpireDays;
	private final int openExpireDays;
	private final int retentionDays;

	public ScheduledJobsService(
			ItemRepository itemRepository,
			ClaimRepository claimRepository,
			JobItemProcessor processor,
			Clock clock,
			@Value("${app.jobs.pending-drop-days:3}") int pendingDropDays,
			@Value("${app.jobs.accepted-reminder-days:7}") int acceptedReminderDays,
			@Value("${app.jobs.accepted-expire-days:14}") int acceptedExpireDays,
			@Value("${app.jobs.open-expire-days:30}") int openExpireDays,
			@Value("${app.jobs.retention-days:30}") int retentionDays) {
		this.itemRepository = itemRepository;
		this.claimRepository = claimRepository;
		this.processor = processor;
		this.clock = clock;
		this.pendingDropDays = pendingDropDays;
		this.acceptedReminderDays = acceptedReminderDays;
		this.acceptedExpireDays = acceptedExpireDays;
		this.openExpireDays = openExpireDays;
		this.retentionDays = retentionDays;
	}

	public int runJobByName(String name) {
		return switch (name) {
			case "pending-drop" -> runPendingDrop();
			case "reminder" -> runReminder();
			case "not-collected" -> runNotCollected();
			case "open-expiry" -> runOpenExpiry();
			case "cleanup" -> runCleanup();
			default -> throw new NotFoundException("Unknown job: " + name);
		};
	}

	public int runPendingDrop() {
		Instant now = clock.instant();
		Instant cutoff = now.minus(pendingDropDays, ChronoUnit.DAYS);
		List<Long> ids = itemRepository.findPendingDropIdsCreatedBefore(cutoff);
		int processed = 0;
		for (Long id : ids) {
			try {
				if (processor.processPendingDrop(id, cutoff, now, pendingDropDays)) {
					processed++;
				}
			} catch (Exception ex) {
				log.error("pending-drop job failed for item id={}", id, ex);
			}
		}
		return processed;
	}

	public int runReminder() {
		Instant now = clock.instant();
		Instant cutoff = now.minus(acceptedReminderDays, ChronoUnit.DAYS);
		List<Long> ids = claimRepository.findAcceptedIdsForReminder(cutoff);
		int processed = 0;
		for (Long id : ids) {
			try {
				if (processor.processReminder(id, cutoff, now)) {
					processed++;
				}
			} catch (Exception ex) {
				log.error("reminder job failed for claim id={}", id, ex);
			}
		}
		return processed;
	}

	public int runNotCollected() {
		Instant now = clock.instant();
		Instant cutoff = now.minus(acceptedExpireDays, ChronoUnit.DAYS);
		List<Long> ids = claimRepository.findAcceptedIdsForNotCollected(cutoff);
		int processed = 0;
		for (Long id : ids) {
			try {
				if (processor.processNotCollected(id, cutoff, now, acceptedExpireDays)) {
					processed++;
				}
			} catch (Exception ex) {
				log.error("not-collected job failed for claim id={}", id, ex);
			}
		}
		return processed;
	}

	public int runOpenExpiry() {
		Instant now = clock.instant();
		Instant cutoff = now.minus(openExpireDays, ChronoUnit.DAYS);
		List<Long> ids = itemRepository.findOpenIdsForExpiry(cutoff);
		int processed = 0;
		for (Long id : ids) {
			try {
				if (processor.processOpenExpiry(id, cutoff, now)) {
					processed++;
				}
			} catch (Exception ex) {
				log.error("open-expiry job failed for item id={}", id, ex);
			}
		}
		return processed;
	}

	public int runCleanup() {
		Instant now = clock.instant();
		Instant cutoff = now.minus(retentionDays, ChronoUnit.DAYS);
		List<Long> ids = itemRepository.findClosedIdsWithPrivateData(cutoff);
		int processed = 0;
		for (Long id : ids) {
			try {
				if (processor.processCleanup(id, cutoff)) {
					processed++;
				}
			} catch (Exception ex) {
				log.error("cleanup job failed for item id={}", id, ex);
			}
		}
		return processed;
	}
}
