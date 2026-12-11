package com.hemanth.helpdesk.repository;

import com.hemanth.helpdesk.entity.QaReview;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface QaReviewRepository extends JpaRepository<QaReview, Long> {

    boolean existsByTicket_Id(Long ticketId);

    Optional<QaReview> findByTicket_Id(Long ticketId);

    List<QaReview> findAllByOrderByCreatedAtDesc();

    @Query("select avg(r.score) from QaReview r")
    Double averageScore();
}
