package com.findback.item;

import jakarta.persistence.LockModeType;
import java.time.Instant;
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

	@Query("""
			SELECT i.id FROM Item i
			WHERE i.status = com.findback.item.ItemStatus.PENDING_DROP
			  AND i.createdAt < :cutoff
			ORDER BY i.id ASC
			""")
	List<Long> findPendingDropIdsCreatedBefore(@Param("cutoff") Instant cutoff);

	@Query("""
			SELECT i.id FROM Item i
			WHERE i.status = com.findback.item.ItemStatus.OPEN
			  AND i.receivedAt IS NOT NULL
			  AND i.receivedAt < :cutoff
			  AND NOT EXISTS (
			      SELECT 1 FROM Claim c
			      WHERE c.item.id = i.id
			        AND c.status = com.findback.claim.ClaimStatus.PENDING
			  )
			ORDER BY i.id ASC
			""")
	List<Long> findOpenIdsForExpiry(@Param("cutoff") Instant cutoff);

	@Query("""
			SELECT i.id FROM Item i
			WHERE i.status IN (
			          com.findback.item.ItemStatus.RETURNED,
			          com.findback.item.ItemStatus.CANCELLED,
			          com.findback.item.ItemStatus.EXPIRED
			      )
			  AND i.closedAt IS NOT NULL
			  AND i.closedAt < :cutoff
			  AND (
			      i.privateDescription IS NOT NULL
			      OR i.privatePhotoUrl IS NOT NULL
			      OR i.idCardRegNo IS NOT NULL
			      OR EXISTS (SELECT 1 FROM ItemAnswer ia WHERE ia.item.id = i.id)
			      OR EXISTS (SELECT 1 FROM ClaimAnswer ca WHERE ca.claim.item.id = i.id)
			  )
			ORDER BY i.id ASC
			""")
	List<Long> findClosedIdsWithPrivateData(@Param("cutoff") Instant cutoff);
}
