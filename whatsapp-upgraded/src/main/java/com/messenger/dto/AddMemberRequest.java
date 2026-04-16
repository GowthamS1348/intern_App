package com.messenger.dto;

import jakarta.validation.constraints.NotNull;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AddMemberRequest {
    @NotNull private Long groupId;
    @NotNull private Long requesterId;
    @NotNull private Long userId;
}
