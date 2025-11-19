package com.civicissue.Controller;

import com.civicissue.Dto.UserDtoReq;
import com.civicissue.Dto.UserDtoRes;
import com.civicissue.Service.FileStorageService;
import com.civicissue.Service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;



    @RestController
    @RequestMapping("/api/users")
    @CrossOrigin(origins = "*") // frontend se call allow karega
    public class UserController {

        @Autowired
        private UserService userService;

        @Autowired
        private FileStorageService fileStorageService;

        // ✅ Register user
        @PostMapping("/register")
        public ResponseEntity<?> registerUser(@RequestBody UserDtoReq dto) {
            try {
                System.out.println("Registration request received for email: " + dto.getEmail());
                
                // Validate required fields
                if (dto.getEmail() == null || dto.getEmail().trim().isEmpty()) {
                    return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                            .body("Email is required");
                }
                if (dto.getPassword() == null || dto.getPassword().trim().isEmpty()) {
                    return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                            .body("Password is required");
                }

                UserDtoRes response = userService.registerUser(dto);
                System.out.println("User registered successfully: " + response.getEmail());
                return ResponseEntity.status(HttpStatus.CREATED).body(response);
            } catch (RuntimeException e) {
                System.err.println("Registration error: " + e.getMessage());
                e.printStackTrace();
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body("Registration failed: " + e.getMessage());
            } catch (Exception e) {
                System.err.println("Unexpected error during registration: " + e.getMessage());
                e.printStackTrace();
                return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                        .body("An error occurred during registration. Please try again.");
            }
        }

        // ✅ Login user
        @GetMapping("/me")
        public ResponseEntity<UserDtoRes> getCurrentUser() {
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            if (auth != null && auth.isAuthenticated()) {
                String email = auth.getName();
                UserDtoRes user = userService.getUserByEmail(email);
                return ResponseEntity.ok(user);
            }
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }


        @PostMapping("/location")
        public ResponseEntity<String> updateLocation(
                @RequestHeader("X-User-Email") String email,
                @RequestBody UserDtoReq dto) {

            System.out.println("Frontend sent lat: " + dto.getLatitude());
            System.out.println("Frontend sent lon: " + dto.getLongitude());
            System.out.println("EMAIL RECEIVED ===> " + email);

            userService.updateLocation(email, dto.getLatitude(), dto.getLongitude());
            return ResponseEntity.ok("Location updated successfully");
        }

        // ✅ Update user profile (without profile picture)
        @PutMapping("/profile")
        public ResponseEntity<?> updateProfile(@RequestBody UserDtoReq dto) {
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            if (auth == null || !auth.isAuthenticated()) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
            }

            try {
                String email = auth.getName();
                UserDtoRes updated = userService.updateProfile(email, dto);
                return ResponseEntity.ok(updated);
            } catch (RuntimeException e) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(e.getMessage());
            }
        }

        // ✅ Update profile picture
        @PostMapping("/profile/picture")
        public ResponseEntity<?> updateProfilePicture(@RequestParam("file") MultipartFile file) {
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            if (auth == null || !auth.isAuthenticated()) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
            }

            try {
                if (file == null || file.isEmpty()) {
                    return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("No file provided");
                }

                // Validate file type
                String contentType = file.getContentType();
                if (contentType == null || !contentType.startsWith("image/")) {
                    return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("File must be an image");
                }

                // Store the image
                String imagePath = fileStorageService.storeImage(file);

                // Update user profile picture
                String email = auth.getName();
                UserDtoRes updated = userService.updateProfilePicture(email, imagePath);
                return ResponseEntity.ok(updated);
            } catch (IOException e) {
                return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                        .body("Error uploading profile picture: " + e.getMessage());
            } catch (RuntimeException e) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(e.getMessage());
            }
        }

        // ✅ Get user profile
        @GetMapping("/profile")
        public ResponseEntity<UserDtoRes> getProfile() {
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            if (auth == null || !auth.isAuthenticated()) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
            }

            String email = auth.getName();
            UserDtoRes user = userService.getUserByEmail(email);
            return ResponseEntity.ok(user);
        }
    }


