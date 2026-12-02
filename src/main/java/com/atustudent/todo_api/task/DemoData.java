package com.atustudent.todo_api.task;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Adds a few sample tasks when the app starts, so the home page has
 * something to show in a demo. Turn off with app.demo-data.enabled=false.
 */
@Configuration
@ConditionalOnProperty(name = "app.demo-data.enabled", havingValue = "true", matchIfMissing = true)
public class DemoData {

	private static final Logger log = LoggerFactory.getLogger(DemoData.class);

	private static final List<TaskRequest> SAMPLE_TASKS = List.of(
			new TaskRequest("Team stand-up", "09:00", "Share yesterday's progress", true),
			new TaskRequest("Review pull requests", "10:30", "Check the CI results first", null),
			new TaskRequest("Lunch", "13:00", null, null),
			new TaskRequest("Update the README", "15:00", "Add the home page URL", null),
			new TaskRequest("Gym", "18:30", "Leg day", null));

	@Bean
	ApplicationRunner loadDemoData(TaskService service) {
		return args -> {
			SAMPLE_TASKS.forEach(service::create);
			log.info("Loaded {} demo tasks", SAMPLE_TASKS.size());
		};
	}
}
