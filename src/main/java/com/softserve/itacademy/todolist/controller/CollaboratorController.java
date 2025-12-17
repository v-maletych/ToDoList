package com.softserve.itacademy.todolist.controller;

import com.softserve.itacademy.todolist.dto.UserResponse;
import com.softserve.itacademy.todolist.model.ToDo;
import com.softserve.itacademy.todolist.model.User;
import com.softserve.itacademy.todolist.service.ToDoService;
import com.softserve.itacademy.todolist.service.UserService;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/users/{userId}/todos/{todoId}/collaborators")
public class CollaboratorController {

    private final ToDoService todoService;
    private final UserService userService;

    public CollaboratorController(ToDoService todoService, UserService userService) {
        this.todoService = todoService;
        this.userService = userService;
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN') or #userId == authentication.principal.id")
    public List<UserResponse> getCollaborators(@PathVariable long userId, @PathVariable long todoId) {
        ToDo todo = checkToDoOwner(userId, todoId);
        return todo.getCollaborators().stream()
                .map(UserResponse::new)
                .collect(Collectors.toList());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.OK)
    @PreAuthorize("hasRole('ADMIN') or #userId == authentication.principal.id")
    public List<UserResponse> addCollaborator(@PathVariable long userId,
                                              @PathVariable long todoId,
                                              @RequestParam("collaborator_id") long collaboratorId) {
        ToDo todo = checkToDoOwner(userId, todoId);
        User newCollaborator = userService.readById(collaboratorId);

        // Перевірка: не можна додати себе або того, хто вже є
        if (todo.getOwner().getId() == collaboratorId || todo.getCollaborators().contains(newCollaborator)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "User is already a collaborator or owner");
        }

        todo.getCollaborators().add(newCollaborator);
        todoService.update(todo);

        return todo.getCollaborators().stream()
                .map(UserResponse::new)
                .collect(Collectors.toList());
    }

    @DeleteMapping("/{collaboratorId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('ADMIN') or #userId == authentication.principal.id")
    public void removeCollaborator(@PathVariable long userId,
                                   @PathVariable long todoId,
                                   @PathVariable long collaboratorId) {
        ToDo todo = checkToDoOwner(userId, todoId);
        User collaboratorToRemove = userService.readById(collaboratorId);

        if (!todo.getCollaborators().contains(collaboratorToRemove)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Collaborator not found in this ToDo");
        }

        todo.getCollaborators().remove(collaboratorToRemove);
        todoService.update(todo);
    }

    private ToDo checkToDoOwner(long userId, long todoId) {
        ToDo todo = todoService.readById(todoId);
        if (todo.getOwner().getId() != userId) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only owner can manage collaborators");
        }
        return todo;
    }
}