package com.claimit.account;

import com.claimit.account.EmailLink.Purpose;
import java.time.LocalDateTime;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface EmailLinkRepository extends JpaRepository<EmailLink, Long> {

    Optional<EmailLink> findByFingerprintAndPurpose(String fingerprint, Purpose purpose);

    @Modifying
    @Query("delete from EmailLink l where l.userId = :userId and l.purpose = :purpose")
    void deleteOf(@Param("userId") Long userId, @Param("purpose") Purpose purpose);

    @Modifying
    @Query("delete from EmailLink l where l.userId = :userId")
    void deleteAllOf(@Param("userId") Long userId);

    @Modifying
    @Query("delete from EmailLink l where l.expiresAt < :time")
    void deleteExpired(@Param("time") LocalDateTime time);
}
