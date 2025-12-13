package com.softserve.itacademy.todolist;

import com.softserve.itacademy.todolist.controller.UserController;
import com.softserve.itacademy.todolist.dto.UserRequest;
import com.softserve.itacademy.todolist.model.Role;
import com.softserve.itacademy.todolist.model.User;
import com.softserve.itacademy.todolist.repository.RoleRepository;
import com.softserve.itacademy.todolist.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;


@WebMvcTest(UserController.class)
public class UserControllerTest {

    private User user;

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private UserService userService;

    @MockBean
    private RoleRepository roleRepository;

    @MockBean
    private PasswordEncoder passwordEncoder;

    @BeforeEach
    void setUp() {
        Role userRole = new Role();
        userRole.setId(1L);
        userRole.setName("USER");

        user = new User();
        user.setId(1L);
        user.setFirstName("John");
        user.setLastName("Doe");
        user.setEmail("john@example.com");
        user.setPassword("password");
        user.setRole(userRole);
    }

    @Test
    void getAllUsers_shouldReturnList() throws Exception {
        when(userService.getAll()).thenReturn(List.of(user));

        mockMvc.perform(get("/api/users")
                        .with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(user.getId()))
                .andExpect(jsonPath("$[0].first_name").value(user.getFirstName()))  // <-- змінено тут
                .andExpect(jsonPath("$[0].last_name").value(user.getLastName()))
                .andExpect(jsonPath("$[0].email").value(user.getEmail()))
                .andExpect(jsonPath("$[0].role").value(user.getRole().getName()));
    }



    @Test
    void getUserById_shouldReturnUser() throws Exception {
        when(userService.readById(1L)).thenReturn(user);

        mockMvc.perform(get("/api/users/1")
                        .with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(user.getId()))
                .andExpect(jsonPath("$.first_name").value(user.getFirstName()))  // <-- ось тут зміна
                .andExpect(jsonPath("$.last_name").value(user.getLastName()))
                .andExpect(jsonPath("$.email").value(user.getEmail()))
                .andExpect(jsonPath("$.role").value(user.getRole().getName()));
    }



    @Test
    void createUser_shouldReturnCreatedUser() throws Exception {
        Role userRole = new Role();
        userRole.setId(1L);
        userRole.setName("USER");

        UserRequest userRequest = new UserRequest(
                "Jane",
                "Smith",
                "jane@example.com",
                "secret1",
                "USER"
        );

        User createdUser = new User();
        createdUser.setId(2L);
        createdUser.setFirstName("Jane");
        createdUser.setLastName("Smith");
        createdUser.setEmail("jane@example.com");
        createdUser.setPassword("encodedPassword");
        createdUser.setRole(userRole);

        when(roleRepository.findByName("USER")).thenReturn(Optional.of(userRole));
        when(passwordEncoder.encode("secret1")).thenReturn("encodedPassword");
        when(userService.create(any(User.class))).thenReturn(createdUser);

        String json = """
        {
            "firstName": "Jane",
            "lastName": "Smith",
            "email": "jane@example.com",
            "password": "secret1",
            "role": "USER"
        }
        """;

        mockMvc.perform(post("/api/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json)
                        .with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(2))
                .andExpect(jsonPath("$.first_name").value("Jane"))  // <--- тут snake_case
                .andExpect(jsonPath("$.last_name").value("Smith"))  // <--- тут snake_case
                .andExpect(jsonPath("$.email").value("jane@example.com"))
                .andExpect(jsonPath("$.role").value("USER"));
    }



    @Test
    void getAllUsers_withoutAuth_shouldReturn401() throws Exception {
        mockMvc.perform(get("/api/users"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void createUser_asUser_shouldReturn403() throws Exception {
        String json = """
                {
                    "firstName": "Jane",
                    "lastName": "Smith",
                    "email": "jane@example.com",
                    "password": "secret1",
                    "role": "USER"
                }
                """;

        mockMvc.perform(post("/api/users")
                        .with(user("user").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isForbidden());
    }

    @Test
    void createUser_withInvalidRole_shouldReturn400() throws Exception {
        when(roleRepository.findByName("INVALID")).thenReturn(Optional.empty());

        String json = """
                {
                    "firstName": "Jane",
                    "lastName": "Smith",
                    "email": "jane@example.com",
                    "password": "secret1",
                    "role": "INVALID"
                }
                """;

        mockMvc.perform(post("/api/users")
                        .with(user("admin").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isBadRequest());
    }

    @Test
    void createUser_withoutRole_shouldUseUserRole() throws Exception {
        Role userRole = new Role();
        userRole.setId(1L);
        userRole.setName("USER");

        when(roleRepository.findByName("USER")).thenReturn(Optional.of(userRole));
        when(userService.create(any(User.class))).thenReturn(user);

        String json = """
                {
                    "firstName": "John",
                    "lastName": "Doe",
                    "email": "john@example.com",
                    "password": "secret1"
                }
                """;

        mockMvc.perform(post("/api/users")
                        .with(user("admin").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("USER"));
    }

    @Test
    void deleteUser_asAdmin_shouldReturnNoContent() throws Exception {
        mockMvc.perform(delete("/api/users/1")
                        .with(user("admin").roles("ADMIN")))
                .andExpect(status().isNoContent());
    }

    @Test
    void deleteUser_withoutAuth_shouldReturnUnauthorized() throws Exception {
        mockMvc.perform(delete("/api/users/1"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void deleteUser_asUser_shouldReturnForbidden() throws Exception {
        mockMvc.perform(delete("/api/users/1")
                        .with(user("user").roles("USER")))
                .andExpect(status().isForbidden());
    }

//    @Test
//    void deleteUser_notFound_shouldReturnNotFound() throws Exception {
//        doThrow(new NoSuchElementException("User not found")).when(userService).delete(999L);
//
//        mockMvc.perform(delete("/api/users/999")
//                        .with(user("admin").roles("ADMIN")))
//                .andExpect(status().isNotFound());
//    }

}
