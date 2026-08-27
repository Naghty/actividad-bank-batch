package com.duoc.bankbatch.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "batch_error_log")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class BatchErrorLogEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "job_name")
    private String jobName;

    @Column(name = "raw_record")
    private String rawRecord;

    @Column(name = "error_message")
    private String errorMessage;

    @Column(name = "occurred_at")
    private LocalDateTime occurredAt;
}
