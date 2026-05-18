package com.booknest.notification.controller;

import com.booknest.notification.dto.request.CreateNotificationRequest;
import com.booknest.notification.dto.request.EmailAlertRequest;
import com.booknest.notification.entity.Notification;
import com.booknest.notification.service.NotificationService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(NotificationController.class)
class NotificationControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private NotificationService notificationService;

    @Autowired
    private ObjectMapper objectMapper;

    private Notification mockNotif;

    @BeforeEach
    void setUp() {
        mockNotif = Notification.builder()
                .notificationId(1).userId(10).type(Notification.NotificationType.ORDER_PLACED)
                .message("Placed").isRead(false).createdAt(LocalDateTime.now()).build();
    }

    @Test
    void send_success() throws Exception {
        CreateNotificationRequest req = new CreateNotificationRequest(10, "ORDER_PLACED", "Placed");
        when(notificationService.sendNotification(anyInt(), anyString(), anyString())).thenReturn(mockNotif);

        mockMvc.perform(post("/api/v1/notifications")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.message").value("Placed"));
    }

    @Test
    void getByUser_success() throws Exception {
        when(notificationService.getByUser(10)).thenReturn(List.of(mockNotif));
        mockMvc.perform(get("/api/v1/notifications/user/10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].userId").value(10));
    }

    @Test
    void markAsRead_success() throws Exception {
        mockMvc.perform(patch("/api/v1/notifications/1/read"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Notification marked as read"));
    }

    @Test
    void getUnreadCount_success() throws Exception {
        when(notificationService.getUnreadCount(10)).thenReturn(5);
        mockMvc.perform(get("/api/v1/notifications/user/10/unread-count"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.unreadCount").value(5));
    }

    @Test
    void sendEmail_success() throws Exception {
        EmailAlertRequest req = new EmailAlertRequest("test@ex.com", "Sub", "Body");
        mockMvc.perform(post("/api/v1/notifications/email")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Email sent successfully"));
    }

    @Test
    void markAllRead_success() throws Exception {
        mockMvc.perform(patch("/api/v1/notifications/user/10/read-all"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("All notifications marked as read"));
    }

    @Test
    void deleteNotification_success() throws Exception {
        mockMvc.perform(delete("/api/v1/notifications/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Notification deleted"));
    }

    @Test
    void getAll_success() throws Exception {
        when(notificationService.getAll()).thenReturn(List.of(mockNotif));
        mockMvc.perform(get("/api/v1/notifications"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].userId").value(10));
    }

    @Test
    void getAll_emptyList() throws Exception {
        when(notificationService.getAll()).thenReturn(List.of());
        mockMvc.perform(get("/api/v1/notifications"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());
    }
}
