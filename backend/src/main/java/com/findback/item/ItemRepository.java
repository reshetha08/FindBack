package com.findback.item;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ItemRepository extends JpaRepository<Item, Long>, JpaSpecificationExecutor<Item> {

	@Override
	@EntityGraph(attributePaths = {"category", "place", "desk"})
	Page<Item> findAll(Specification<Item> spec, Pageable pageable);

	@Query(value = "SELECT nextval('item_reference_seq')", nativeQuery = true)
	Long nextReferenceNumber();

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("SELECT i FROM Item i WHERE i.id = :id")
	Optional<Item> findByIdForUpdate(@Param("id") Long id);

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

	@Query("""
			SELECT i FROM Item i
			JOIN FETCH i.desk
			JOIN FETCH i.category
			WHERE i.status = com.findback.item.ItemStatus.OPEN
			  AND i.category.idCard = true
			  AND UPPER(i.idCardRegNo) = UPPER(:regNo)
			ORDER BY i.foundDate DESC, i.id DESC
			""")
	List<Item> findOpenIdCardNoticesByRegNo(@Param("regNo") String regNo);
}
