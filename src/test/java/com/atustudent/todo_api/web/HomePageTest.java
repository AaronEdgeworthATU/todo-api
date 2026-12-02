package com.atustudent.todo_api.web;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.forwardedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

/** Checks the home page routes and that the static page is served. */
@SpringBootTest
@AutoConfigureMockMvc
class HomePageTest {

	@Autowired
	private MockMvc mockMvc;

	@Test
	void homeForwardsToStaticPage() throws Exception {
		mockMvc.perform(get("/home"))
				.andExpect(status().isOk())
				.andExpect(forwardedUrl("/home.html"));
	}

	@Test
	void rootRedirectsToHome() throws Exception {
		mockMvc.perform(get("/"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/home"));
	}

	@Test
	void staticPageIsServed() throws Exception {
		mockMvc.perform(get("/home.html"))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("<table>")));
	}
}
