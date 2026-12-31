package com.findit.repo;

import com.findit.model.Claim;
import com.findit.model.ClaimStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface ClaimRepository extends JpaRepository<Claim, Long> {
    List<Claim> findAllByOrderByCreatedAtDesc();
    List<Claim> findByItemIdOrderByCreatedAtDesc(Long itemId);
    List<Claim> findByClaimantEmailIgnoreCaseOrderByCreatedAtDesc(String email);
    List<Claim> findByItemReporterEmailIgnoreCaseOrderByCreatedAtDesc(String email);
    List<Claim> findByDisputedTrueOrStatusOrderByCreatedAtDesc(ClaimStatus status);
    List<Claim> findByStatusInOrderByCreatedAtDesc(List<ClaimStatus> statuses);
    boolean existsByItemIdAndClaimantEmailIgnoreCaseAndStatusIn(Long itemId, String email, List<ClaimStatus> statuses);
    long countByStatus(ClaimStatus status);
    long countByDisputedTrue();
    long countByItemId(Long itemId);
    long countByItemIdAndStatus(Long itemId, ClaimStatus status);
    long countByItemReporterEmailIgnoreCaseAndStatus(String email, ClaimStatus status);
    long countByClaimantEmailIgnoreCaseAndStatus(String email, ClaimStatus status);

    @Query("SELECT c.item.id, COUNT(c), SUM(CASE WHEN c.status = :pendingStatus THEN 1 ELSE 0 END) "
            + "FROM Claim c WHERE c.item.id IN :itemIds GROUP BY c.item.id")
    List<Object[]> countClaimsByItemIds(
            @Param("itemIds") Collection<Long> itemIds,
            @Param("pendingStatus") ClaimStatus pendingStatus
    );

    void deleteByItemId(Long itemId);
}
