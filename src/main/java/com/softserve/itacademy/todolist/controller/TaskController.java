package com.softserve.itacademy.todolist.controller;

import com.softserve.itacademy.todolist.dto.TaskDto;
import com.softserve.itacademy.todolist.dto.TaskTransformer;
import com.softserve.itacademy.todolist.model.State;
import com.softserve.itacademy.todolist.model.Task;
import com.softserve.itacademy.todolist.model.ToDo;
import com.softserve.itacademy.todolist.service.StateService;
import com.softserve.itacademy.todolist.service.TaskService;
import com.softserve.itacademy.todolist.service.ToDoService;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import javax.validation.Valid;
import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/users/{userId}/todos/{todoId}/tasks")
public class TaskController {

    private final TaskService taskService;
    private final ToDoService todoService;
    private final StateService stateService;

    public TaskController(TaskService taskService, ToDoService todoService, StateService stateService) {
        this.taskService = taskService;
        this.todoService = todoService;
        this.stateService = stateService;
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN') or #userId == authentication.principal.id")
    public List<TaskDto> getAll(@PathVariable long userId, @PathVariable long todoId) {
        checkToDoAccess(userId, todoId);
        return taskService.getByTodoId(todoId).stream()
                .map(TaskTransformer::convertToDto)
                .collect(Collectors.toList());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN') or #userId == authentication.principal.id")
    public TaskDto create(@PathVariable long userId, @PathVariable long todoId, @Valid @RequestBody TaskDto taskDto) {
        ToDo todo = checkToDoAccess(userId, todoId);
        State state;
        if (taskDto.getStateId() == 0) {
            state = stateService.getByName("NEW");
        } else {
            state = stateService.readById(taskDto.getStateId());
        }

        taskDto.setId(0);
        Task task = TaskTransformer.convertToEntity(taskDto, todo, state);
        return TaskTransformer.convertToDto(taskService.create(task));
    }

    @GetMapping("/{taskId}")
    @PreAuthorize("hasRole('ADMIN') or #userId == authentication.principal.id")
    public TaskDto getById(@PathVariable long userId, @PathVariable long todoId, @PathVariable long taskId) {
        checkToDoAccess(userId, todoId);
        Task task = taskService.readById(taskId);
        if (task.getTodo().getId() != todoId) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Task does not belong to specified ToDo");
        }
        return TaskTransformer.convertToDto(task);
    }

    @PutMapping("/{taskId}")
    @PreAuthorize("hasRole('ADMIN') or #userId == authentication.principal.id")
    public TaskDto update(@PathVariable long userId, @PathVariable long todoId, @PathVariable long taskId, @Valid @RequestBody TaskDto taskDto) {
        checkToDoAccess(userId, todoId);

        Task task = taskService.readById(taskId);
        task.setName(taskDto.getName());
        task.setPriority(com.softserve.itacademy.todolist.model.Priority.valueOf(taskDto.getPriority()));

        if (taskDto.getStateId() != 0) {
            task.setState(stateService.readById(taskDto.getStateId()));
        }

        return TaskTransformer.convertToDto(taskService.update(task));
    }

    @DeleteMapping("/{taskId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('ADMIN') or #userId == authentication.principal.id")
    public void delete(@PathVariable long userId, @PathVariable long todoId, @PathVariable long taskId) {
        checkToDoAccess(userId, todoId);
        taskService.delete(taskId);
    }

    private ToDo checkToDoAccess(long userId, long todoId) {
        ToDo todo = todoService.readById(todoId);
        if (todo.getOwner().getId() != userId) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied to this ToDo");
        }
        return todo;
    }
}