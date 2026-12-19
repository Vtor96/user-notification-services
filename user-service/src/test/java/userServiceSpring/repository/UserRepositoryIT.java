package userServiceSpring.repository;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.dao.DataIntegrityViolationException;

import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.containers.PostgreSQLContainer;

import userServiceSpring.model.User;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Testcontainers
class UserRepositoryIT {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired
    private UserRepository userRepository;

    private User user(String name, String email) {
        return new User(name, email, 25);
    }

    @Test
    @DisplayName("save: пользователь сохраняется с id и created_at из БД")
    void save_persistsUser() {
        User saved = userRepository.saveAndFlush(user("Анна Петрова", "anna@mail.ru"));

        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getCreatedAt()).isNotNull();

        User reloaded = userRepository.findById(saved.getId()).orElseThrow();
        assertThat(reloaded.getEmail()).isEqualTo("anna@mail.ru");
    }

    @Test
    @DisplayName("save: дубликат email — DataIntegrityViolationException")
    void save_duplicateEmail_throws() {
        userRepository.saveAndFlush(user("Анна Петрова", "anna@mail.ru"));

        assertThatThrownBy(() -> userRepository.saveAndFlush(user("Другая Анна", "anna@mail.ru")))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    @DisplayName("existsByEmail: true для существующего, false для отсутствующего")
    void existsByEmail_reflectsState() {
        userRepository.saveAndFlush(user("Анна Петрова", "anna@mail.ru"));

        assertThat(userRepository.existsByEmail("anna@mail.ru")).isTrue();
        assertThat(userRepository.existsByEmail("no@mail.ru")).isFalse();
    }

    @Test
    @DisplayName("findAllByOrderByIdAsc: сортировка по возрастанию id")
    void findAll_returnsSortedById() {
        User first = userRepository.saveAndFlush(user("Первый", "first@mail.ru"));
        User second = userRepository.saveAndFlush(user("Второй", "second@mail.ru"));

        List<User> all = userRepository.findAllByOrderByIdAsc();

        assertThat(all).extracting(User::getId)
                .containsExactly(first.getId(), second.getId());
    }

    @Test
    @DisplayName("deleteById: пользователь удаляется")
    void deleteById_removesUser() {
        User saved = userRepository.saveAndFlush(user("Анна Петрова", "anna@mail.ru"));

        userRepository.deleteById(saved.getId());
        userRepository.flush();

        assertThat(userRepository.findById(saved.getId())).isEmpty();
    }
}
