package com.atustudent.todo_api.task;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Integration test: starts the full application context with the real
 * controller and real TaskService (nothing mocked) and walks one task
 * through its whole lifecycle via HTTP requests.
 */
@SpringBootTest
@AutoConfigureMockMvc
class TaskApiIntegrationTest {

	@Autowired
	private MockMvc mockMvc;

	@Test
	void fullTaskLifecycle() throws Exception {
		// Create
		String location = mockMvc.perform(post("/api/tasks")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"title\":\"Integration task\",\"time\":\"09:30\",\"notes\":\"Check it saves\"}"))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.title").value("Integration task"))
				.andExpect(jsonPath("$.time").value("09:30"))
				.andExpect(jsonPath("$.notes").value("Check it saves"))
				.andExpect(jsonPath("$.completed").value(false))
				.andReturn().getResponse().getHeader("Location");
		assertThat(location).startsWith("/api/tasks/");

		// Read back what the real service stored
		mockMvc.perform(get(location))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.title").value("Integration task"));

		// Update
		mockMvc.perform(put(location)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"title\":\"Integration task\",\"completed\":true}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.completed").value(true));

		// Appears in the list with the updated state
		mockMvc.perform(get("/api/tasks"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[?(@.title == 'Integration task')].completed").value(true));

		// Delete, then it is gone
		mockMvc.perform(delete(location))
				.andExpect(status().isNoContent());
		mockMvc.perform(get(location))
				.andExpect(status().isNotFound());
	}
}
