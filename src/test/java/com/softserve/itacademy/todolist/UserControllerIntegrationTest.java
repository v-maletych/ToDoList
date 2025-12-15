package com.softserve.itacademy.todolist;

import com.softserve.itacademy.todolist.model.Role;
import com.softserve.itacademy.todolist.model.User;
import com.softserve.itacademy.todolist.repository.RoleRepository;
import com.softserve.itacademy.todolist.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.test.context.support.TestExecutionEvent;
import org.springframework.security.test.context.support.WithUserDetails;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import javax.transaction.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;


@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class UserControllerIntegrationTest {

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RoleRepository roleRepository;

    private Long userId;
    private Long adminId;

    @BeforeEach
    void setUp() {
        Role userRole = new Role();
        userRole.setName("USER");
        userRole = roleRepository.save(userRole);

        Role adminRole = new Role();
        adminRole.setName("ADMIN");
        adminRole = roleRepository.save(adminRole);

        User user = new User();
        user.setFirstName("John");
        user.setLastName("Doe");
        user.setEmail("user@mail.com");             // Відповідає @WithUserDetails value
        user.setPassword(passwordEncoder.encode("Abc123"));
        user.setRole(userRole);
        user = userRepository.save(user);
        userId = user.getId();

        User admin = new User();
        admin.setFirstName("Admin");
        admin.setLastName("Adminovich");
        admin.setEmail("admin@mail.com");           // Відповідає @WithUserDetails value
        admin.setPassword(passwordEncoder.encode("Admin123"));
        admin.setRole(adminRole);
        admin = userRepository.save(admin);
        adminId = admin.getId();
    }

    @Test
    @WithUserDetails(value = "user@mail.com", userDetailsServiceBeanName = "userServiceImpl", setupBefore = TestExecutionEvent.TEST_EXECUTION)
    void updateUser_asOwner_shouldBeAllowed() throws Exception {
        String json = """
        {
          "firstName": "JohnUpdated",
          "lastName": "User",
          "email": "user@mail.com",
          "password": "Abc123",
          "role": "USER"
        }
        """;

        mockMvc.perform(put("/api/users/" + userId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isOk());
    }

    @Test
    @WithUserDetails(value = "user@mail.com", userDetailsServiceBeanName = "userServiceImpl", setupBefore = TestExecutionEvent.TEST_EXECUTION)
    void updateUser_asUserOtherId_shouldBeForbidden() throws Exception {
        String json = """
        {
          "firstName": "Admin",
          "lastName": "Admin",
          "email": "admin@mail.com",
          "password": "Admin123",
          "role": "ADMIN"
        }
        """;

        mockMvc.perform(put("/api/users/" + adminId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithUserDetails(value = "admin@mail.com", userDetailsServiceBeanName = "userServiceImpl", setupBefore = TestExecutionEvent.TEST_EXECUTION)
    void updateUser_asAdmin_shouldBeAllowed() throws Exception {
        String json = """
        {
          "firstName": "AdminUpdated",
          "lastName": "Admin",
          "email": "admin@mail.com",
          "password": "Admin123",
          "role": "ADMIN"
        }
        """;

        mockMvc.perform(put("/api/users/" + userId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isOk());
    }

    @Test
    @WithUserDetails(
            value = "user@mail.com",
            userDetailsServiceBeanName = "userServiceImpl",
            setupBefore = TestExecutionEvent.TEST_EXECUTION
    )
    void patchUser_asOwner_shouldUpdateFirstName() throws Exception {

        String json = """
        {
          "firstName": "JohnPatched"
        }
        """;

        mockMvc.perform(patch("/api/users/" + userId)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isOk());
    }

    @Test
    @WithUserDetails(
            value = "user@mail.com",
            userDetailsServiceBeanName = "userServiceImpl",
            setupBefore = TestExecutionEvent.TEST_EXECUTION
    )
    void patchUser_asUserOtherId_shouldBeForbidden() throws Exception {

        String json = """
        {
          "firstName": "Hacker"
        }
        """;

        mockMvc.perform(patch("/api/users/" + adminId)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isForbidden());
    }


}
