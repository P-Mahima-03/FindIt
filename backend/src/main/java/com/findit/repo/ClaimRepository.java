package com.findit.repo;

import com.findit.model.Claim;
import com.findit.model.ClaimStatus;
import org.springframework.data.jpa.repository.JpaRepository;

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
    long countByItemIdAndStatus(Long itemId, ClaimStatus status);
    long countByItemReporterEmailIgnoreCaseAndStatus(String email, ClaimStatus status);
    long countByClaimantEmailIgnoreCaseAndStatus(String email, ClaimStatus status);
    void deleteByItemId(Long itemId);
}
