package com.mini.project.repository;

import com.mini.project.entity.TicketEvent;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface TicketEventRepository extends JpaRepository<TicketEvent, Long> {
    List<TicketEvent> findByTicketIdOrderByOccurredAtAscIdAsc(Long ticketId);
}
