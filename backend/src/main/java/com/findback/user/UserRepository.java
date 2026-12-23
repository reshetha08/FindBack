package com.findback.user;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UserRepository extends JpaRepository<User, Long> {

	Optional<User> findByEmailIgnoreCase(String email);

	boolean existsByEmailIgnoreCase(String email);

	boolean existsByRegNoIgnoreCase(String regNo);

	@Query("SELECT u FROM User u LEFT JOIN FETCH u.desk WHERE u.id = :id")
	Optional<User> findByIdWithDesk(@Param("id") Long id);
}
