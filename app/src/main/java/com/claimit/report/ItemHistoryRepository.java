package com.claimit.report;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ItemHistoryRepository extends JpaRepository<ItemHistory, Long> {

    List<ItemHistory> findByFoundIdOrderById(Long foundId);
}
