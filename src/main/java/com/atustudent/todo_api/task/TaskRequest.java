package com.atustudent.todo_api.task;

/** Request body for creating or updating a task. */
public record TaskRequest(String title, Boolean completed) {
}
