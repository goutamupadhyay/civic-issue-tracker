package com.civicissue.Service;


import com.civicissue.Entity.UserEntity;
import com.civicissue.Repository.UserRepo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class CustomUserDetailsService implements UserDetailsService {

    @Autowired
    private UserRepo userRepo;

    @Override
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        UserEntity user = userRepo.findByEmail(email)
                .orElseThrow(() -> new UsernameNotFoundException("User not found with email: " + email));

        // Check account status
        if (user.getAccountStatus() == UserEntity.AccountStatus.PENDING) {
            throw new UsernameNotFoundException("Account is pending approval. Please wait for admin verification.");
        }
        if (user.getAccountStatus() == UserEntity.AccountStatus.PAUSED) {
            throw new UsernameNotFoundException("Account has been suspended. Please contact administrator.");
        }
        if (user.getAccountStatus() == UserEntity.AccountStatus.REJECTED) {
            throw new UsernameNotFoundException("Account registration was rejected.");
        }

        List<GrantedAuthority> authorities = new ArrayList<>();
        authorities.add(new SimpleGrantedAuthority("ROLE_" + user.getRole()));

        return org.springframework.security.core.userdetails.User.builder()
                .username(user.getEmail())
                .password(user.getPassword())
                .authorities(authorities)
                .accountLocked(user.getAccountStatus() != UserEntity.AccountStatus.ACTIVE)
                .build();
    }
}
