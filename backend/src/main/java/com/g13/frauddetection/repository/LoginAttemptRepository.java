package com.g13.frauddetection.repository;

import com.g13.frauddetection.model.LoginAttempt;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface LoginAttemptRepository extends JpaRepository<LoginAttempt, Long> {

    List<LoginAttempt> findByIpAddressOrderByTimestampDesc(String ipAddress);

    List<LoginAttempt> findByUser_IdOrderByTimestampDesc(Long userId);

    @Query("SELECT la FROM LoginAttempt la WHERE la.ipAddress = :ip AND la.timestamp > :since")
    List<LoginAttempt> findRecentByIp(@Param("ip") String ipAddress, @Param("since") LocalDateTime since);

    @Query("SELECT la FROM LoginAttempt la WHERE la.user.id = :userId AND la.timestamp > :since")
    List<LoginAttempt> findRecentByUserId(@Param("userId") Long userId, @Param("since") LocalDateTime since);

    @Query("SELECT COUNT(la) FROM LoginAttempt la WHERE la.ipAddress = :ip AND la.actionTaken = 'BLOCKED' AND la.timestamp > :since")
    long countBlockedAttemptsByIp(@Param("ip") String ipAddress, @Param("since") LocalDateTime since);

    List<LoginAttempt> findTop10ByOrderByTimestampDesc();
}
