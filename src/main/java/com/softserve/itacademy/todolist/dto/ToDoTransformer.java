package com.softserve.itacademy.todolist.dto;

import com.softserve.itacademy.todolist.model.ToDo;
import com.softserve.itacademy.todolist.model.User;

import java.time.LocalDateTime;

public class ToDoTransformer {
    public static ToDoDto convertToDto(ToDo todo) {
        return new ToDoDto(
                todo.getId(),
                todo.getTitle(),
                todo.getCreatedAt(),
                todo.getOwner().getId()
        );
    }

    public static ToDo convertToEntity(ToDoDto dto, User owner) {
        ToDo todo = new ToDo();
        todo.setId(dto.getId());
        todo.setTitle(dto.getTitle());
        todo.setCreatedAt(dto.getCreatedAt() != null ? dto.getCreatedAt() : LocalDateTime.now());
        todo.setOwner(owner);
        return todo;
    }
}