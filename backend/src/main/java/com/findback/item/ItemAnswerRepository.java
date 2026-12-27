package com.findback.item;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ItemAnswerRepository extends JpaRepository<ItemAnswer, Long> {

	@Query("SELECT a FROM ItemAnswer a LEFT JOIN FETCH a.template WHERE a.item.id = :itemId ORDER BY a.id ASC")
	List<ItemAnswer> findByItemIdWithTemplate(@Param("itemId") Long itemId);

	@Query("SELECT a FROM ItemAnswer a LEFT JOIN FETCH a.template WHERE a.item.id IN :itemIds ORDER BY a.id ASC")
	List<ItemAnswer> findByItemIdInWithTemplate(@Param("itemIds") List<Long> itemIds);

	@Modifying
	@Query("DELETE FROM ItemAnswer a WHERE a.item.id = :itemId")
	int deleteByItemId(@Param("itemId") Long itemId);
}
