package com.claimit.match;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface MatchRepository extends JpaRepository<Match, Long> {

    boolean existsByLostIdAndFoundId(Long lostId, Long foundId);

    Optional<Match> findByLostIdAndFoundId(Long lostId, Long foundId);

    @Query("select m from Match m join fetch m.found where m.lost.id = :lostId")
    List<Match> findForLost(@Param("lostId") Long lostId);

    @Query("select m from Match m where m.lost.id = :lostId and m.reason is not null")
    List<Match> findReasonsForLost(@Param("lostId") Long lostId);

    @Query("select m from Match m where m.found.id = :foundId and m.reason is not null")
    List<Match> findReasonsForFound(@Param("foundId") Long foundId);
}
