package com.civicissue.Service;

import com.civicissue.Dto.UserDtoReq;
import com.civicissue.Dto.UserDtoRes;
import com.civicissue.Entity.UserEntity;
import com.civicissue.Repository.UserRepo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.logging.Logger;

@Service
public class UserService {

    private static final Logger logger = Logger.getLogger(UserService.class.getName());

    @Autowired
    private UserRepo userRepo;

    @Autowired
    private PasswordEncoder passwordEncoder;


    // ---------------------------------------------------
    // ✅ REGISTER USER
    // ---------------------------------------------------
    @Transactional
    public UserDtoRes registerUser(UserDtoReq dto) {
        try {
            logger.info("Attempting to register user with email: " + dto.getEmail());

            // Validate email
            if (dto.getEmail() == null || dto.getEmail().trim().isEmpty()) {
                throw new RuntimeException("Email is required");
            }

            // Validate password
            if (dto.getPassword() == null || dto.getPassword().trim().isEmpty()) {
                throw new RuntimeException("Password is required");
            }

            // Check if email already exists
            if (userRepo.findByEmail(dto.getEmail()).isPresent()) {
                logger.warning("Email already exists: " + dto.getEmail());
                throw new RuntimeException("Email already registered. Please login.");
            }

            // Validate name
            String fullName = dto.getName();
            if (fullName == null || fullName.trim().isEmpty()) {
                fullName = "User"; // Default name if not provided
            }

            // Determine role and account status based on requested role
            String role = "USER";
            UserEntity.AccountStatus accountStatus = UserEntity.AccountStatus.ACTIVE;
            
            if ("MUNICIPAL".equalsIgnoreCase(dto.getRequestedRole())) {
                role = "MUNICIPAL";
                accountStatus = UserEntity.AccountStatus.PENDING; // Requires admin approval
                logger.info("Municipal registration - setting status to PENDING");
            }

            // Build user entity
            UserEntity u = UserEntity.builder()
                    .fullName(fullName.trim())
                    .email(dto.getEmail().trim().toLowerCase())
                    .password(passwordEncoder.encode(dto.getPassword()))
                    .role(role)
                    .accountStatus(accountStatus)
                    .address(dto.getAddress() != null ? dto.getAddress() : "")
                    .phoneNo(dto.getPhone() != null ? dto.getPhone() : "")
                    .latitude(dto.getLatitude()) // Can be null
                    .longitude(dto.getLongitude()) // Can be null
                    .isEmailVerify(false)
                    .build();

            // Save user
            logger.info("Saving user to database...");
            UserEntity saved = userRepo.save(u);
            logger.info("User saved successfully with ID: " + saved.getId());

            // Verify save by fetching
            UserEntity verify = userRepo.findById(saved.getId()).orElse(null);
            if (verify == null) {
                logger.severe("User was not persisted! ID: " + saved.getId());
                throw new RuntimeException("Failed to save user. Please try again.");
            }

            logger.info("User registration successful for: " + saved.getEmail());
            return toResponse(saved);

        } catch (Exception e) {
            logger.severe("Error registering user: " + e.getMessage());
            e.printStackTrace();
            throw new RuntimeException("Registration failed: " + e.getMessage(), e);
        }
    }



