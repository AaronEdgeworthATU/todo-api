package com.atustudent.todo_api.web;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ViewControllerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/** Maps friendly URLs to the static home page. */
@Configuration
public class WebConfig implements WebMvcConfigurer {

	@Override
	public void addViewControllers(ViewControllerRegistry registry) {
		// /home serves static/home.html; / sends the browser to /home
		registry.addViewController("/home").setViewName("forward:/home.html");
		registry.addRedirectViewController("/", "/home");
	}
}
