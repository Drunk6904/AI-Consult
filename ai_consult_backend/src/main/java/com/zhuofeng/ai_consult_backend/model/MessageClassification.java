package com.zhuofeng.ai_consult_backend.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "message_classifications")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class MessageClassification {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(name = "message_id", nullable = false)
    private Long messageId;
    
    @Column(name = "category_level1", length = 100)
    private String categoryLevel1;
    
    @Column(name = "category_level2", length = 100)
    private String categoryLevel2;
    
    @Column(name = "full_category", length = 200)
    private String fullCategory;
    
    @Column(name = "confidence")
    private Double confidence;
    
    @Column(name = "classification_method", length = 20)
    private String classificationMethod;
    
    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;
    
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;
    
    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
    }
    
    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}
