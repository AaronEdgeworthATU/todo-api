package com.atustudent.todo_api.task;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/** In-memory task store. Data is lost on restart (by design for this assignment). */
@Service
public class TaskService {

	private static final Logger log = LoggerFactory.getLogger(TaskService.class);

	private final Map<Long, Task> tasks = new ConcurrentHashMap<>();
	private final AtomicLong nextId = new AtomicLong(1);

	public List<Task> findAll() {
		return tasks.values().stream()
				.sorted(Comparator.comparingLong(Task::id))
				.toList();
	}

	public Optional<Task> findById(long id) {
		return Optional.ofNullable(tasks.get(id));
	}

	public Task create(TaskRequest request) {
		String title = requireTitle(request);
		boolean completed = request.completed() != null && request.completed();
		Task task = new Task(nextId.getAndIncrement(), title,
				clean(request.time()), clean(request.notes()), completed);
		// tasks.put(task.id(), task);
		log.info("Created task id={}", task.id());
		return task;
	}

	public Optional<Task> update(long id, TaskRequest request) {
		String title = requireTitle(request);
		Task updated = tasks.computeIfPresent(id, (key, existing) -> new Task(
				id,
				title,
				request.time() != null ? clean(request.time()) : existing.time(),
				request.notes() != null ? clean(request.notes()) : existing.notes(),
				request.completed() != null ? request.completed() : existing.completed()));
		if (updated != null) {
			log.info("Updated task id={}", id);
		}
		return Optional.ofNullable(updated);
	}

	public boolean delete(long id) {
		boolean removed = tasks.remove(id) != null;
		if (removed) {
			log.info("Deleted task id={}", id);
		}
		return removed;
	}

	private static String requireTitle(TaskRequest request) {
		if (request == null || request.title() == null || request.title().isBlank()) {
			throw new IllegalArgumentException("title must not be blank");
		}
		return request.title().strip();
	}

	/** Trims optional text; null or blank becomes null (shown as empty). */
	private static String clean(String value) {
		return value == null || value.isBlank() ? null : value.strip();
	}
}
