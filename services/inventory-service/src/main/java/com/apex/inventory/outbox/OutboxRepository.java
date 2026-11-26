package com.apex.inventory.outbox;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.sql.SQLException;
import java.time.Duration;
import java.util.List;
import java.util.UUID;

@Repository
public class OutboxRepository {
    private final JdbcTemplate jdbc;
    public OutboxRepository(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    @Transactional
    public List<OutboxEvent> claim(int limit, Duration lease) {
        return jdbc.query("WITH candidates AS (SELECT id FROM outbox_events WHERE (status='PENDING' AND next_attempt_at<=CURRENT_TIMESTAMP) OR (status='IN_FLIGHT' AND lease_until<CURRENT_TIMESTAMP) ORDER BY created_at,id FOR UPDATE SKIP LOCKED LIMIT ?) UPDATE outbox_events o SET status='IN_FLIGHT',lease_token=gen_random_uuid(),lease_until=CURRENT_TIMESTAMP + (? * INTERVAL '1 second') FROM candidates c WHERE o.id=c.id RETURNING o.id,o.event_type,o.payload::text,o.attempt_count,o.lease_token",
                (rs, row) -> map(rs), limit, lease.toSeconds());
    }

    public void markAccepted(OutboxEvent event) {
        jdbc.update("UPDATE outbox_events SET status='DISPATCHED',attempt_count=attempt_count+1,dispatched_at=CURRENT_TIMESTAMP,lease_token=NULL,lease_until=NULL,last_error=NULL WHERE id=? AND status='IN_FLIGHT' AND lease_token=?", event.id(), event.leaseToken());
    }

    public void markFailed(OutboxEvent event, Throwable error) {
        jdbc.update("UPDATE outbox_events SET attempt_count=attempt_count+1,last_error=?,status=CASE WHEN attempt_count+1>=? THEN 'FAILED' ELSE 'PENDING' END,next_attempt_at=CASE WHEN attempt_count+1>=? THEN next_attempt_at ELSE CURRENT_TIMESTAMP + (? * INTERVAL '1 millisecond') END,lease_token=NULL,lease_until=NULL WHERE id=? AND status='IN_FLIGHT' AND lease_token=?",
                safeMessage(error), OutboxDispatchPolicy.MAX_ATTEMPTS, OutboxDispatchPolicy.MAX_ATTEMPTS,
                OutboxDispatchPolicy.retryDelay(event.attempts() + 1).toMillis(), event.id(), event.leaseToken());
    }

    private String safeMessage(Throwable error) {
        String message = error.getMessage() == null ? error.getClass().getSimpleName() : error.getMessage();
        return message.length() > 1000 ? message.substring(0, 1000) : message;
    }
    private OutboxEvent map(java.sql.ResultSet rs) throws SQLException {
        return new OutboxEvent(rs.getObject("id", UUID.class), rs.getString("event_type"), rs.getString("payload"), rs.getInt("attempt_count"), rs.getObject("lease_token", UUID.class));
    }
}
