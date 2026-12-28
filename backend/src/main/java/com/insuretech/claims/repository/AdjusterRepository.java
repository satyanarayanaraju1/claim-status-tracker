package com.insuretech.claims.repository;

import com.insuretech.claims.data.Adjuster;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AdjusterRepository extends JpaRepository<Adjuster, String> {
}
