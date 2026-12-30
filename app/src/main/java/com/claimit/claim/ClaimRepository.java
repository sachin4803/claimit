package com.claimit.claim;

import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ClaimRepository extends JpaRepository<Claim, Long> {

    @Query("""
            select c from Claim c join fetch c.lost l join fetch c.found f
            where l.reporter.id = :userId or f.reporter.id = :userId
            order by c.id desc
            """)
    List<Claim> findAllOf(@Param("userId") Long userId);

    @Query("select c.found.id from Claim c where c.lost.reporter.id = :userId")
    List<Long> findFoundIdsClaimedBy(@Param("userId") Long userId);

    @Query("select c from Claim c join fetch c.lost join fetch c.found where c.status in :statuses")
    List<Claim> findWithStatus(@Param("statuses") Collection<ClaimStatus> statuses);

    @Query("select c from Claim c where c.lost.id = :lostId")
    List<Claim> findForLost(@Param("lostId") Long lostId);

    @Query("select c from Claim c where c.found.id = :foundId")
    List<Claim> findForFound(@Param("foundId") Long foundId);
}
