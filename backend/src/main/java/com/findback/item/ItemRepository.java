package com.findback.item;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ItemRepository extends JpaRepository<Item, Long> {

	@Query(value = "SELECT nextval('item_reference_seq')", nativeQuery = true)
	Long nextReferenceNumber();

	@Query("""
			SELECT i FROM Item i
			JOIN FETCH i.category
			JOIN FETCH i.place
			JOIN FETCH i.desk
			JOIN FETCH i.finder
			LEFT JOIN FETCH i.receivedBy
			LEFT JOIN FETCH i.returnedBy
			WHERE i.id = :id
			""")
	Optional<Item> findByIdWithDetails(@Param("id") Long id);

	@Query("""
			SELECT i FROM Item i
			JOIN FETCH i.category
			JOIN FETCH i.place
			JOIN FETCH i.desk
			JOIN FETCH i.finder
			LEFT JOIN FETCH i.receivedBy
			LEFT JOIN FETCH i.returnedBy
			WHERE i.finder.id = :finderId
			ORDER BY i.createdAt DESC, i.id DESC
			""")
	List<Item> findByFinderIdWithDetails(@Param("finderId") Long finderId);

	@Query("""
			SELECT i FROM Item i
			JOIN FETCH i.category
			JOIN FETCH i.place
			JOIN FETCH i.desk
			JOIN FETCH i.finder
			LEFT JOIN FETCH i.receivedBy
			LEFT JOIN FETCH i.returnedBy
			WHERE i.desk.id = :deskId
			ORDER BY i.createdAt DESC, i.id DESC
			""")
	List<Item> findByDeskIdWithDetails(@Param("deskId") Long deskId);

	@Query("""
			SELECT i FROM Item i
			JOIN FETCH i.category
			JOIN FETCH i.place
			JOIN FETCH i.desk
			JOIN FETCH i.finder
			LEFT JOIN FETCH i.receivedBy
			LEFT JOIN FETCH i.returnedBy
			WHERE i.desk.id = :deskId AND i.status = :status
			ORDER BY i.createdAt DESC, i.id DESC
			""")
	List<Item> findByDeskIdAndStatusWithDetails(@Param("deskId") Long deskId, @Param("status") ItemStatus status);
}
