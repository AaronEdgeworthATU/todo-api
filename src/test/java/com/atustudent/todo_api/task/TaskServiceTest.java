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
		Task task = service.create(new TaskRequest("  Buy milk  ", null, null, null));

		assertThat(task.id()).isEqualTo(1L);
		assertThat(task.title()).isEqualTo("Buy milk");
		assertThat(task.time()).isNull();
		assertThat(task.notes()).isNull();
		assertThat(task.completed()).isFalse();
		assertThat(service.findAll()).containsExactly(task);
	}

	@Test
	void createStoresTrimmedTimeAndNotes() {
		Task task = service.create(new TaskRequest("Gym", " 18:30 ", " Leg day ", null));

		assertThat(task.time()).isEqualTo("18:30");
		assertThat(task.notes()).isEqualTo("Leg day");
	}

	@Test
	void createRejectsBlankTitle() {
		assertThatThrownBy(() -> service.create(new TaskRequest("   ", null, null, false)))
				.isInstanceOf(IllegalArgumentException.class);
		assertThat(service.findAll()).isEmpty();
	}

	@Test
	void updateChangesTitleAndKeepsOmittedFields() {
		Task created = service.create(new TaskRequest("Write report", "10:00", "Draft first", true));

		Task updated = service.update(created.id(), new TaskRequest("Write final report", null, null, null))
				.orElseThrow();

		assertThat(updated.title()).isEqualTo("Write final report");
		assertThat(updated.time()).isEqualTo("10:00");
		assertThat(updated.notes()).isEqualTo("Draft first");
		assertThat(updated.completed()).isTrue();
	}

	@Test
	void updateCanChangeAndClearOptionalFields() {
		Task created = service.create(new TaskRequest("Call dentist", "09:00", "Ask about Friday", false));

		Task updated = service.update(created.id(), new TaskRequest("Call dentist", "14:00", "", null))
				.orElseThrow();

		assertThat(updated.time()).isEqualTo("14:00");
		assertThat(updated.notes()).isNull();
	}

	@Test
	void updateReturnsEmptyForUnknownId() {
		assertThat(service.update(99, new TaskRequest("x", null, null, false))).isEmpty();
	}

	@Test
	void deleteRemovesTask() {
		Task task = service.create(new TaskRequest("Temp", null, null, false));

		assertThat(service.delete(task.id())).isTrue();
		assertThat(service.findById(task.id())).isEmpty();
		assertThat(service.delete(task.id())).isFalse();
	}
}
