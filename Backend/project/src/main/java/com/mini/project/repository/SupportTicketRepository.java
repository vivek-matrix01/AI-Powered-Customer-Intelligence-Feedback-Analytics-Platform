package com.mini.project.repository;

import com.mini.project.entity.SupportTicket;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface SupportTicketRepository extends JpaRepository<SupportTicket, Long> {
    @Query("select t from SupportTicket t join fetch t.review r join fetch r.user u where u.id = :owner order by t.createdAt desc")
    List<SupportTicket> findOwned(@Param("owner") Long owner, Pageable page);

    @Query("select t from SupportTicket t join fetch t.review r join fetch r.user u where u.role <> 'DEMO' order by t.createdAt desc")
    List<SupportTicket> findRealTickets(Pageable page);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from SupportTicket t where t.id = :id")
    Optional<SupportTicket> lockById(@Param("id") Long id);

    @Query("select t.id from SupportTicket t where t.status = :open and t.firstResponseAt is null and t.escalatedAt is null and t.dueAt <= :now order by t.dueAt")
    List<Long> findOverdue(@Param("now") Instant now, @Param("open") SupportTicket.Status open, Pageable page);
}
