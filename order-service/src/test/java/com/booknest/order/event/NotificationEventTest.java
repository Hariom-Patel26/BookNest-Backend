package com.booknest.order.event;

import org.junit.jupiter.api.Test;
import java.time.LocalDateTime;
import static org.assertj.core.api.Assertions.assertThat;

class NotificationEventTest {
    @Test
    void testLombokMethods() {
        LocalDateTime now = LocalDateTime.now();
        NotificationEvent event1 = NotificationEvent.builder()
            .userId(1).type("T").message("M").email("E").subject("S").timestamp(now).build();
            
        NotificationEvent event2 = new NotificationEvent(1, "T", "M", "E", "S", now);
        NotificationEvent event3 = new NotificationEvent();
        event3.setUserId(1); event3.setType("T"); event3.setMessage("M");
        event3.setEmail("E"); event3.setSubject("S"); event3.setTimestamp(now);
        
        assertThat(event1).isEqualTo(event2).hasSameHashCodeAs(event2);
        assertThat(event2).isEqualTo(event3);
        assertThat(event1.toString()).contains("userId=1");
        
        assertThat(event1.getUserId()).isEqualTo(1);
        assertThat(event1.getType()).isEqualTo("T");
        assertThat(event1.getMessage()).isEqualTo("M");
        assertThat(event1.getEmail()).isEqualTo("E");
        assertThat(event1.getSubject()).isEqualTo("S");
        assertThat(event1.getTimestamp()).isEqualTo(now);
        
        NotificationEvent defaultEvent = NotificationEvent.builder().build();
        assertThat(defaultEvent.getTimestamp()).isNotNull();
    }
}
