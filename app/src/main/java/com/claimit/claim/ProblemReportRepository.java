package com.claimit.claim;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProblemReportRepository extends JpaRepository<ProblemReport, Long> {

    @Query("select count(distinct p.raisedBy) from ProblemReport p where p.aboutUser = :userId")
    long countPeopleWhoReported(@Param("userId") Long userId);

    @Modifying
    @Query("update ProblemReport p set p.reason = :text where p.raisedBy = :userId")
    void removeReasonsWrittenBy(@Param("userId") Long userId, @Param("text") String text);
}
