package com.atustudent.todo_api.task;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class TaskServiceTest {

	private TaskService service;

	@BeforeEach
	void setUp() {
		service = new TaskService();
	}

	@Test
	void createAssignsIdAndDefaultsToNotCompleted() {
		Task task = service.create(new TaskRequest("  Buy milk  ", null));

		assertThat(task.id()).isEqualTo(1L);
		assertThat(task.title()).isEqualTo("Buy milk");
		assertThat(task.completed()).isFalse();
		assertThat(service.findAll()).containsExactly(task);
	}

	@Test
	void createRejectsBlankTitle() {
		assertThatThrownBy(() -> service.create(new TaskRequest("   ", false)))
				.isInstanceOf(IllegalArgumentException.class);
		assertThat(service.findAll()).isEmpty();
	}

	@Test
	void updateChangesTitleAndKeepsCompletedWhenOmitted() {
		Task created = service.create(new TaskRequest("Write report", true));

		Task updated = service.update(created.id(), new TaskRequest("Write final report", null)).orElseThrow();

		assertThat(updated.title()).isEqualTo("Write final report");
		assertThat(updated.completed()).isTrue();
	}

	@Test
	void updateReturnsEmptyForUnknownId() {
		assertThat(service.update(99, new TaskRequest("x", false))).isEmpty();
	}

	@Test
	void deleteRemovesTask() {
		Task task = service.create(new TaskRequest("Temp", false));

		assertThat(service.delete(task.id())).isTrue();
		assertThat(service.findById(task.id())).isEmpty();
		assertThat(service.delete(task.id())).isFalse();
	}
}
