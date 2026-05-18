package com.booknest.order.dto.request;

import com.booknest.order.entity.ItemType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OrderItemRequest {
    
    // Changed from int to Integer to safely allow nulls for Mystery Boxes
    private Integer bookId; 
    
    private String bookTitle;
    private double price;
    private int quantity;
    
    // ─── Mystery Box Fields Added ─────────────────────────────────────────
    private ItemType itemType;
    private List<Integer> boxBookIds;
}