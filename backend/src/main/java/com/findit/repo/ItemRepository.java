package com.findit.repo;

import com.findit.model.Item;
import com.findit.model.ItemStatus;
import com.findit.model.ItemType;
import com.findit.model.ModerationStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface ItemRepository extends JpaRepository<Item, Long>, JpaSpecificationExecutor<Item> {
    long countByType(ItemType type);
    long countByStatus(ItemStatus status);
    long countByFlaggedTrue();
    long countByStaffVerifiedTrue();
    long countByStaffVerifiedFalseAndType(ItemType type);
    long countByModerationStatus(ModerationStatus status);
    long countByReporterEmailIgnoreCase(String email);
    long countByReporterEmailIgnoreCaseAndFlaggedTrue(String email);
    List<Item> findByReporterEmailIgnoreCaseOrderByCreatedAtDesc(String email);
    Page<Item> findByReporterEmailIgnoreCase(String email, Pageable pageable);
    List<Item> findTop5ByReporterEmailIgnoreCaseOrderByCreatedAtDesc(String email);
    List<Item> findTop10ByOrderByCreatedAtDesc();
    List<Item> findByReporterIsNull();
    List<Item> findByFlaggedTrueOrderByUpdatedAtDesc();
    List<Item> findAllByOrderByCreatedAtDesc();

    @Query("SELECT i.category, COUNT(i) FROM Item i GROUP BY i.category ORDER BY COUNT(i) DESC")
    List<Object[]> countGroupedByCategory();

    @Query("SELECT DISTINCT i.category FROM Item i ORDER BY i.category ASC")
    List<String> findDistinctCategories();
}
