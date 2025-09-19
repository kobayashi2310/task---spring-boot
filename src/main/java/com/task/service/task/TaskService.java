package com.task.service.task;

import com.task.dto.TaskDto;
import com.task.exception.task.ResourceNotFoundException;
import com.task.model.Task;
import com.task.model.User;
import com.task.repository.TaskRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.transaction.annotation.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class TaskService {

    private final TaskRepository taskRepository;

    @Transactional(readOnly = true)
    public List<TaskDto> getTasksByUser(Long userId) {
        return taskRepository.findByUserId(userId)
                .stream()
                .map(TaskDto::create)
                .toList();
    }

    @Transactional
    public TaskDto createTask(TaskDto taskDto, User user) {
        Task task = Task.createTask(taskDto, user);
        Task savedTask = taskRepository.save(task);
        return TaskDto.create(savedTask);
    }

    @Transactional
    public TaskDto updateTask(Long taskId, TaskDto taskDetails, Long userId) {
        Task task = findTaskByIdAndUserId(taskId, userId);

        task.setTitle(taskDetails.getTitle());
        task.setDescription(taskDetails.getDescription());
        task.setCompleted(taskDetails.isCompleted());

        Task updatedTask = taskRepository.save(task);
        return TaskDto.of(updatedTask);
    }

    @Transactional
    public void deleteTask(Long taskId, Long userId) {
        Task task = findTaskByIdAndUserId(taskId, userId);
        taskRepository.delete(task);
    }

    private Task findTaskByIdAndUserId(Long taskId, Long userId) {
        Task task = taskRepository.findById(taskId)
                .orElseThrow(() -> new ResourceNotFoundException("Task not found with id: " + taskId));

        if (!task.getUser().getId().equals(userId)) {
            throw new AccessDeniedException("You do not have permission to access this resource");
        }

        return task;
    }

}
