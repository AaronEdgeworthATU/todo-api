package com.atustudent.todo_api.task;

/**
 * A single to-do item. Immutable; updates create a new instance.
 * time and notes are optional free text (null when not set).
 */
public record Task(long id, String title, String time, String notes, boolean completed) {
}
