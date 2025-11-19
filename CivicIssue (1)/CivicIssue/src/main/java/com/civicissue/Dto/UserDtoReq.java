package com.civicissue.Dto;

import lombok.*;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Setter
@Getter
@Builder
public class UserDtoReq {
    private String name;
    private String email;
    private String password;
    private String address;
    private String phone;
    private Double latitude;
    private Double longitude;
    private String requestedRole; // "USER" or "MUNICIPAL"
}
