package com.atustudent.todo_api.task;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Web-layer tests: only the controller is loaded, the service is mocked,
 * and requests go through Spring MVC without starting a real server.
 */
@WebMvcTest(TaskController.class)
class TaskControllerTest {

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private TaskService service;

	@Test
	void listReturnsAllTasks() throws Exception {
		when(service.findAll()).thenReturn(List.of(
				new Task(1, "Buy milk", "09:00", "Semi-skimmed", false),
				new Task(2, "Walk dog", null, null, true)));

		mockMvc.perform(get("/api/tasks"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(2))
				.andExpect(jsonPath("$[0].title").value("Buy milk"))
				.andExpect(jsonPath("$[1].completed").value(true));
	}

	@Test
	void getReturnsTaskWhenFound() throws Exception {
		when(service.findById(1)).thenReturn(Optional.of(new Task(1, "Buy milk", "09:00", "Semi-skimmed", false)));

		mockMvc.perform(get("/api/tasks/1"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(1))
				.andExpect(jsonPath("$.title").value("Buy milk"))
				.andExpect(jsonPath("$.time").value("09:00"))
				.andExpect(jsonPath("$.notes").value("Semi-skimmed"));
	}

	@Test
	void getReturns404WhenMissing() throws Exception {
		when(service.findById(99)).thenReturn(Optional.empty());

		mockMvc.perform(get("/api/tasks/99"))
				.andExpect(status().isNotFound());
	}

	@Test
	void createReturns201WithLocationHeader() throws Exception {
		when(service.create(any(TaskRequest.class))).thenReturn(new Task(5, "New task", null, null, false));

		mockMvc.perform(post("/api/tasks")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"title\":\"New task\"}"))
				.andExpect(status().isCreated())
				.andExpect(header().string("Location", "/api/tasks/5"))
				.andExpect(jsonPath("$.id").value(5));
	}

	@Test
	void createReturns400ForBlankTitle() throws Exception {
		when(service.create(any(TaskRequest.class)))
				.thenThrow(new IllegalArgumentException("title must not be blank"));

		mockMvc.perform(post("/api/tasks")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"title\":\"  \"}"))
				.andExpect(status().isBadRequest());
	}

	@Test
	void updateReturns404WhenMissing() throws Exception {
		when(service.update(eq(99L), any(TaskRequest.class))).thenReturn(Optional.empty());

		mockMvc.perform(put("/api/tasks/99")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"title\":\"x\"}"))
				.andExpect(status().isNotFound());
	}

	@Test
	void deleteReturns204WhenRemoved() throws Exception {
		when(service.delete(1)).thenReturn(true);

		mockMvc.perform(delete("/api/tasks/1"))
				.andExpect(status().isNoContent());
	}
}
