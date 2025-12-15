package com.softserve.itacademy.todolist;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.softserve.itacademy.todolist.controller.TaskController;
import com.softserve.itacademy.todolist.dto.TaskDto;
import com.softserve.itacademy.todolist.model.Priority;
import com.softserve.itacademy.todolist.model.Role;
import com.softserve.itacademy.todolist.model.State;
import com.softserve.itacademy.todolist.model.Task;
import com.softserve.itacademy.todolist.model.ToDo;
import com.softserve.itacademy.todolist.model.User;
import com.softserve.itacademy.todolist.service.StateService;
import com.softserve.itacademy.todolist.service.TaskService;
import com.softserve.itacademy.todolist.service.ToDoService;
import com.softserve.itacademy.todolist.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(TaskController.class)
public class TaskControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private TaskService taskService;

    @MockBean
    private ToDoService todoService;

    @MockBean
    private StateService stateService;
    @MockBean
    private UserService userService;

    private ToDo todo;
    private State stateNew;
    private Task task;
    private TaskDto taskDto;

    @BeforeEach
    void setUp() {
        User user = new User();
        user.setId(1L);
        user.setEmail("owner@mail.com");
        user.setRole(new Role() {{ setId(1L); setName("USER"); }});
        todo = new ToDo();
        todo.setId(10L);
        todo.setTitle("My ToDo List");
        todo.setOwner(user);
        stateNew = new State();
        stateNew.setId(1L);
        stateNew.setName("NEW");
        task = new Task();
        task.setId(100L);
        task.setName("Existing Task");
        task.setPriority(Priority.LOW);
        task.setTodo(todo);
        task.setState(stateNew);
        taskDto = new TaskDto();
        taskDto.setId(100L);
        taskDto.setName("Request Task");
        taskDto.setPriority("LOW");
        taskDto.setTodoId(10L);
        taskDto.setStateId(1L);
    }

    @Test
    void getAllTasks_shouldReturnList() throws Exception {
        when(todoService.readById(10L)).thenReturn(todo);
        when(taskService.getByTodoId(10L)).thenReturn(List.of(task));
        mockMvc.perform(get("/api/users/1/todos/10/tasks")
                        .with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(task.getId()))
                .andExpect(jsonPath("$[0].name").value(task.getName()))
                .andExpect(jsonPath("$[0].todoId").value(todo.getId()));

        verify(todoService).readById(10L);
        verify(taskService).getByTodoId(10L);
    }

    @Test
    void createTask_shouldReturnCreatedTask() throws Exception {
        TaskDto newTaskDto = new TaskDto();
        newTaskDto.setName("New Task");
        newTaskDto.setPriority("HIGH");
        newTaskDto.setTodoId(10L);
        newTaskDto.setStateId(0);

        Task createdTask = new Task();
        createdTask.setId(101L);
        createdTask.setName("New Task");
        createdTask.setPriority(Priority.HIGH);
        createdTask.setTodo(todo);
        createdTask.setState(stateNew);

        when(todoService.readById(10L)).thenReturn(todo);
        when(stateService.getByName("NEW")).thenReturn(stateNew);
        when(taskService.create(any(Task.class))).thenReturn(createdTask);
        mockMvc.perform(post("/api/users/1/todos/10/tasks")
                        .with(user("admin").roles("ADMIN"))
                        .with(csrf()) // Важливо для POST запитів
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(newTaskDto)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(101L))
                .andExpect(jsonPath("$.name").value("New Task"));
    }

    @Test
    void createTask_withInvalidData_shouldReturnBadRequest() throws Exception {
        TaskDto invalidDto = new TaskDto();
        invalidDto.setName("");
        invalidDto.setPriority("HIGH");
        mockMvc.perform(post("/api/users/1/todos/10/tasks")
                        .with(user("admin").roles("ADMIN"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidDto)))
                .andExpect(status().isBadRequest());

        verify(taskService, never()).create(any());
    }

    @Test
    void updateTask_shouldReturnUpdatedTask() throws Exception {
        TaskDto updateDto = new TaskDto();
        updateDto.setName("Updated Name");
        updateDto.setPriority("MEDIUM");
        updateDto.setStateId(1L);

        when(todoService.readById(10L)).thenReturn(todo);
        when(taskService.readById(100L)).thenReturn(task);
        when(stateService.readById(1L)).thenReturn(stateNew);

        Task updatedTaskEntity = new Task();
        updatedTaskEntity.setId(100L);
        updatedTaskEntity.setName("Updated Name");
        updatedTaskEntity.setPriority(Priority.MEDIUM);
        updatedTaskEntity.setTodo(todo);
        updatedTaskEntity.setState(stateNew);

        when(taskService.update(any(Task.class))).thenReturn(updatedTaskEntity);
        mockMvc.perform(put("/api/users/1/todos/10/tasks/100")
                        .with(user("admin").roles("ADMIN"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateDto)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Updated Name"))
                .andExpect(jsonPath("$.priority").value("MEDIUM"));
    }

    @Test
    void deleteTask_shouldReturnNoContent() throws Exception {
        when(todoService.readById(10L)).thenReturn(todo);
        mockMvc.perform(delete("/api/users/1/todos/10/tasks/100")
                        .with(user("admin").roles("ADMIN"))
                        .with(csrf()))
                .andExpect(status().isNoContent());

        verify(taskService).delete(100L);
    }

    @Test
    void accessDenied_whenUserRequestsTodoNotOwnedByHim() throws Exception {
        when(todoService.readById(10L)).thenReturn(todo);
        mockMvc.perform(get("/api/users/2/todos/10/tasks")
                        .with(user("admin").roles("ADMIN")))
                .andExpect(status().isForbidden());
    }
}