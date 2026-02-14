package com.platform.model.dto.enterprise;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SandboxSeedRequest {
    private String seedType; // DEMO_DATA, TEST_DATA, MINIMAL, FULL
}
