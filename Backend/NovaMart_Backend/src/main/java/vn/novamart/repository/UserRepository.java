package vn.novamart.repository;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.novamart.entity.User;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmail(String email);
    boolean existsByEmail(String email);
    Optional<User> findByIdAndEnabledTrue(long id);
}
