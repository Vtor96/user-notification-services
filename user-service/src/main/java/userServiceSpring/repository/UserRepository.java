package userServiceSpring.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import userServiceSpring.model.User;

import java.util.List;

public interface UserRepository extends JpaRepository<User, Long> {

    boolean existsByEmail(String email);

    List<User> findAllByOrderByIdAsc();
}
