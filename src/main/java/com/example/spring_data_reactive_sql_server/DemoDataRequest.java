package com.example.spring_data_reactive_sql_server;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record DemoDataRequest(@NotBlank @Size(max = 200) String message) {
}
