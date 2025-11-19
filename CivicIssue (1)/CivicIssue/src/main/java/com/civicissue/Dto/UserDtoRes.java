package com.civicissue.Dto;

import com.civicissue.Entity.UserEntity;
import lombok.*;

@Data
@EqualsAndHashCode(callSuper = true)
@AllArgsConstructor
public class UserDtoRes extends UserDtoReq {
    private Long id;
    private String role;
    private String profilePicture; // Profile picture URL
    private UserEntity.AccountStatus accountStatus;
    
    public UserDtoRes() {

    }
}
