package com.findback.claim;

import com.findback.user.User;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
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

	boolean existsByItemIdAndStatus(Long itemId, ClaimStatus status);

	@Query("""
			SELECT c.id FROM Claim c
			WHERE c.item.id = :itemId
			  AND c.id <> :acceptedClaimId
			  AND c.status = com.findback.claim.ClaimStatus.PENDING
			""")
	List<Long> findOtherPendingClaimIds(@Param("itemId") Long itemId, @Param("acceptedClaimId") Long acceptedClaimId);

	@Query("SELECT c.item.id FROM Claim c WHERE c.id = :id")
	Optional<Long> findItemIdById(@Param("id") Long id);

	@Query("""
			SELECT c.id FROM Claim c
			JOIN c.item i
			WHERE i.status = com.findback.item.ItemStatus.CLAIM_ACCEPTED
			  AND i.acceptedClaimId = c.id
			  AND c.status = com.findback.claim.ClaimStatus.ACCEPTED
			  AND c.acceptedAt IS NOT NULL
			  AND c.acceptedAt < :cutoff
			  AND c.reminderSentAt IS NULL
			ORDER BY c.id ASC
			""")
	List<Long> findAcceptedIdsForReminder(@Param("cutoff") Instant cutoff);

	@Query("""
			SELECT c.id FROM Claim c
			JOIN c.item i
			WHERE i.status = com.findback.item.ItemStatus.CLAIM_ACCEPTED
			  AND i.acceptedClaimId = c.id
			  AND c.status = com.findback.claim.ClaimStatus.ACCEPTED
			  AND c.acceptedAt IS NOT NULL
			  AND c.acceptedAt < :cutoff
			ORDER BY c.id ASC
			""")
	List<Long> findAcceptedIdsForNotCollected(@Param("cutoff") Instant cutoff);

	@Modifying
	@Query("""
			UPDATE Claim c
			SET c.status = com.findback.claim.ClaimStatus.NOT_SELECTED,
			    c.decidedBy = :decidedBy,
			    c.decidedAt = :decidedAt
			WHERE c.item.id = :itemId
			  AND c.id <> :acceptedClaimId
			  AND c.status = com.findback.claim.ClaimStatus.PENDING
			""")
	int markOtherPendingClaimsNotSelected(
			@Param("itemId") Long itemId,
			@Param("acceptedClaimId") Long acceptedClaimId,
			@Param("decidedBy") User decidedBy,
			@Param("decidedAt") Instant decidedAt);

	@Query("""
			SELECT c FROM Claim c
			JOIN FETCH c.claimant cl
			JOIN FETCH c.item i
			JOIN FETCH i.category
			JOIN FETCH i.place
			JOIN FETCH i.desk
			WHERE c.status = com.findback.claim.ClaimStatus.ACCEPTED
			  AND i.status = com.findback.item.ItemStatus.CLAIM_ACCEPTED
			  AND i.desk.id = :deskId
			  AND UPPER(cl.regNo) = UPPER(:regNo)
			ORDER BY c.acceptedAt ASC, c.id ASC
			""")
	List<Claim> findAcceptedForHandover(@Param("deskId") Long deskId, @Param("regNo") String regNo);
}
