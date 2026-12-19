package com.hospital.common.security;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import com.hospital.user.entity.Role;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class AuthenticatedUser {
    private Long userId;
    private String email;
    private String role;

}

