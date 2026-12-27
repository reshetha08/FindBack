package com.findback.claim;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ClaimAnswerRepository extends JpaRepository<ClaimAnswer, Long> {

	@Query("""
			SELECT ca FROM ClaimAnswer ca
			JOIN FETCH ca.itemAnswer ia
			LEFT JOIN FETCH ia.template
			WHERE ca.claim.id IN :claimIds
			ORDER BY ia.id ASC
			""")
	List<ClaimAnswer> findByClaimIdInWithItemAnswer(@Param("claimIds") List<Long> claimIds);

	@Modifying
	@Query("DELETE FROM ClaimAnswer ca WHERE ca.claim.id IN (SELECT c.id FROM Claim c WHERE c.item.id = :itemId)")
	int deleteByItemId(@Param("itemId") Long itemId);
}
