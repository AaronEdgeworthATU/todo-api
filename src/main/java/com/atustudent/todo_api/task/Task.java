package com.atustudent.todo_api.task;

/** A single to-do item. Immutable; updates create a new instance. */
public record Task(long id, String title, boolean completed) {
}
