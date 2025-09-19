package com.task;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.task.config.SecurityConfig;
import com.task.controller.TaskController;
import com.task.dto.TaskDto;
import com.task.security.JwtAuthenticationFilter;
import com.task.service.jwt.JwtService;
import com.task.service.task.TaskService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = TaskController.class)
@Import(SecurityConfig.class)
public class TaskControllerTest {

    @TestConfiguration
    static class ControllerTestConfig {
        @Bean
        public TaskService taskService() {
            return mock(TaskService.class);
        }

        @Bean
        public JwtService jwtService() {
            return mock(JwtService.class);
        }

        @Bean
        public AuthenticationProvider authenticationProvider() {
            return mock(AuthenticationProvider.class);
        }

        @Bean
        public UserDetailsService userDetailsService() {
            return mock(UserDetailsService.class);
        }

        @Bean
        public JwtAuthenticationFilter jwtAuthenticationFilter(JwtService jwtService, UserDetailsService userDetailsService) {
            return new JwtAuthenticationFilter(jwtService, userDetailsService);
        }
    }

    private final MockMvc mockMvc;
    private final TaskService taskService;
    private final ObjectMapper objectMapper;
    private TaskDto taskDto;

    @Autowired
    public TaskControllerTest(MockMvc mockMvc, TaskService taskService, ObjectMapper objectMapper) {
        this.mockMvc = mockMvc;
        this.taskService = taskService;
        this.objectMapper = objectMapper;
    }

    @BeforeEach
    void setUp() {
        taskDto = new TaskDto();
        taskDto.setId(1L);
        taskDto.setTitle("API Test");
        taskDto.setDescription("Test controller layer");
        taskDto.setCompleted(false);
    }

    @Test
    @DisplayName("認証なしでタスク作成APIを呼ぶと403 Forbiddenが返る (CSRF)")
    void createTask_whenNotAuthenticated_shouldReturnForbidden() throws Exception {
        mockMvc.perform(post("/api/tasks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(taskDto)))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockCustomUser
    @DisplayName("認証済みユーザーがタスクを作成すると201 Createdが返る")
    void createTask_whenAuthenticated_shouldReturnCreated() throws Exception {
        given(taskService.createTask(any(TaskDto.class), any())).willReturn(taskDto);

        mockMvc.perform(post("/api/tasks")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(taskDto)))
                .andExpect(status().isCreated())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").value(1L))
                .andExpect(jsonPath("$.title").value("API Test"));
    }

    @Test
    @WithMockCustomUser
    @DisplayName("認証済みユーザーがタスクを更新すると200 OKが返る")
    void updateTask_whenAuthenticated_shouldReturnOk() throws Exception {
        Long taskId = 1L;
        TaskDto updatedDto = new TaskDto();
        updatedDto.setTitle("Updated Title");
        updatedDto.setCompleted(true);

        given(taskService.updateTask(eq(taskId), any(TaskDto.class), any())).willReturn(updatedDto);

        mockMvc.perform(put("/api/tasks/{id}", taskId)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updatedDto)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Updated Title"))
                .andExpect(jsonPath("$.completed").value(true));
    }

}