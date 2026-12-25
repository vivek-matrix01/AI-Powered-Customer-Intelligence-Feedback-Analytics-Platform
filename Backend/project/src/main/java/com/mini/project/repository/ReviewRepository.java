package com.mini.project.repository;


import com.mini.project.entity.Review;
import com.mini.project.entity.ReviewProcessingStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.time.Instant;

@Repository
public interface ReviewRepository extends JpaRepository<Review, Long> {

    List<Review> findByProductId(Long productId);
    List<Review> findByUserId(Long userId);

    Optional<Review> findByIdAndUserId(Long id, Long userId);

    @Query("select r.id from Review r where r.processingStatus in :states and r.nextAttemptAt <= :now order by r.nextAttemptAt, r.id")
    List<Long> findReadyJobs(@Param("states") List<ReviewProcessingStatus> states, @Param("now") Instant now, Pageable page);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from Review r where r.id = :id")
    Optional<Review> lockById(@Param("id") Long id);

}
