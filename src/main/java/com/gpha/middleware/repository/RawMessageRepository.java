package com.gpha.middleware.repository;

import com.gpha.middleware.entity.RawMessage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface RawMessageRepository extends JpaRepository<RawMessage, Long> {
}
