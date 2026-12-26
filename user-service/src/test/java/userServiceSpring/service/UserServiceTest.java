package userServiceSpring.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import userServiceSpring.client.NotificationClient;
import userServiceSpring.kafka.NotificationProducer;
import userServiceSpring.dto.UserRequestDto;
import userServiceSpring.dto.UserResponseDto;
import userServiceSpring.exception.EmailAlreadyExistsException;
import userServiceSpring.exception.UserNotFoundException;
import userServiceSpring.model.User;
import userServiceSpring.repository.UserRepository;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private NotificationProducer notificationProducer;

    @Mock
    private NotificationClient notificationClient;

    @InjectMocks
    private UserService userService;

    private User user;

    @BeforeEach
    void setUp() {
        user = new User("Иван Иванов", "ivan@mail.ru", 30);
        user.setId(1L);
    }

    private UserRequestDto dto() {
        return new UserRequestDto("Иван Иванов", "ivan@mail.ru", 30);
    }

    @Test
    @DisplayName("create: валидный запрос сохраняется и маппится в DTO")
    void create_validDto_savesAndMaps() {
        when(userRepository.existsByEmail("ivan@mail.ru")).thenReturn(false);
        when(userRepository.save(any(User.class))).thenReturn(user);

        UserResponseDto result = userService.create(dto());

        assertThat(result.id()).isEqualTo(1L);
        assertThat(result.email()).isEqualTo("ivan@mail.ru");
        verify(userRepository).save(any(User.class));
    }

    @Test
    @DisplayName("create: занятый email — EmailAlreadyExistsException, save не вызывается")
    void create_duplicateEmail_throwsWithoutSave() {
        when(userRepository.existsByEmail("ivan@mail.ru")).thenReturn(true);

        assertThatThrownBy(() -> userService.create(dto()))
                .isInstanceOf(EmailAlreadyExistsException.class);
        verify(userRepository, never()).save(any());
    }

    @Test
    @DisplayName("getById: существующий пользователь возвращается как DTO")
    void getById_existingUser_returnsDto() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));

        assertThat(userService.getById(1L).name()).isEqualTo("Иван Иванов");
    }

    @Test
    @DisplayName("getById: несуществующий id — UserNotFoundException")
    void getById_missingUser_throws() {
        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.getById(99L))
                .isInstanceOf(UserNotFoundException.class);
    }

    @Test
    @DisplayName("getAll: возвращает список DTO из репозитория")
    void getAll_mapsAllUsers() {
        when(userRepository.findAllByOrderByIdAsc()).thenReturn(List.of(user));

        List<UserResponseDto> result = userService.getAll();

        assertThat(result).hasSize(1);
        assertThat(result.get(0).id()).isEqualTo(1L);
    }

    @Test
    @DisplayName("update: существующий пользователь обновляется")
    void update_existingUser_updatesFields() {
        UserRequestDto request = new UserRequestDto("Пётр Петров", "petr@mail.ru", 40);
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(userRepository.existsByEmail("petr@mail.ru")).thenReturn(false);
        when(userRepository.save(any(User.class))).thenReturn(user);

        UserResponseDto result = userService.update(1L, request);

        assertThat(result.name()).isEqualTo("Пётр Петров");
        assertThat(result.email()).isEqualTo("petr@mail.ru");
        assertThat(result.age()).isEqualTo(40);
        verify(userRepository).save(user);
    }

    @Test
    @DisplayName("update: несуществующий id — UserNotFoundException, save не вызывается")
    void update_missingUser_throws() {
        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.update(99L, dto()))
                .isInstanceOf(UserNotFoundException.class);
        verify(userRepository, never()).save(any());
    }

    @Test
    @DisplayName("update: чужой занятый email — EmailAlreadyExistsException")
    void update_foreignEmail_throws() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(userRepository.existsByEmail("petr@mail.ru")).thenReturn(true);

        assertThatThrownBy(() -> userService.update(1L,
                new UserRequestDto("Пётр Петров", "petr@mail.ru", 40)))
                .isInstanceOf(EmailAlreadyExistsException.class);
        verify(userRepository, never()).save(any());
    }

    @Test
    @DisplayName("delete: существующий пользователь удаляется")
    void delete_existingUser_deletes() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));

        userService.delete(1L);

        verify(userRepository).delete(user);
        verify(notificationClient).sendDeletionNotification("ivan@mail.ru");
    }

    @Test
    @DisplayName("delete: несуществующий id — UserNotFoundException, ничего не удаляется")
    void delete_missingUser_throws() {
        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.delete(99L))
                .isInstanceOf(UserNotFoundException.class);
        verify(userRepository, never()).delete(any());
        verifyNoInteractions(notificationClient);
    }
}
