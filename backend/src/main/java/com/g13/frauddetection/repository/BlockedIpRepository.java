package com.g13.frauddetection.repository;

import com.g13.frauddetection.model.BlockedIp;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.Optional;

@Repository
public interface BlockedIpRepository extends JpaRepository<BlockedIp, Long> {

    Optional<BlockedIp> findByIpAddress(String ipAddress);

    boolean existsByIpAddress(String ipAddress);

    @Query("SELECT CASE WHEN COUNT(b) > 0 THEN true ELSE false END FROM BlockedIp b " +
           "WHERE b.ipAddress = :ip AND (b.expiresAt IS NULL OR b.expiresAt > :now)")
    boolean isIpCurrentlyBlocked(@Param("ip") String ipAddress, @Param("now") LocalDateTime now);

    void deleteByIpAddress(String ipAddress);
}
