package com.claimit.report;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface LostReportRepository extends JpaRepository<LostReport, Long> {

    List<LostReport> findByReporterIdOrderByIdDesc(Long userId);

    Optional<LostReport> findByIdAndReporterId(Long id, Long userId);

    List<LostReport> findByStatusAndOpenUntilLessThanEqual(ReportStatus status, LocalDate day);

    @Query("select r from LostReport r where r.closedOn <= :day and r.description <> :removed")
    List<LostReport> findWithDetailsToRemove(@Param("day") LocalDate day, @Param("removed") String removed);

    /** A quick first cut inside the database. The exact check is in MatchFilter. */
    @Query("""
            select r from LostReport r
            where r.status = com.claimit.report.ReportStatus.OPEN
              and r.reporter.id <> :userId
              and r.dateLost <= :latestDate
              and r.latitude between :south and :north
              and r.longitude between :west and :east
            """)
    List<LostReport> findCandidates(@Param("userId") Long userId, @Param("latestDate") LocalDate latestDate,
                                    @Param("south") double south, @Param("north") double north,
                                    @Param("west") double west, @Param("east") double east);
}
