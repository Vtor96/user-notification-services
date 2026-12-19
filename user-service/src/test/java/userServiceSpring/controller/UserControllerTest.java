package userServiceSpring.controller;

import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import userServiceSpring.dto.UserRequestDto;
import userServiceSpring.dto.UserResponseDto;
import userServiceSpring.exception.EmailAlreadyExistsException;
import userServiceSpring.exception.UserNotFoundException;
import userServiceSpring.service.UserService;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(UserController.class)
class UserControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private UserService userService;

    private UserRequestDto request() {
        return new UserRequestDto("Иван Иванов", "ivan@mail.ru", 30);
    }

    private UserResponseDto response() {
        return new UserResponseDto(1L, "Иван Иванов", "ivan@mail.ru",
                30, LocalDateTime.of(2026, 12, 15, 12, 0));
    }

    @Test
    @DisplayName("POST /api/users: 201 и созданный пользователь в теле")
    void create_returns201AndBody() throws Exception {
        when(userService.create(any(UserRequestDto.class))).thenReturn(response());

        mockMvc.perform(post("/api/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request())))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/users/1"))
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.email").value("ivan@mail.ru"))
                .andExpect(jsonPath("$.createdAt").isNotEmpty());
    }

    @Test
    @DisplayName("POST /api/users: некорректный email — 400")
    void create_invalidEmail_returns400() throws Exception {
        UserRequestDto bad = new UserRequestDto("Иван", "сломанный-емейл", 30);

        mockMvc.perform(post("/api/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(bad)))
                .andExpect(status().isBadRequest());

        verify(userService, never()).create(any());
    }

    @Test
    @DisplayName("POST /api/users: пустое имя — 400 с описанием ошибки поля")
    void create_blankName_returns400WithFieldError() throws Exception {
        UserRequestDto bad = new UserRequestDto("  ", "ivan@mail.ru", 30);

        mockMvc.perform(post("/api/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(bad)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.name").isNotEmpty());
    }

    @Test
    @DisplayName("POST /api/users: занятый email — 409")
    void create_duplicateEmail_returns409() throws Exception {
        when(userService.create(any(UserRequestDto.class)))
                .thenThrow(new EmailAlreadyExistsException("ivan@mail.ru"));

        mockMvc.perform(post("/api/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request())))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").isNotEmpty());
    }

    @Test
    @DisplayName("POST /api/users: возраст меньше 14 — 400")
    void create_ageTooLow_returns400() throws Exception {
        UserRequestDto bad = new UserRequestDto("Иван", "ivan@mail.ru", 13);

        mockMvc.perform(post("/api/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(bad)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.age").isNotEmpty());

        verify(userService, never()).create(any());
    }

    @Test
    @DisplayName("POST /api/users: возраст больше 100 — 400")
    void create_ageTooHigh_returns400() throws Exception {
        UserRequestDto bad = new UserRequestDto("Иван", "ivan@mail.ru", 101);

        mockMvc.perform(post("/api/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(bad)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.age").isNotEmpty());

        verify(userService, never()).create(any());
    }

    @Test
    @DisplayName("POST /api/users: имя с недопустимыми символами — 400")
    void create_invalidNameCharacters_returns400() throws Exception {
        UserRequestDto bad = new UserRequestDto("Иван007", "ivan@mail.ru", 30);

        mockMvc.perform(post("/api/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(bad)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.name").isNotEmpty());

        verify(userService, never()).create(any());
    }

    @Test
    @DisplayName("GET /api/users/{id}: 200 и поля пользователя")
    void getById_returns200() throws Exception {
        when(userService.getById(1L)).thenReturn(response());

        mockMvc.perform(get("/api/users/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Иван Иванов"))
                .andExpect(jsonPath("$.age").value(30));
    }

    @Test
    @DisplayName("GET /api/users/{id}: несуществующий id — 404")
    void getById_missing_returns404() throws Exception {
        when(userService.getById(99L)).thenThrow(new UserNotFoundException(99L));

        mockMvc.perform(get("/api/users/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").isNotEmpty());
    }

    @Test
    @DisplayName("GET /api/users: 200 и список")
    void getAll_returns200WithList() throws Exception {
        when(userService.getAll()).thenReturn(List.of(response()));

        mockMvc.perform(get("/api/users"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(1));
    }

    @Test
    @DisplayName("PUT /api/users/{id}: 200 и обновлённые данные")
    void update_returns200() throws Exception {
        when(userService.update(eq(1L), any(UserRequestDto.class)))
                .thenReturn(new UserResponseDto(1L, "Пётр Петров", "petr@mail.ru",
                        40, LocalDateTime.of(2026, 12, 15, 12, 0)));

        mockMvc.perform(put("/api/users/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new UserRequestDto("Пётр Петров", "petr@mail.ru", 40))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Пётр Петров"));
    }

    @Test
    @DisplayName("DELETE /api/users/{id}: 204")
    void delete_returns204() throws Exception {
        doNothing().when(userService).delete(1L);

        mockMvc.perform(delete("/api/users/1"))
                .andExpect(status().isNoContent());

        verify(userService).delete(1L);
    }

    @Test
    @DisplayName("DELETE /api/users/{id}: несуществующий id — 404")
    void delete_missing_returns404() throws Exception {
        doThrow(new UserNotFoundException(99L)).when(userService).delete(99L);

        mockMvc.perform(delete("/api/users/99"))
                .andExpect(status().isNotFound());
    }
}
