package com.findback.claim;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ClaimRepository extends JpaRepository<Claim, Long> {

	boolean existsByItemIdAndClaimantId(Long itemId, Long claimantId);

	long countByClaimantIdAndCreatedAtAfter(Long claimantId, Instant since);

	@Query("""
			SELECT c FROM Claim c
			JOIN FETCH c.item i
			JOIN FETCH i.category
			JOIN FETCH i.place
			JOIN FETCH i.desk
			WHERE c.claimant.id = :claimantId
			ORDER BY c.createdAt DESC, c.id DESC
			""")
	List<Claim> findByClaimantIdWithItemDetails(@Param("claimantId") Long claimantId);

	@Query("""
			SELECT c FROM Claim c
			JOIN FETCH c.claimant
			JOIN FETCH c.item i
			JOIN FETCH i.category
			JOIN FETCH i.place
			JOIN FETCH i.desk
			WHERE c.id = :id
			""")
	Optional<Claim> findByIdWithDetails(@Param("id") Long id);

	@EntityGraph(attributePaths = {"claimant", "item", "item.category", "item.place", "item.desk"})
	Page<Claim> findByItemDeskIdAndStatus(Long deskId, ClaimStatus status, Pageable pageable);

	List<Claim> findByItemIdAndStatus(Long itemId, ClaimStatus status);
}