    // ---------------------------------------------------
    // ✅ LOGIN USER
    // ---------------------------------------------------
    public UserDtoRes loginUser(String email, String password) {

        UserEntity user = userRepo.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));

        if (!passwordEncoder.matches(password, user.getPassword())) {
            throw new RuntimeException("Invalid email or password");
        }

        return toResponse(user);
    }
  // ---------------------------------------------------
    // ✅ UPDATE LOCATION
    // ---------------------------------------------------
    public void updateLocation(String email, Double lat, Double lon) {

        UserEntity user = userRepo.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));

        user.setLatitude(lat);
        user.setLongitude(lon);

        userRepo.save(user);
    }




    // ---------------------------------------------------
    // ✅ GET USER BY EMAIL
    // ---------------------------------------------------
    public UserDtoRes getUserByEmail(String email) {

        UserEntity user = userRepo.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));

        return toResponse(user);
    }
    // ---------------------------------------------------
    // ✅ CREATE ADMIN USER
    // ---------------------------------------------------
    public UserDtoRes createAdminUser(UserDtoReq dto) {
        if (userRepo.findByEmail(dto.getEmail()).isPresent()) {
            throw new RuntimeException("Email already registered. Please login.");
        }

        UserEntity admin = UserEntity.builder()
                .fullName(dto.getName())
                .email(dto.getEmail())
                .password(passwordEncoder.encode(dto.getPassword()))
                .role("ADMIN")
                .address(dto.getAddress())
                .phoneNo(dto.getPhone())
                .build();

        UserEntity saved = userRepo.save(admin);
        return toResponse(saved);
    }

    // ---------------------------------------------------
    // ✅ UPDATE USER PROFILE
    // ---------------------------------------------------
    @Transactional
    public UserDtoRes updateProfile(String email, UserDtoReq dto) {
        UserEntity user = userRepo.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));

        if (dto.getName() != null && !dto.getName().trim().isEmpty()) {
            user.setFullName(dto.getName().trim());
        }
        if (dto.getAddress() != null) {
            user.setAddress(dto.getAddress());
        }
        if (dto.getPhone() != null) {
            user.setPhoneNo(dto.getPhone());
        }
        if (dto.getLatitude() != null && dto.getLongitude() != null) {
            user.setLatitude(dto.getLatitude());
            user.setLongitude(dto.getLongitude());
        }
        // Note: Email cannot be changed - it's the unique identifier

        UserEntity saved = userRepo.save(user);
        return toResponse(saved);
    }

    // ---------------------------------------------------
    // ✅ UPDATE PROFILE PICTURE
    // ---------------------------------------------------
    @Transactional
    public UserDtoRes updateProfilePicture(String email, String profilePicturePath) {
        UserEntity user = userRepo.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));

        // Delete old profile picture if exists
        if (user.getProfile() != null && !user.getProfile().isEmpty()) {
            // Old picture will be replaced, can optionally delete it
        }

        user.setProfile(profilePicturePath);
        UserEntity saved = userRepo.save(user);
        return toResponse(saved);
    }

    // ---------------------------------------------------
    // ✅ ENTITY → DTO
    // ---------------------------------------------------
    private UserDtoRes toResponse(UserEntity user) {
        UserDtoRes dto = new UserDtoRes();
        dto.setId(user.getId());
        dto.setName(user.getFullName());
        dto.setEmail(user.getEmail());
        dto.setRole(user.getRole());
        dto.setAddress(user.getAddress());
        dto.setPhone(user.getPhoneNo());
        dto.setLatitude(user.getLatitude());
        dto.setLongitude(user.getLongitude());
        dto.setProfilePicture(user.getProfile()); // Include profile picture URL
        dto.setAccountStatus(user.getAccountStatus());
        return dto;
    }

    // ---------------------------------------------------
    // ✅ GET ALL MUNICIPAL ACCOUNTS (ADMIN ONLY)
    // ---------------------------------------------------
    public List<UserDtoRes> getAllMunicipalAccounts() {
        List<UserEntity> municipalUsers = userRepo.findByRole("MUNICIPAL");
        return municipalUsers.stream()
                .map(this::toResponse)
                .toList();
    }

    // ---------------------------------------------------
    // ✅ UPDATE ACCOUNT STATUS (ADMIN ONLY)
    // ---------------------------------------------------
    @Transactional
    public UserDtoRes updateAccountStatus(Long userId, UserEntity.AccountStatus newStatus) {
        UserEntity user = userRepo.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));
        
        user.setAccountStatus(newStatus);
        UserEntity saved = userRepo.save(user);
        logger.info("Updated account status for user " + user.getEmail() + " to " + newStatus);
        return toResponse(saved);
    }

    // ---------------------------------------------------
    // ✅ DELETE USER ACCOUNT (ADMIN ONLY)
    // ---------------------------------------------------
    @Transactional
    public void deleteUserAccount(Long userId) {
        UserEntity user = userRepo.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));
        
        logger.info("Deleting user account: " + user.getEmail());
        userRepo.delete(user);
    }

}
