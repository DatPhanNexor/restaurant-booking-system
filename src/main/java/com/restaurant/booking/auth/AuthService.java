package com.restaurant.booking.auth;

import com.restaurant.booking.auth.internal.UserRepository;
import com.restaurant.booking.shared.exception.BusinessRuleException;
import com.restaurant.booking.shared.exception.ResourceNotFoundException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public User registerCustomer(RegisterRequest request) {
        String normalizedEmail = request.getEmail().trim().toLowerCase(Locale.ROOT);
        if (!request.getPassword().equals(request.getConfirmPassword())) {
            throw new BusinessRuleException("Mật khẩu xác nhận không khớp.");
        }
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new BusinessRuleException("Email này đã được đăng ký. Vui lòng dùng email khác hoặc đăng nhập.");
        }

        String encodedPassword = passwordEncoder.encode(request.getPassword());
        User user = new User(
                request.getFullName().trim(),
                normalizedEmail,
                encodedPassword,
                request.getPhone().trim(),
                UserRole.CUSTOMER
        );
        try {
            return userRepository.saveAndFlush(user);
        } catch (DataIntegrityViolationException duplicateEx) {
            throw new BusinessRuleException("Email này đã được đăng ký. Vui lòng dùng email khác hoặc đăng nhập.");
        }
    }

    @Transactional(readOnly = true)
    public User getUserById(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy tài khoản người dùng."));
    }

    @Transactional(readOnly = true)
    public Optional<User> findUserById(Long userId) {
        return userRepository.findById(userId);
    }

    @Transactional
    public User updateProfile(Long userId, ProfileUpdateRequest request) {
        User user = getUserById(userId);
        user.setFullName(request.getFullName().trim());
        user.setPhone(request.getPhone().trim());
        return userRepository.save(user);
    }

    @Transactional
    public User ensureDemoUser(String fullName, String email, String rawPassword, String phone, UserRole role) {
        return userRepository.findByEmailIgnoreCase(email)
                .orElseGet(() -> userRepository.save(new User(
                        fullName,
                        email,
                        passwordEncoder.encode(rawPassword),
                        phone,
                        role
                )));
    }

    @Transactional
    public void migrateLegacyDemoUsersIfNeeded() {
        List<User> users = userRepository.findAll();
        for (User user : users) {
            String emailLower = user.getEmail() != null ? user.getEmail().toLowerCase(Locale.ROOT) : "";
            boolean dirty = false;
            if (emailLower.equals("admin@lamthuy.vn") && !userRepository.existsByEmailIgnoreCase("admin@example.com")) {
                user.setEmail("admin@example.com");
                user.setFullName("Quản trị viên");
                user.setPhone("0000000000");
                dirty = true;
            } else if (emailLower.equals("customer@lamthuy.vn") && !userRepository.existsByEmailIgnoreCase("customer@example.com")) {
                user.setEmail("customer@example.com");
                user.setPhone("0000000001");
                dirty = true;
            } else if (emailLower.equals("khach2@lamthuy.vn") && !userRepository.existsByEmailIgnoreCase("customer2@example.com")) {
                user.setEmail("customer2@example.com");
                user.setPhone("0000000002");
                dirty = true;
            } else if (emailLower.endsWith("@lamthuy.vn")) {
                String migratedEmail = emailLower.replace("@lamthuy.vn", "@example.com");
                if (!userRepository.existsByEmailIgnoreCase(migratedEmail)) {
                    user.setEmail(migratedEmail);
                    dirty = true;
                }
            }
            if (dirty) {
                userRepository.save(user);
            }
        }
    }
}
