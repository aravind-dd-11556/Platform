package com.platform.model.dto.acl;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class BulkInviteRequest {

    @NotEmpty(message = "At least one invitation is required")
    @Valid
    private List<InviteRequest> invitations;
}
