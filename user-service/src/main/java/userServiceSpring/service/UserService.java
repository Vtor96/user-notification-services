package userServiceSpring.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import userServiceSpring.client.NotificationClient;
import userServiceSpring.dto.UserRequestDto;
import userServiceSpring.dto.UserResponseDto;
import userServiceSpring.event.UserEvent;
import userServiceSpring.exception.EmailAlreadyExistsException;
import userServiceSpring.exception.UserNotFoundException;
import userServiceSpring.kafka.NotificationProducer;
import userServiceSpring.model.User;
import userServiceSpring.repository.UserRepository;

import java.util.List;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final NotificationProducer notificationProducer;
    private final NotificationClient notificationClient;

    public UserService(UserRepository userRepository,
                       NotificationProducer notificationProducer,
                       NotificationClient notificationClient) {
        this.userRepository = userRepository;
        this.notificationProducer = notificationProducer;
        this.notificationClient = notificationClient;
    }

    @Transactional
    public UserResponseDto create(UserRequestDto dto) {
        if (userRepository.existsByEmail(dto.email())) {
            throw new EmailAlreadyExistsException(dto.email());
        }
        User user = userRepository.save(new User(dto.name(), dto.email(), dto.age()));
        notificationProducer.send(UserEvent.created(user.getEmail()));
        return UserResponseDto.from(user);
    }

    @Transactional(readOnly = true)
    public UserResponseDto getById(Long id) {
        return userRepository.findById(id)
                .map(UserResponseDto::from)
                .orElseThrow(() -> new UserNotFoundException(id));
    }

    @Transactional(readOnly = true)
    public List<UserResponseDto> getAll() {
        return userRepository.findAllByOrderByIdAsc().stream()
                .map(UserResponseDto::from)
                .toList();
    }

    @Transactional
    public UserResponseDto update(Long id, UserRequestDto dto) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new UserNotFoundException(id));
        if (!dto.email().equals(user.getEmail()) && userRepository.existsByEmail(dto.email())) {
            throw new EmailAlreadyExistsException(dto.email());
        }
        user.setName(dto.name());
        user.setEmail(dto.email());
        user.setAge(dto.age());
        return UserResponseDto.from(userRepository.save(user));
    }

    @Transactional
    public void delete(Long id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new UserNotFoundException(id));
        userRepository.delete(user);
        notificationClient.sendDeletionNotification(user.getEmail());
    }
}
