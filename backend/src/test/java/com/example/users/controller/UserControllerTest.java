package com.example.users.controller;

import com.example.users.dto.UserRequest;
import com.example.users.dto.UserResponse;
import com.example.users.dto.UserUpdateRequest;
import com.example.users.exception.EmailAlreadyExistsException;
import com.example.users.exception.ResourceNotFoundException;
import com.example.users.service.UserService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(UserController.class)
class UserControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private UserService userService;

    private final Instant now = Instant.parse("2026-01-01T10:00:00Z");

    private UserResponse sampleResponse() {
        return new UserResponse(1L, "Ana Pérez", "ana@example.com", now, now);
    }

    @Test
    void create_shouldReturn201WithLocationAndBody() throws Exception {
        when(userService.create(any(UserRequest.class))).thenReturn(sampleResponse());

        mockMvc.perform(post("/api/v1/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new UserRequest("Ana Pérez", "ana@example.com", "secret123"))))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", containsString("/api/v1/users/1")))
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value("Ana Pérez"))
                .andExpect(jsonPath("$.email").value("ana@example.com"))
                .andExpect(jsonPath("$.password").doesNotExist())
                .andExpect(jsonPath("$.passwordHash").doesNotExist());
    }

    @Test
    void create_shouldReturn400WhenBodyIsInvalid() throws Exception {
        mockMvc.perform(post("/api/v1/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new UserRequest("", "no-es-un-email", "123"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Error de validación"))
                .andExpect(jsonPath("$.errors.name").exists())
                .andExpect(jsonPath("$.errors.email").exists())
                .andExpect(jsonPath("$.errors.password").exists());
    }

    @Test
    void create_shouldReturn409WhenEmailAlreadyExists() throws Exception {
        when(userService.create(any(UserRequest.class)))
                .thenThrow(new EmailAlreadyExistsException("ana@example.com"));

        mockMvc.perform(post("/api/v1/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new UserRequest("Ana", "ana@example.com", "secret123"))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.title").value("Email duplicado"));
    }

    @Test
    void create_shouldReturn400WhenJsonIsMalformed() throws Exception {
        mockMvc.perform(post("/api/v1/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{ \"name\": "))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Petición inválida"));
    }

    @Test
    void findAll_shouldReturnListOfUsers() throws Exception {
        when(userService.findAll()).thenReturn(List.of(sampleResponse()));

        mockMvc.perform(get("/api/v1/users"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].email").value("ana@example.com"));
    }

    @Test
    void findById_shouldReturnUser() throws Exception {
        when(userService.findById(1L)).thenReturn(sampleResponse());

        mockMvc.perform(get("/api/v1/users/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Ana Pérez"));
    }

    @Test
    void findById_shouldReturn404WhenMissing() throws Exception {
        when(userService.findById(99L)).thenThrow(new ResourceNotFoundException("No existe un usuario con id 99"));

        mockMvc.perform(get("/api/v1/users/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Recurso no encontrado"))
                .andExpect(jsonPath("$.detail").value("No existe un usuario con id 99"));
    }

    @Test
    void update_shouldReturnUpdatedUser() throws Exception {
        UserResponse updated = new UserResponse(1L, "Ana Nueva", "ana.nueva@example.com", now, now);
        when(userService.update(eq(1L), any(UserUpdateRequest.class))).thenReturn(updated);

        mockMvc.perform(put("/api/v1/users/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new UserUpdateRequest("Ana Nueva", "ana.nueva@example.com", null))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Ana Nueva"))
                .andExpect(jsonPath("$.email").value("ana.nueva@example.com"));
    }

    @Test
    void update_shouldReturn400WhenPasswordTooShort() throws Exception {
        mockMvc.perform(put("/api/v1/users/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new UserUpdateRequest("Ana", "ana@example.com", "123"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.password").exists());
    }

    @Test
    void delete_shouldReturn204() throws Exception {
        doNothing().when(userService).delete(1L);

        mockMvc.perform(delete("/api/v1/users/1"))
                .andExpect(status().isNoContent());
    }

    @Test
    void delete_shouldReturn404WhenMissing() throws Exception {
        doThrow(new ResourceNotFoundException("No existe un usuario con id 99")).when(userService).delete(99L);

        mockMvc.perform(delete("/api/v1/users/99"))
                .andExpect(status().isNotFound());
    }
}
