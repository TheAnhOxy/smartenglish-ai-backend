package com.smartenglish.auth.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AdminActiveUsersDTO implements Serializable {
    private static final long serialVersionUID = 1L;

    private String day; // "T2", "T3", "T4", "T5", "T6", "T7", "CN"
    private String date; // "YYYY-MM-DD"
    private Long free;
    private Long premium;
}
