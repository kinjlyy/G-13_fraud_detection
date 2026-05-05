package com.g13.frauddetection.repository;

import com.g13.frauddetection.model.KnownDevice;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface KnownDeviceRepository extends JpaRepository<KnownDevice, Long> {

    List<KnownDevice> findByUser_Id(Long userId);

    Optional<KnownDevice> findByUser_IdAndDeviceFingerprint(Long userId, String deviceFingerprint);

    boolean existsByUser_IdAndDeviceFingerprint(Long userId, String deviceFingerprint);
}
