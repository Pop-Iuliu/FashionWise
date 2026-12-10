package ro.fashionwise.repository;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import ro.fashionwise.model.User;

public interface UserRepository extends JpaRepository<User, Long> {
	Optional<User> findByEmail(String email);
}
