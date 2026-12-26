package com.findback.user;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UserRepository extends JpaRepository<User, Long> {

	Optional<User> findByEmailIgnoreCase(String email);

	Optional<User> findByRegNoIgnoreCase(String regNo);

	boolean existsByEmailIgnoreCase(String email);

	boolean existsByRegNoIgnoreCase(String regNo);

	@Query("SELECT u FROM User u LEFT JOIN FETCH u.desk WHERE u.id = :id")
	Optional<User> findByIdWithDesk(@Param("id") Long id);

	@Query("SELECT u FROM User u LEFT JOIN FETCH u.desk ORDER BY u.id ASC")
	List<User> findAllWithDeskOrderByIdAsc();

	@Query("SELECT u FROM User u LEFT JOIN FETCH u.desk WHERE u.role = :role ORDER BY u.id ASC")
	List<User> findByRoleWithDeskOrderByIdAsc(@Param("role") Role role);
}
