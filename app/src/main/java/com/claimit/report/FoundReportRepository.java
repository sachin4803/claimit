package com.claimit.report;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface FoundReportRepository extends JpaRepository<FoundReport, Long> {

    List<FoundReport> findByReporterIdOrderByIdDesc(Long userId);

    Optional<FoundReport> findByIdAndReporterId(Long id, Long userId);

    List<FoundReport> findByStatusAndOpenUntilLessThanEqual(ReportStatus status, LocalDate day);

    @Query("""
            select new com.claimit.report.FoundSummary(f.category, f.areaName, f.dateFound)
            from FoundReport f
            where f.status = :status
            order by f.dateFound desc, f.id desc
            """)
    Slice<FoundSummary> findSummaries(@Param("status") ReportStatus status, Pageable page);

    @Query("select r from FoundReport r where r.closedOn <= :day and r.description <> :removed")
    List<FoundReport> findWithDetailsToRemove(@Param("day") LocalDate day, @Param("removed") String removed);

    /** A quick first cut inside the database. The exact check is in MatchFilter. */
    @Query("""
            select r from FoundReport r
            where r.status = com.claimit.report.ReportStatus.OPEN
              and r.reporter.id <> :userId
              and r.dateFound >= :earliestDate
              and r.latitude between :south and :north
              and r.longitude between :west and :east
            """)
    List<FoundReport> findCandidates(@Param("userId") Long userId, @Param("earliestDate") LocalDate earliestDate,
                                     @Param("south") double south, @Param("north") double north,
                                     @Param("west") double west, @Param("east") double east);
}
