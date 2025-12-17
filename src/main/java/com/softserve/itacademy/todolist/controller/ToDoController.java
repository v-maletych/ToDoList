package com.softserve.itacademy.todolist.controller;

import com.softserve.itacademy.todolist.dto.ToDoDto;
import com.softserve.itacademy.todolist.dto.ToDoTransformer;
import com.softserve.itacademy.todolist.model.ToDo;
import com.softserve.itacademy.todolist.model.User;
import com.softserve.itacademy.todolist.service.ToDoService;
import com.softserve.itacademy.todolist.service.UserService;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import javax.validation.Valid;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/users/{userId}/todos")
public class ToDoController {

    private final ToDoService todoService;
    private final UserService userService;

    public ToDoController(ToDoService todoService, UserService userService) {
        this.todoService = todoService;
        this.userService = userService;
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN') or #userId == authentication.principal.id")
    public List<ToDoDto> getAll(@PathVariable long userId) {
        return todoService.getByUserId(userId).stream()
                .map(ToDoTransformer::convertToDto)
                .collect(Collectors.toList());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN') or #userId == authentication.principal.id")
    public ToDoDto create(@PathVariable long userId, @Valid @RequestBody ToDoDto todoDto) {
        User owner = userService.readById(userId);
        ToDo todo = ToDoTransformer.convertToEntity(todoDto, owner);
        todo.setCreatedAt(LocalDateTime.now());
        return ToDoTransformer.convertToDto(todoService.create(todo));
    }

    @GetMapping("/{todoId}")
    @PreAuthorize("hasRole('ADMIN') or #userId == authentication.principal.id")
    public ToDoDto getById(@PathVariable long userId, @PathVariable long todoId) {
        ToDo todo = checkToDoAccess(userId, todoId);
        return ToDoTransformer.convertToDto(todo);
    }

    @PutMapping("/{todoId}")
    @PreAuthorize("hasRole('ADMIN') or #userId == authentication.principal.id")
    public ToDoDto update(@PathVariable long userId, @PathVariable long todoId, @Valid @RequestBody ToDoDto todoDto) {
        ToDo todo = checkToDoAccess(userId, todoId);
        todo.setTitle(todoDto.getTitle());
        return ToDoTransformer.convertToDto(todoService.update(todo));
    }

    @DeleteMapping("/{todoId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('ADMIN') or #userId == authentication.principal.id")
    public void delete(@PathVariable long userId, @PathVariable long todoId) {
        checkToDoAccess(userId, todoId);
        todoService.delete(todoId);
    }

    private ToDo checkToDoAccess(long userId, long todoId) {
        ToDo todo = todoService.readById(todoId);
        boolean isOwner = todo.getOwner().getId() == userId;
        boolean isCollaborator = todo.getCollaborators().stream()
                .anyMatch(user -> user.getId() == userId);

        if (!isOwner && !isCollaborator) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied to this ToDo");
        }
        return todo;
    }
}