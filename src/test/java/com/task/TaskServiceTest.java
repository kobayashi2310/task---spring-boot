package com.task;

import com.task.dto.TaskDto;
import com.task.exception.task.ResourceNotFoundException;
import com.task.model.Task;
import com.task.model.User;
import com.task.repository.TaskRepository;
import com.task.service.task.TaskService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class TaskServiceTest {

    @Mock
    private TaskRepository taskRepository;

    @InjectMocks
    private TaskService taskService;

    private User user;
    private Task task;
    private TaskDto taskDto;

    @BeforeEach
    void setUp() {
        user = new User();
        user.setId(1L);
        user.setUsername("testuser");

        task = new Task();
        task.setId(100L);
        task.setTitle("Test Title");
        task.setDescription("Test Description");
        task.setUser(user);
        task.setCompleted(false);

        taskDto = new TaskDto();
        taskDto.setTitle("New Title");
        taskDto.setDescription("New Description");
        taskDto.setCompleted(true);
    }

    @Test
    @DisplayName("タスク作成が成功する")
    void createTask_shouldReturnSavedTask() {
        given(taskRepository.save(any(Task.class))).willReturn(task);

        TaskDto result = taskService.createTask(taskDto, user);

        assertThat(result).isNotNull();
        assertThat(result.getTitle()).isEqualTo(task.getTitle());
    }

    @Test
    @DisplayName("タスク更新が成功する")
    void updateTask_whenTaskExistsAndUserIsOwner_shouldUpdateTask() {
        given(taskRepository.findById(100L)).willReturn(Optional.of(task));
        given(taskRepository.save(any(Task.class))).willAnswer(invocation -> invocation.getArgument(0));

        TaskDto updatedDto = taskService.updateTask(100L, taskDto, 1L);

        assertThat(updatedDto).isNotNull();
        assertThat(updatedDto.getTitle()).isEqualTo("New Title");
        assertThat(updatedDto.isCompleted()).isTrue();
    }


    @Test
    @DisplayName("存在しないタスクを更新しようとすると例外が発生する")
    void updateTask_whenTaskNotFound_shouldThrowResourceNotFoundException() {

        given(taskRepository.findById(999L)).willReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> {
            taskService.updateTask(999L, taskDto, 1L);
        });
    }

    @Test
    @DisplayName("他人のタスクを更新しようとすると例外が発生する")
    void updateTask_whenUserIsNotOwner_shouldThrowAccessDeniedException() {
        given(taskRepository.findById(100L)).willReturn(Optional.of(task));
        Long otherUserId = 2L;

        assertThrows(AccessDeniedException.class, () -> {
            taskService.updateTask(100L, taskDto, otherUserId);
        });
    }

    @Test
    @DisplayName("タスク削除が成功する")
    void deleteTask_whenTaskExistsAndUserIsOwner_shouldDeleteTask() {
        given(taskRepository.findById(100L)).willReturn(Optional.of(task));

        taskService.deleteTask(100L, 1L);

        verify(taskRepository, times(1)).delete(task);
    }




}
