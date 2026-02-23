package com.gpha.middleware.repository;

import com.gpha.middleware.entity.PatientInfo;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface PatientInfoRepository extends JpaRepository<PatientInfo, Long> {
    Optional<PatientInfo> findByPatientId(String patientId);
}
