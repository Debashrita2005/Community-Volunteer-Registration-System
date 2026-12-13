package com.bcet.club.repository;

import com.bcet.club.entity.CertificateConfig;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface CertificateConfigRepository extends JpaRepository<CertificateConfig, Long> {
}
