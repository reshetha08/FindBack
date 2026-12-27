package com.findback.jobs;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/jobs")
@PreAuthorize("hasRole('COORDINATOR')")
public class AdminJobController {

	private final ScheduledJobsService jobsService;

	public AdminJobController(ScheduledJobsService jobsService) {
		this.jobsService = jobsService;
	}

	@PostMapping("/{name}/run")
	public JobRunResponse runJob(@PathVariable String name) {
		return new JobRunResponse(jobsService.runJobByName(name));
	}
}
