package com.atustudent.todo_api.task;

/**
 * Request body for creating or updating a task.
 * Only title is required; on update, fields left out keep their current value.
 */
public record TaskRequest(String title, String time, String notes, Boolean completed) {
}
